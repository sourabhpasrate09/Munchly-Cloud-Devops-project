pipeline {
    agent any

    parameters {
        choice(
            name: 'DEPLOY_TARGET',
            choices: ['backend', 'frontend', 'all'],
            description: 'Choose application deployment target'
        )

        string(
            name: 'CLOUDFRONT_DISTRIBUTION_ID',
            defaultValue: '',
            description: 'CloudFront distribution ID for frontend deployment'
        )
    }

    environment {
        AWS_REGION = 'ap-south-1'
        AWS_CREDENTIALS_ID = 'munchly-aws-prod'
        EKS_CLUSTER_NAME = 'munchly-prod-eks'
        K8S_NAMESPACE = 'munchly'
        IMAGE_TAG = 'latest'
        FRONTEND_BUCKET = 'munchly-prod-frontend-devops-09081998'
    }

    stages {

        // Stage 1: Pull source code
        stage('Pull') {
            steps {
                checkout scm
                echo 'Using image tag: latest'
            }
        }

        // Stage 2: Check required tools
        stage('Check Tools') {
            steps {
                sh '''
                    set -e
                    docker version
                    aws --version
                    kubectl version --client
                    helm version
                '''
            }
        }

        // Stage 3: Test backend services
        stage('Test Backend') {
            when {
                expression {
                    params.DEPLOY_TARGET == 'backend' ||
                    params.DEPLOY_TARGET == 'all'
                }
            }

            steps {
                sh '''
                    set -e

                    for service in api-gateway user-service restaurant-service order-service payment-service delivery-service; do
                        echo "Testing $service"

                        docker run --rm \
                          --user "$(id -u):$(id -g)" \
                          -e HOME=/tmp \
                          -v jenkins_ci_home:/var/jenkins_home \
                          -w "$WORKSPACE/backend/$service" \
                          maven:3.9-eclipse-temurin-17 \
                          mvn -B -Dmaven.repo.local=/tmp/.m2 test
                    done
                '''
            }
        }

        // Stage 4: Build and push backend images to ECR
        stage('Build and Push to ECR') {
            when {
                expression {
                    params.DEPLOY_TARGET == 'backend' ||
                    params.DEPLOY_TARGET == 'all'
                }
            }

            steps {
                withAWS(
                    credentials: "${AWS_CREDENTIALS_ID}",
                    region: "${AWS_REGION}"
                ) {
                    script {
                        def registry = '638175140656.dkr.ecr.ap-south-1.amazonaws.com'

                        def services = [
                            [name: 'api-gateway', repo: 'munchly-prod-api-gateway'],
                            [name: 'user-service', repo: 'munchly-prod-user-service'],
                            [name: 'restaurant-service', repo: 'munchly-prod-restaurant-service'],
                            [name: 'order-service', repo: 'munchly-prod-order-service'],
                            [name: 'payment-service', repo: 'munchly-prod-payment-service'],
                            [name: 'delivery-service', repo: 'munchly-prod-delivery-service']
                        ]

                        sh """
                            aws ecr get-login-password --region ${AWS_REGION} |
                            docker login --username AWS --password-stdin ${registry}
                        """

                        for (item in services) {
                            def image = "${registry}/${item.repo}:latest"

                            echo "Building and pushing ${image}"

                            sh """
                                set -e

                                docker build --pull \
                                  -t ${image} \
                                  backend/${item.name}

                                docker push ${image}
                            """
                        }
                    }
                }
            }
        }

        // Stage 5: Build frontend static files using Node
        // Node is only a temporary build environment, not a deployed container.
        stage('Build Frontend') {
            when {
                expression {
                    params.DEPLOY_TARGET == 'frontend' ||
                    params.DEPLOY_TARGET == 'all'
                }
            }

            steps {
                sh '''
                    set -e

                    echo "Building frontend with a temporary Node container..."

                    docker run --rm \
                      --user "$(id -u):$(id -g)" \
                      -e HOME=/tmp \
                      -v jenkins_ci_home:/var/jenkins_home \
                      -w "$WORKSPACE/frontend" \
                      node:22-bookworm-slim \
                      sh -c '
                        set -e
                        export npm_config_cache=/tmp/.npm

                        if [ -f package-lock.json ]; then
                            npm ci
                        else
                            npm install
                        fi

                        npm run build
                      '

                    test -d frontend/dist

                    echo "Frontend build successful. Output: frontend/dist"
                '''
            }
        }

        // Stage 6: Manual approval
        stage('Approval') {
            steps {
                script {
                    input(
                        message: "Approve Munchly production deployment? Target: ${params.DEPLOY_TARGET}",
                        ok: 'Approve Deployment'
                    )
                }
            }
        }

        // Stage 7: Install or upgrade AWS Load Balancer Controller
        stage('Install AWS Load Balancer Controller') {
            when {
                expression {
                    params.DEPLOY_TARGET == 'backend' ||
                    params.DEPLOY_TARGET == 'all'
                }
            }

            steps {
                withAWS(
                    credentials: "${AWS_CREDENTIALS_ID}",
                    region: "${AWS_REGION}"
                ) {
                    sh '''
                        set -e

                        echo "Checking EKS cluster..."

                        aws eks describe-cluster \
                          --name "$EKS_CLUSTER_NAME" \
                          --region "$AWS_REGION" \
                          --query "cluster.status" \
                          --output text

                        echo "Updating kubeconfig..."

                        aws eks update-kubeconfig \
                          --name "$EKS_CLUSTER_NAME" \
                          --region "$AWS_REGION"

                        VPC_ID=$(aws eks describe-cluster \
                          --name "$EKS_CLUSTER_NAME" \
                          --region "$AWS_REGION" \
                          --query "cluster.resourcesVpcConfig.vpcId" \
                          --output text)

                        echo "VPC ID: $VPC_ID"

                        echo "Adding AWS Helm repository..."

                        helm repo add eks https://aws.github.io/eks-charts \
                          --force-update

                        helm repo update eks

                        echo "Installing or upgrading AWS Load Balancer Controller..."

                        helm upgrade --install aws-load-balancer-controller \
                          eks/aws-load-balancer-controller \
                          --namespace kube-system \
                          --set clusterName="$EKS_CLUSTER_NAME" \
                          --set serviceAccount.create=true \
                          --set serviceAccount.name=aws-load-balancer-controller \
                          --set-string "serviceAccount.annotations.eks\\.amazonaws\\.com/role-arn=arn:aws:iam::638175140656:role/AmazonEKSLoadBalancerControllerRole" \
                          --set region="$AWS_REGION" \
                          --set vpcId="$VPC_ID" \
                          --wait \
                          --timeout 10m

                        echo "Verifying AWS Load Balancer Controller..."

                        kubectl rollout status \
                          deployment/aws-load-balancer-controller \
                          -n kube-system \
                          --timeout=300s

                        kubectl get pods \
                          -n kube-system \
                          -l app.kubernetes.io/name=aws-load-balancer-controller

                        echo "AWS Load Balancer Controller is ready."
                    '''
                }
            }
        }

        // Stage 8: Deploy backend to EKS
        stage('Deploy Backend to EKS') {
            when {
                expression {
                    params.DEPLOY_TARGET == 'backend' ||
                    params.DEPLOY_TARGET == 'all'
                }
            }

            steps {
                withCredentials([
                    file(
                        credentialsId: 'munchly-k8s-secrets',
                        variable: 'K8S_SECRET_FILE'
                    )
                ]) {
                    withAWS(
                        credentials: "${AWS_CREDENTIALS_ID}",
                        region: "${AWS_REGION}"
                    ) {
                        sh '''
                            set -e

                            echo "Checking EKS cluster..."

                            aws eks describe-cluster \
                              --name "$EKS_CLUSTER_NAME" \
                              --region "$AWS_REGION" \
                              --query "cluster.status" \
                              --output text

                            echo "Updating kubeconfig..."

                            aws eks update-kubeconfig \
                              --name "$EKS_CLUSTER_NAME" \
                              --region "$AWS_REGION"

                            echo "Applying namespace..."

                            kubectl apply -f kubernetes/00-namespace.yaml

                            echo "Applying ConfigMap..."

                            kubectl apply -f kubernetes/01-configmap.yaml

                            echo "Applying Kubernetes Secret..."

                            kubectl apply -f "$K8S_SECRET_FILE" \
                              -n "$K8S_NAMESPACE"

                            kubectl get secret munchly-secrets \
                              -n "$K8S_NAMESPACE"

                            echo "Applying Kubernetes Services..."

                            kubectl apply -f kubernetes/04-user-service.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/06-restaurant-service.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/08-order-service.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/10-payment-service.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/12-delivery-service.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/14-gateway-service.yaml -n "$K8S_NAMESPACE"

                            echo "Applying Kubernetes Deployments..."

                            kubectl apply -f kubernetes/03-user-deployment.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/05-restaurant-deployment.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/07-order-sevice-deployment.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/09-payment-deployment.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/11-delivery-deployment.yaml -n "$K8S_NAMESPACE"
                            kubectl apply -f kubernetes/13-gateway-deployment.yaml -n "$K8S_NAMESPACE"

                            echo "Waiting for deployments..."

                            kubectl rollout status deployment/munchly-user-service -n "$K8S_NAMESPACE" --timeout=300s
                            kubectl rollout status deployment/munchly-restaurant-service -n "$K8S_NAMESPACE" --timeout=300s
                            kubectl rollout status deployment/munchly-order-service -n "$K8S_NAMESPACE" --timeout=300s
                            kubectl rollout status deployment/munchly-payment-service -n "$K8S_NAMESPACE" --timeout=300s
                            kubectl rollout status deployment/munchly-delivery-service -n "$K8S_NAMESPACE" --timeout=300s
                            kubectl rollout status deployment/munchly-api-gateway -n "$K8S_NAMESPACE" --timeout=300s

                            echo "Applying Ingress..."

                            kubectl apply -f kubernetes/15-ingress.yaml \
                              -n "$K8S_NAMESPACE"

                            echo "Applying HPA..."

                            kubectl apply -f kubernetes/16-hpa.yaml \
                              -n "$K8S_NAMESPACE"

                            echo "Final Kubernetes status:"

                            kubectl get deployments,pods,services,ingress,hpa \
                              -n "$K8S_NAMESPACE"

                            echo "Backend deployment completed."
                        '''
                    }
                }
            }
        }

        // Stage 9: Deploy frontend static files to S3 and invalidate CloudFront
        stage('Deploy Frontend') {
            when {
                expression {
                    params.DEPLOY_TARGET == 'frontend' ||
                    params.DEPLOY_TARGET == 'all'
                }
            }

            steps {
                withAWS(
                    credentials: "${AWS_CREDENTIALS_ID}",
                    region: "${AWS_REGION}"
                ) {
                    sh '''
                        set -e

                        if [ -z "$CLOUDFRONT_DISTRIBUTION_ID" ]; then
                            echo "CloudFront distribution ID is required."
                            exit 1
                        fi

                        if [ ! -d frontend/dist ]; then
                            echo "Frontend build output frontend/dist was not found."
                            exit 1
                        fi

                        echo "Uploading static frontend files to S3..."

                        aws s3 sync frontend/dist/ \
                          "s3://$FRONTEND_BUCKET/" \
                          --delete \
                          --region "$AWS_REGION"

                        echo "Invalidating CloudFront cache..."

                        aws cloudfront create-invalidation \
                          --distribution-id "$CLOUDFRONT_DISTRIBUTION_ID" \
                          --paths "/*"

                        echo "Static frontend deployment to S3 completed."
                    '''
                }
            }
        }
    }

    post {
        always {
            echo 'Application pipeline completed.'
            cleanWs()
        }

        success {
            echo 'Munchly application deployment successful.'
        }

        failure {
            echo 'Application pipeline failed. Check the Jenkins console.'
        }
    }
}
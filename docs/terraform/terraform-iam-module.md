# Munchly Terraform IAM Module

## 1. Purpose

The IAM module creates the AWS IAM roles required by the Munchly Amazon
EKS cluster:

1.  **EKS Cluster IAM Role** --- trusted by the Amazon EKS service and
    used by the EKS control plane.
2.  **EKS Worker Node IAM Role** --- trusted by Amazon EC2 and used by
    EC2 instances in the EKS managed node group.

It attaches AWS-managed policies to those roles and exports their ARNs
and names for use by the EKS Terraform module.

**Status:** Terraform validation succeeded, but this module has not been
applied. Validation did not create IAM resources in AWS.

## 2. Module structure

``` text
terraform/
└── modules/
    └── iam/
        ├── variables.tf
        ├── main.tf
        ├── outputs.tf
        ├── .terraform.lock.hcl
        └── .terraform/             # generated working directory; do not commit
```

  -----------------------------------------------------------------------
  File                                Responsibility
  ----------------------------------- -----------------------------------
  `variables.tf`                      Declares the module inputs.

  `main.tf`                           Defines IAM roles, trust policies
                                      and policy attachments.

  `outputs.tf`                        Exposes role ARNs and names to the
                                      parent configuration.
  -----------------------------------------------------------------------

Commit `.terraform.lock.hcl` to version control. Do not commit the
generated `.terraform/` directory.

## 3. `variables.tf` --- module inputs

``` hcl
variable "project_name" {
  description = "Name of the project"
  type        = string
}

variable "environment" {
  description = "Deployment environment (dev, staging, prod)"
  type        = string
}
```

### `project_name`

-   `variable` declares an input to the module.
-   `"project_name"` is its name; other Terraform files refer to it as
    `var.project_name`.
-   `description` documents what the input represents.
-   `type = string` requires a text value, for example `munchly`.

### `environment`

-   Declares the environment name used in role names.
-   `var.environment` can be `dev`, `staging` or `prod`.
-   `type = string` requires a text value.

### Why use variables?

The same IAM module can be reused across environments without hardcoding
different role names. For example:

``` text
munchly-dev-eks-cluster-role
munchly-staging-eks-cluster-role
munchly-prod-eks-cluster-role
```

The environment's root Terraform configuration supplies the actual
values.

## 4. `main.tf` --- IAM resources

### 4.1 EKS Cluster IAM Role

``` hcl
resource "aws_iam_role" "eks_cluster" {
  name = "${var.project_name}-${var.environment}-eks-cluster-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Principal = {
          Service = "eks.amazonaws.com"
        }
        Action = "sts:AssumeRole"
      }
    ]
  })

  tags = {
    Name        = "${var.project_name}-${var.environment}-eks-cluster-role"
    Project     = var.project_name
    Environment = var.environment
  }
}
```

#### Explanation

-   `resource "aws_iam_role" "eks_cluster"`: tells the AWS provider to
    manage an IAM role. `aws_iam_role` is the resource type;
    `eks_cluster` is its Terraform-local label.
-   `name`: constructs the AWS role name from the project and
    environment variables.
-   `assume_role_policy`: supplies the role's trust policy. A trust
    policy answers **who is allowed to assume this role?**
-   `jsonencode({...})`: converts the Terraform object into the JSON
    string expected by IAM. This is why `jsonencode`, not `jsondecode`,
    is used.
-   `Version = "2012-10-17"`: IAM policy language version.
-   `Statement`: contains the trust-policy statement.
-   `Effect = "Allow"`: allows the specified action when the trust
    conditions match.
-   `Principal.Service = "eks.amazonaws.com"`: identifies the Amazon EKS
    service as the trusted service.
-   `Action = "sts:AssumeRole"`: permits that trusted service to assume
    the role through AWS Security Token Service.
-   `tags`: adds searchable metadata. `Name` identifies the role;
    `Project` and `Environment` help organise resources.

**Important:** This is the role's trust policy. It does not, by itself,
grant all permissions required by the EKS control plane. Those
permissions are attached separately.

### 4.2 Attach the EKS Cluster Policy

``` hcl
resource "aws_iam_role_policy_attachment" "eks_cluster_policy" {
  policy_arn = "arn:aws:iam::aws:policy/AmazonEKSClusterPolicy"
  role       = aws_iam_role.eks_cluster.name
}
```

-   `aws_iam_role_policy_attachment` manages the attachment of an
    existing IAM policy to a role.
-   `eks_cluster_policy` is the Terraform-local label for this
    attachment.
-   `policy_arn` identifies the AWS-managed `AmazonEKSClusterPolicy`.
-   `role` identifies the role receiving the policy.
-   `aws_iam_role.eks_cluster.name` is a Terraform resource reference.
    It reads the name of the role defined above.

Terraform recognises this reference and orders creation so the role
exists before its policy attachment is created.

### 4.3 EKS Worker Node IAM Role

``` hcl
resource "aws_iam_role" "eks_node" {
  name = "${var.project_name}-${var.environment}-eks-node-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Principal = {
          Service = "ec2.amazonaws.com"
        }
        Action = "sts:AssumeRole"
      }
    ]
  })

  tags = {
    Name        = "${var.project_name}-${var.environment}-eks-node-role"
    Project     = var.project_name
    Environment = var.environment
  }
}
```

#### Explanation

-   `resource "aws_iam_role" "eks_node"`: declares the IAM role used by
    EKS worker nodes.
-   `name`: creates an environment-specific role name.
-   `assume_role_policy`: defines which service is trusted to assume
    this role.
-   `jsonencode`: converts the HCL object into the JSON trust-policy
    string.
-   `Version`: specifies the IAM policy language version.
-   `Statement`: contains the trust statement.
-   `Effect = "Allow"`: permits the specified action.
-   `Principal.Service = "ec2.amazonaws.com"`: trusts EC2, because the
    worker nodes are EC2 instances.
-   `Action = "sts:AssumeRole"`: allows EC2 to assume the role.
-   `tags`: identifies the project, environment and role.

The cluster and node roles are separate identities. The EKS service
assumes the cluster role; EC2 instances assume the worker-node role.
Permissions attached to one role do not automatically transfer to the
other.

### 4.4 Attach the Worker Node Policy

``` hcl
resource "aws_iam_role_policy_attachment" "eks_worker_node_policy" {
  policy_arn = "arn:aws:iam::aws:policy/AmazonEKSWorkerNodePolicy"
  role       = aws_iam_role.eks_node.name
}
```

-   The resource manages an IAM managed-policy attachment.
-   `policy_arn` selects `AmazonEKSWorkerNodePolicy`.
-   `role` selects the worker-node role using a Terraform reference.

This policy provides permissions used by worker nodes to communicate
with EKS and retrieve information about their AWS environment. It does
not grant permission to create EC2 instances; infrastructure
provisioning is handled separately.

### 4.5 Attach the ECR Pull-Only Policy

``` hcl
resource "aws_iam_role_policy_attachment" "eks_ecr_policy" {
  policy_arn = "arn:aws:iam::aws:policy/AmazonEC2ContainerRegistryPullOnly"
  role       = aws_iam_role.eks_node.name
}
```

-   The attachment resource associates an existing policy with the
    worker role.
-   `AmazonEC2ContainerRegistryPullOnly` supplies ECR image-pull
    permissions.
-   The role reference attaches it to the worker-node role.

In Munchly, Jenkins will build and push service images to ECR. Worker
nodes need to pull those images when Kubernetes starts Pods. This policy
is for pulling images, not pushing them. Jenkins needs its own
appropriately scoped ECR push permissions.

### 4.6 VPC CNI policy --- deliberately not attached to the node role

The initial simple design considered attaching `AmazonEKS_CNI_Policy`
directly to the worker-node role. The design was revised for better
security: **do not attach that policy to the general worker-node role in
this module.**

The Amazon VPC CNI add-on manages Pod networking and needs AWS
permissions for network interfaces and IP address management. The
intended design is to assign those permissions to a dedicated IAM role
for the add-on using EKS Pod Identity or IRSA, rather than broadly
granting them to the node role.

This module does not yet create that dedicated CNI role. It should be
implemented when the EKS cluster identity / Pod Identity or OIDC
configuration is available. Do not assume the CNI permissions have
already been provisioned.

## 5. `outputs.tf` --- values exposed to the parent module

``` hcl
output "cluster_role_arn" {
  description = "ARN of the EKS Cluster IAM Role"
  value       = aws_iam_role.eks_cluster.arn
}

output "cluster_role_name" {
  description = "Name of the EKS Cluster IAM Role"
  value       = aws_iam_role.eks_cluster.name
}

output "node_role_arn" {
  description = "ARN of the EKS Worker Node IAM Role"
  value       = aws_iam_role.eks_node.arn
}

output "node_role_name" {
  description = "Name of the EKS Worker Node IAM Role"
  value       = aws_iam_role.eks_node.name
}
```

### Explanation

-   `output` declares a value that the calling/root module can read.
-   The quoted label is the output's name.
-   `description` explains what the output returns.
-   `value` selects an attribute from the relevant IAM role resource.
-   `.arn` returns the Amazon Resource Name, the resource's full
    identifier.
-   `.name` returns the role's name.

The EKS module will primarily need: - `cluster_role_arn` when
configuring the EKS cluster. - `node_role_arn` when configuring the EKS
managed node group.

The role names are also exposed for diagnostics and other configuration
needs.

## 6. How the module fits into Munchly

``` text
Environment root module
        |
        | supplies project_name and environment
        v
     IAM module
        |
        +---- EKS Cluster IAM Role
        |          |
        |          +---- AmazonEKSClusterPolicy
        |
        +---- EKS Worker Node IAM Role
                   |
                   +---- AmazonEKSWorkerNodePolicy
                   |
                   +---- AmazonEC2ContainerRegistryPullOnly

     IAM module outputs
        |
        +---- cluster_role_arn
        |
        +---- node_role_arn
                 |
                 v
              EKS module
```

The IAM module creates identities and attaches permissions. The EKS
module consumes the exported ARNs to configure the cluster and managed
node group.

## 7. Important IAM concepts for interviews

### Trust policy vs permission policy

-   **Trust policy:** defines who can assume a role.
-   **Permission policy:** defines what an assumed role can do.

For example, the cluster role trusts `eks.amazonaws.com`; the attached
cluster policy grants the role permissions.

### Cluster role vs worker-node role

-   The EKS control plane assumes the cluster role.
-   EC2 worker nodes assume the node role.
-   They are separate identities with separate trust policies and
    permissions.

### Why use a separate application role?

If one Munchly Pod needs S3 access, avoid giving that permission to
every worker node. Use EKS Pod Identity or IRSA to give the relevant
Kubernetes Service Account its own IAM role. This follows least
privilege.

### Why use role ARNs as outputs?

The EKS resources need the IAM role identifiers. Outputs let the parent
configuration pass those values to the EKS module without hardcoding
role ARNs.

## 8. Validation performed

Commands used:

``` powershell
terraform fmt -recursive .\terraform\modules\iam\
terraform -chdir=terraform/modules/iam init
terraform -chdir=terraform/modules/iam validate
```

The user reported successful validation.

### What successful validation proves

Terraform was able to parse and validate the module configuration
against the installed provider schema.

### What it does not prove

-   It does not create IAM roles in AWS.
-   It does not prove the AWS account has permission to create these
    roles.
-   It does not prove an eventual EKS cluster or node group will become
    healthy.
-   It does not replace a Terraform plan or AWS-side verification.

No `terraform apply` has been run for this module as part of this
validation.

## 9. Security and implementation notes

1.  Do not hardcode AWS access keys or secrets in Terraform files.
2.  Keep the cluster and worker-node roles separate.
3.  Keep Jenkins' ECR push permissions separate from worker-node ECR
    pull permissions.
4.  Implement a dedicated CNI role through EKS Pod Identity or IRSA when
    the EKS identity configuration is available.
5.  Review whether additional node permissions are required by selected
    add-ons or workloads; do not grant broad permissions by default.
6.  Review IAM policy ARNs against current AWS documentation when
    upgrading or changing the EKS design.

## 10. Interview questions

**Q1. What is the purpose of the EKS Cluster IAM Role?**

It is assumed by the EKS service and provides the permissions required
by the EKS control plane to manage AWS resources associated with the
cluster.

**Q2. What is the purpose of the EKS Worker Node IAM Role?**

It is assumed by EC2 worker nodes and provides permissions required for
node operation, including communication with EKS and pulling container
images from ECR.

**Q3. What is the difference between a trust policy and a permission
policy?**

A trust policy defines who can assume an IAM role. A permission policy
defines what actions the role can perform after it is assumed.

**Q4. Why does the cluster role trust `eks.amazonaws.com`?**

Because the Amazon EKS service needs to assume the cluster role.

**Q5. Why does the worker-node role trust `ec2.amazonaws.com`?**

Because the worker nodes are EC2 instances and EC2 needs to assume the
node role.

**Q6. Why do worker nodes need ECR pull permissions?**

They need to download container images from ECR when Kubernetes starts
Pods on those nodes.

**Q7. Why should Jenkins have separate ECR permissions?**

Jenkins pushes images, while worker nodes pull images. These are
different responsibilities and should receive separate, appropriately
scoped permissions.

**Q8. Why not give every Pod S3 access through the worker-node role?**

That could expose the node's permissions to other Pods on the same node.
A dedicated application role through IRSA or EKS Pod Identity provides
better isolation and follows least privilege.

**Q9. Why is the VPC CNI policy not attached to the node role in this
design?**

To avoid giving CNI networking permissions to the general node identity.
The intended design is a dedicated role for the CNI add-on through EKS
Pod Identity or IRSA.

**Q10. Does `terraform validate` mean the IAM roles have been created?**

No. It validates the Terraform configuration. An approved
`terraform apply` is needed to create the resources in AWS.

## 11. Completion checklist

-   [x] `variables.tf` declares `project_name` and `environment`.
-   [x] `main.tf` defines the EKS cluster role and its trust policy.
-   [x] `main.tf` attaches `AmazonEKSClusterPolicy`.
-   [x] `main.tf` defines the worker-node role and its trust policy.
-   [x] `main.tf` attaches `AmazonEKSWorkerNodePolicy`.
-   [x] `main.tf` attaches `AmazonEC2ContainerRegistryPullOnly`.
-   [x] `outputs.tf` exports both role ARNs and names.
-   [x] Terraform formatting and validation succeeded, as reported by
    the user.
-   [ ] Dedicated VPC CNI IAM role to be implemented with EKS Pod
    Identity or IRSA.
-   [ ] IAM resources to be created later through the approved
    environment infrastructure pipeline.

**Module status:** Terraform configuration validated locally. AWS
resources are not yet deployed.

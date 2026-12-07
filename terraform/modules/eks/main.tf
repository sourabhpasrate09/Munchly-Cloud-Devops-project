#EKS Cluster
resource "aws_eks_cluster" "main" {

  name     = var.cluster_name
  role_arn = var.cluster_role_arn
  version  = var.cluster_version

  #EKS Autentication Configuration
  access_config {
    authentication_mode                         = "API_AND_CONFIG_MAP"
    bootstrap_cluster_creator_admin_permissions = true

  }

  #VPC Networking Configuration
  vpc_config {
    subnet_ids              = var.private_subnet_ids
    endpoint_private_access = true
    endpoint_public_access  = true
    public_access_cidrs     = var.cluster_endpoint_public_access_cidrs
  }

  tags = {
    Name        = var.cluster_name
    Project     = var.project_name
    Environment = var.environment
  }

}

#EKS Managed Node Group
resource "aws_eks_node_group" "main" {

  cluster_name    = aws_eks_cluster.main.name
  node_group_name = "${var.cluster_name}-node-group"
  node_role_arn   = var.node_role_arn

  #Deploy worker nodes in private subnets
  subnet_ids = var.private_subnet_ids

  #ec2 type configuration
  instance_types = var.instance_types
  capacity_type  = "ON_DEMAND"
  disk_size      = var.disk_size

  #autoscaling configuration

  scaling_config {
    desired_size = var.desired_size
    min_size     = var.min_size
    max_size     = var.max_size
  }

  #Node Group Update Configuration
  update_config {
    max_unavailable = 1
  }

  #resource tags
  tags = {
    Name        = "${var.cluster_name}-node-group"
    Project     = var.project_name
    Environment = var.environment
  }

}
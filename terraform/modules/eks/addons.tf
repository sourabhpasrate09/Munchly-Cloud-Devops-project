# EKS Cluster Add-ons

locals {
  eks_addons = toset([
    "eks-pod-identity-agent",
    "vpc-cni",
    "coredns",
    "kube-proxy",
    "eks-node-monitoring-agent",
    "metrics-server",
    "amazon-cloudwatch-observability"
  ])
}

# Install the selected EKS add-ons
# EBS CSI is managed separately below.
resource "aws_eks_addon" "this" {
  for_each = local.eks_addons

  cluster_name = aws_eks_cluster.main.name
  addon_name   = each.value

  # Allow EKS to resolve conflicts when adopting
  # existing cluster add-ons.
  resolve_conflicts_on_create = "OVERWRITE"

  # Preserve custom settings during future updates.
  resolve_conflicts_on_update = "PRESERVE"

  tags = {
    Project     = var.project_name
    Environment = var.environment
  }

  # Wait until the managed worker node group exists.
  depends_on = [
    aws_eks_node_group.main
  ]
}

# --------------------------------------------------
# CloudWatch Observability Pod Identity Association
# --------------------------------------------------

resource "aws_eks_pod_identity_association" "cloudwatch" {
  cluster_name    = aws_eks_cluster.main.name
  namespace       = "amazon-cloudwatch"
  service_account = "cloudwatch-agent"
  role_arn        = var.cloudwatch_observability_role_arn

  depends_on = [
    aws_eks_addon.this["eks-pod-identity-agent"],
    aws_eks_addon.this["amazon-cloudwatch-observability"]
  ]
}

# --------------------------------------------------
# EBS CSI Driver Pod Identity Association
# --------------------------------------------------
# Create the association after the Pod Identity Agent
# but before installing the EBS CSI add-on.

resource "aws_eks_pod_identity_association" "ebs_csi" {
  cluster_name    = aws_eks_cluster.main.name
  namespace       = "kube-system"
  service_account = "ebs-csi-controller-sa"
  role_arn        = var.ebs_csi_role_arn

  depends_on = [
    aws_eks_addon.this["eks-pod-identity-agent"]
  ]
}

# --------------------------------------------------
# EBS CSI Driver Add-on
# --------------------------------------------------
# The Pod Identity association must exist before
# the EBS CSI add-on is installed.

resource "aws_eks_addon" "ebs_csi" {
  cluster_name = aws_eks_cluster.main.name
  addon_name   = "aws-ebs-csi-driver"

  resolve_conflicts_on_create = "OVERWRITE"
  resolve_conflicts_on_update = "PRESERVE"

  tags = {
    Project     = var.project_name
    Environment = var.environment
  }

  depends_on = [
    aws_eks_node_group.main,
    aws_eks_pod_identity_association.ebs_csi
  ]
}

# --------------------------------------------------
# Terraform State Migration
# --------------------------------------------------
# Preserve the existing EBS CSI add-on in Terraform
# state when changing its resource address.

moved {
  from = aws_eks_addon.this["aws-ebs-csi-driver"]
  to   = aws_eks_addon.ebs_csi
}
# EKS cluster role arn
output "cluster_role_arn" {
  description = "arn of the eks cluster IAM Role"
  value       = aws_iam_role.eks_cluster.arn

}

#EKS cluster Role name
output "cluster_role_name" {
  description = "Name of the EKS cluster IAM Role"
  value       = aws_iam_role.eks_cluster.name

}

#EKS Worker node Role ARN
output "node_role_arn" {
  description = "ARN of the Worker node IAM Role"
  value       = aws_iam_role.eks_node.arn

}

#EKS Worker node IAM Role Name
output "node_role_name" {
  description = "Name of the EKS Workernode IAM Role"
  value       = aws_iam_role.eks_node.name

}



# CloudWatch Observability IAM Role ARN
output "cloudwatch_observability_role_arn" {
  description = "ARN of the CloudWatch Observability Pod Identity IAM Role"
  value       = aws_iam_role.cloudwatch_observability.arn
}

# EBS CSI Driver IAM Role ARN
output "ebs_csi_role_arn" {
  description = "ARN of the EBS CSI Driver Pod Identity IAM Role"
  value       = aws_iam_role.ebs_csi.arn
}
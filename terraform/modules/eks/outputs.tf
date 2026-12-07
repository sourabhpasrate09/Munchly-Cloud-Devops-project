output "cluster_name" {
  description = "Name of the EKS cluster"
  value       = aws_eks_cluster.main.name

}

output "cluster_endpoint" {
  description = "Endpoint URL of the cluster"
  value       = aws_eks_cluster.main.endpoint

}

output "cluster_certificate_authority_data" {
  description = "Certificate authority data for the EKS cluster"
  value       = aws_eks_cluster.main.certificate_authority[0].data
}

output "cluster_security_group_id" {
  description = "Security group ID associated with the EKS cluster"
  value       = aws_eks_cluster.main.vpc_config[0].cluster_security_group_id

}

output "node_group_name" {
  description = "name of the node group"
  value       = aws_eks_node_group.main.node_group_name
}

output "node_group_arn" {
  description = "ARN of the EKS managed node group"
  value       = aws_eks_node_group.main.arn

}

output "node_group_status" {
  description = "Status of the EKS managed node group"
  value       = aws_eks_node_group.main.status
}
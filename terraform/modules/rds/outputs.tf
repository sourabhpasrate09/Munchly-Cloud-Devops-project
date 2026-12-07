# RDS Database Outputs

output "db_instance_identifier" {
  description = "Identifier of the RDS database instance"
  value       = aws_db_instance.main.identifier
}

output "db_endpoint" {
  description = "Endpoint address of the RDS PostgreSQL instance"
  value       = aws_db_instance.main.endpoint
}

output "db_address" {
  description = "Hostname of the RDS PostgreSQL instance"
  value       = aws_db_instance.main.address
}

output "db_port" {
  description = "Port on which PostgreSQL accepts connections"
  value       = aws_db_instance.main.port
}

output "db_security_group_id" {
  description = "Security group ID attached to the RDS instance"
  value       = aws_security_group.rds.id
}

output "db_subnet_group_name" {
  description = "Name of the RDS DB subnet group"
  value       = aws_db_subnet_group.main.name
}

output "master_user_secret_arn" {
  description = "ARN of the AWS Secrets Manager secret containing the RDS master credentials"
  value       = aws_db_instance.main.master_user_secret[0].secret_arn
}
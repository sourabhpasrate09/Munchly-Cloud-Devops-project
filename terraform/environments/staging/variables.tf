
# --------------------------------------------------
# Project Information
# --------------------------------------------------

variable "project_name" {
  description = "Name of the project"
  type        = string
}

variable "environment" {
  description = "Deployment environment"
  type        = string

  validation {
    condition     = var.environment == "staging"
    error_message = "The staging environment must be set to staging."
  }
}

variable "aws_region" {
  description = "AWS region for Staging resources"
  type        = string
}

# --------------------------------------------------
# VPC Configuration
# --------------------------------------------------

variable "vpc_cidr" {
  description = "CIDR block for the Staging VPC"
  type        = string
}

variable "availability_zones" {
  description = "Availability Zones used by Staging"
  type        = list(string)
}

variable "public_subnet_cidrs" {
  description = "CIDR blocks for public subnets"
  type        = list(string)
}

variable "private_subnet_cidrs" {
  description = "CIDR blocks for private subnets"
  type        = list(string)
}

# --------------------------------------------------
# EKS Configuration
# --------------------------------------------------

variable "eks_cluster_name" {
  description = "Name of the Staging EKS cluster"
  type        = string
}

variable "eks_cluster_version" {
  description = "Kubernetes version for Staging EKS"
  type        = string
}

variable "eks_node_instance_types" {
  description = "EC2 instance types for Staging worker nodes"
  type        = list(string)
}

variable "eks_desired_size" {
  description = "Desired number of Staging worker nodes"
  type        = number
}

variable "eks_min_size" {
  description = "Minimum number of Staging worker nodes"
  type        = number
}

variable "eks_max_size" {
  description = "Maximum number of Staging worker nodes"
  type        = number
}

variable "eks_node_disk_size" {
  description = "Root disk size for Staging worker nodes"
  type        = number
}

variable "eks_public_access_cidrs" {
  description = "CIDR blocks allowed to access the EKS public API endpoint"
  type        = list(string)
}

# --------------------------------------------------
# RDS PostgreSQL Configuration
# --------------------------------------------------

variable "rds_db_identifier" {
  description = "Identifier for the Staging PostgreSQL database"
  type        = string
}

variable "rds_engine_version" {
  description = "PostgreSQL engine version"
  type        = string
}

variable "rds_instance_class" {
  description = "Instance class for Staging PostgreSQL"
  type        = string
}

variable "rds_allocated_storage" {
  description = "Initial database storage in GB"
  type        = number
}

variable "rds_max_allocated_storage" {
  description = "Maximum autoscaling database storage in GB"
  type        = number
}

variable "rds_storage_type" {
  description = "Storage type for PostgreSQL"
  type        = string
}

variable "rds_storage_encrypted" {
  description = "Whether database storage is encrypted"
  type        = bool
}

variable "rds_master_username" {
  description = "Master username for PostgreSQL"
  type        = string
}

variable "rds_multi_az" {
  description = "Whether Staging PostgreSQL uses Multi-AZ"
  type        = bool
}

variable "rds_deletion_protection" {
  description = "Whether database deletion protection is enabled"
  type        = bool
}

variable "rds_backup_retention_period" {
  description = "Number of days to retain database backups"
  type        = number
}

variable "rds_skip_final_snapshot" {
  description = "Whether to skip the final snapshot when deleting the database"
  type        = bool
}

variable "rds_backup_window" {
  description = "Preferred daily backup window"
  type        = string
}

variable "rds_maintenance_window" {
  description = "Preferred weekly maintenance window"
  type        = string
}

# --------------------------------------------------
# ECR Configuration
# --------------------------------------------------

variable "ecr_repository_names" {
  description = "Names of ECR repositories used by Munchly"
  type        = list(string)
}

# --------------------------------------------------
# Frontend S3 Configuration
# --------------------------------------------------

variable "frontend_bucket_name" {
  description = "Unique S3 bucket name for the Staging frontend"
  type        = string
}

variable "frontend_bucket_force_destroy" {
  description = "Whether Terraform may delete a non-empty frontend bucket"
  type        = bool
}

# --------------------------------------------------
# CloudFront Configuration
# --------------------------------------------------

variable "cloudfront_price_class" {
  description = "CloudFront price class for Staging"
  type        = string
}


# --------------------------------------------------
# General Project Configuration
# --------------------------------------------------

variable "project_name" {
  description = "Name of the Munchly project"
  type        = string
}

variable "environment" {
  description = "Deployment environment name"
  type        = string
}

variable "aws_region" {
  description = "AWS region for deploying dev resources"
  type        = string
  default     = "ap-south-1"
}


# --------------------------------------------------
# VPC Configuration
# --------------------------------------------------

variable "vpc_cidr" {
  description = "CIDR range for the dev VPC"
  type        = string
}

variable "availability_zones" {
  description = "Availability zones used by the VPC"
  type        = list(string)
}

variable "public_subnet_cidrs" {
  description = "CIDR ranges for public subnets"
  type        = list(string)
}

variable "private_subnet_cidrs" {
  description = "CIDR ranges for private subnets"
  type        = list(string)
}


# --------------------------------------------------
# EKS Configuration
# --------------------------------------------------

variable "eks_cluster_name" {
  description = "Name of the dev EKS cluster"
  type        = string
}

variable "eks_cluster_version" {
  description = "Kubernetes version for EKS"
  type        = string
}

variable "eks_public_access_cidrs" {
  description = "Allowed CIDR ranges for public EKS API access"
  type        = list(string)
}

variable "eks_node_instance_types" {
  description = "EC2 instance types for EKS worker nodes"
  type        = list(string)
}

variable "eks_desired_size" {
  description = "Desired number of EKS worker nodes"
  type        = number
}

variable "eks_min_size" {
  description = "Minimum number of EKS worker nodes"
  type        = number
}

variable "eks_max_size" {
  description = "Maximum number of EKS worker nodes"
  type        = number
}

variable "eks_node_disk_size" {
  description = "Disk size in GiB for EKS worker nodes"
  type        = number
}


# --------------------------------------------------
# RDS Configuration
# --------------------------------------------------

variable "rds_db_identifier" {
  description = "Identifier for the dev PostgreSQL RDS instance"
  type        = string
}

variable "rds_engine_version" {
  description = "PostgreSQL engine version"
  type        = string
}

variable "rds_instance_class" {
  description = "RDS instance class for dev"
  type        = string
}

variable "rds_allocated_storage" {
  description = "Initial RDS storage in GiB"
  type        = number
}

variable "rds_max_allocated_storage" {
  description = "Maximum autoscaled RDS storage in GiB"
  type        = number
}

variable "rds_multi_az" {
  description = "Whether RDS should use Multi-AZ deployment"
  type        = bool
}

variable "rds_deletion_protection" {
  description = "Protect the RDS instance from accidental deletion"
  type        = bool
}

variable "rds_backup_retention_period" {
  description = "Number of days to retain RDS backups"
  type        = number
}

variable "rds_storage_type" {
  description = "Storage type for the RDS database"
  type        = string
  default     = "gp3"
}

variable "rds_storage_encrypted" {
  description = "Enable encryption for RDS storage"
  type        = bool
  default     = true
}

variable "rds_master_username" {
  description = "Master username for PostgreSQL"
  type        = string
  default     = "munchlyadmin"
}

variable "rds_skip_final_snapshot" {
  description = "Skip final snapshot when deleting the database"
  type        = bool
  default     = true
}

variable "rds_backup_window" {
  description = "Preferred backup window"
  type        = string
  default     = "18:00-19:00"
}

variable "rds_maintenance_window" {
  description = "Preferred maintenance window"
  type        = string
  default     = "Sun:19:00-Sun:20:00"
}

# --------------------------------------------------
# ECR Configuration
# --------------------------------------------------

variable "ecr_repository_names" {
  description = "Names of the six Munchly microservice ECR repositories"
  type        = list(string)

  validation {
    condition     = length(var.ecr_repository_names) == 6
    error_message = "Munchly requires exactly six microservice ECR repositories."
  }
}


# --------------------------------------------------
# Frontend S3 Configuration
# --------------------------------------------------

variable "frontend_bucket_name" {
  description = "Globally unique name for the dev frontend S3 bucket"
  type        = string
}

variable "frontend_bucket_force_destroy" {
  description = "Allow Terraform to delete a non-empty frontend bucket"
  type        = bool
  default     = false
}


# --------------------------------------------------
# CloudFront Configuration
# --------------------------------------------------

variable "cloudfront_price_class" {
  description = "CloudFront price class for the dev distribution"
  type        = string
  default     = "PriceClass_100"
}

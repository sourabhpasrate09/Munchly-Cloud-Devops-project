variable "project_name" {
  description = "Name of the project"
  type        = string
}

variable "environment" {
  description = "Deployment environment"
  type        = string
}

#RDS Configuration

variable "db_identifier" {
  description = "Unique identifier for the RDS instance"
  type        = string

}

variable "engine_version" {
  description = "PostgreSQL engine version"
  type        = string

}

variable "instance_class" {
  description = "RDS instance class"
  type        = string

}

#database storage configuration

variable "allocated_storage" {
  description = "Initial allocated storage for the RDS instance in GB"
  type        = number

}

variable "max_allocated_storage" {
  description = "Maximum storage capacity for RDS storage autoscaling in GB"
  type        = number

}

variable "storage_type" {
  description = "storage type for the RDS instance"
  type        = string
  default     = "gp3"

}

variable "storage_encrypted" {
  description = "Enable encryption for RDS storage"
  type        = bool
  default     = true

}

# Database Authentication

variable "master_username" {
  description = "Master username for the RDS PostgreSQL instance"
  type        = string
}

#RDS configuration

variable "vpc_id" {
  description = "ID of the VPC where RDS will be deployed"
  type        = string

}

variable "private_subnet_ids" {
  description = "Private subnet IDs for the RDS subnet group"
  type        = list(string)

  validation {
    condition     = length(var.private_subnet_ids) >= 2
    error_message = "At least two private subnets are required for RDS."
  }

}

variable "eks_worker_security_group_id" {
  description = "Security group ID attached to EKS worker nodes allowed to connect to RDS"
  type        = string
}

variable "db_port" {
  description = "Port used by PostgreSQL"
  type        = number
  default     = 5432

}

# Database Availability Configuration

variable "multi_az" {
  description = "Enable Multi-AZ deployment for RDS"
  type        = bool
}

variable "deletion_protection" {
  description = "Prevent accidental deletion of the RDS instance"
  type        = bool
}

#Database Backup Configuration

variable "backup_retention_period" {
  description = "number of days automated backups are retained"
  type        = number

}

variable "skip_final_snapshot" {
  description = "Whether to skip the final snapshot when deleting RDS"
  type        = bool

}

variable "backup_window" {
  description = "Preferred daily backup window in UTC"
  type        = string
}

# Database Maintenance Configuration

variable "maintenance_window" {
  description = "Preferred weekly maintenance window in UTC"
  type        = string
}
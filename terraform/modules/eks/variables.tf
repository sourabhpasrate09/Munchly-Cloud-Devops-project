#project Information
variable "project_name" {
  description = "Name of the project"
  type        = string
}

variable "environment" {
  description = "Deployment environment"
  type        = string
}

#EKS Cluster Configuration
variable "cluster_name" {
  description = "Name of the EKS cluster"
  type        = string
}

variable "cluster_version" {
  description = "kubernetes version for the EKS cluster"
  type        = string
}

#IAM Role ARNs
variable "cluster_role_arn" {
  description = "ARN of the EKS Cluster IAM Role"
  type        = string
}

variable "node_role_arn" {
  description = "ARN of the EKS Worker Node IAM Role"
  type        = string

}

#Network Configurations
variable "private_subnet_ids" {
  description = "IDs of private subnet used by EKS"
  type        = list(string)

  validation {
    condition     = length(var.private_subnet_ids) >= 2
    error_message = "At least two private subnets are required for EKS"
  }

}


#worker node configurations
variable "instance_types" {
  description = "EC2 instance type for worker node"
  type        = list(string)
}

variable "desired_size" {
  description = "Desired number of worker node"
  type        = number
  default     = 2
}

variable "min_size" {
  description = "minimum number of worker nodes"
  type        = number
  default     = 2

}

variable "max_size" {
  description = "maximum number of worker node"
  type        = number
  default     = 4

  validation {
    condition = (
      var.min_size <= var.desired_size &&
      var.desired_size <= var.max_size
    )
    error_message = "Node scaling must satisfy min_size <= desired_size <= max_size."
  }

}

#Storage volume for EC2
variable "disk_size" {
  description = "Root volume size for each worker node"
  type        = number
  default     = 20
}


variable "cluster_endpoint_public_access_cidrs" {
  description = "Public IP CIDR blocks allowed to access the EKS API endpoint"
  type        = list(string)

}

# IAM roles for EKS add-on Pod Identity

variable "cloudwatch_observability_role_arn" {
  description = "IAM role ARN for CloudWatch Observability"
  type        = string
}

variable "ebs_csi_role_arn" {
  description = "IAM role ARN for the EBS CSI Driver"
  type        = string
}
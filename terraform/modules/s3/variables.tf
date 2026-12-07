
# Project Information

variable "project_name" {
  description = "Name of the project"
  type        = string
}

variable "environment" {
  description = "Deployment environment"
  type        = string
}

# S3 Frontend Bucket Configuration

variable "bucket_name" {
  description = "Globally unique name for the frontend S3 bucket"
  type        = string
}

variable "force_destroy" {
  description = "Allow Terraform to delete a bucket containing objects"
  type        = bool
  default     = false
}

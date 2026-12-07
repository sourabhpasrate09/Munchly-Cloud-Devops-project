# Project Information

variable "project_name" {
  description = "Name of the project"
  type        = string
}

variable "environment" {
  description = "Deployment environment"
  type        = string
}

# ECR Repository Configuration

variable "repository_names" {
  description = "Names of the microservice repositories"
  type        = list(string)

  validation {
    condition     = length(var.repository_names) == 6
    error_message = "Exactly six ECR repositories are required for Munchly."
  }
}
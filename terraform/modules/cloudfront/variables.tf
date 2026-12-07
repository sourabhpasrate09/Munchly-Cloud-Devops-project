variable "project_name" {
  description = "Name of the project"
  type        = string

}

variable "environment" {
  description = "Deployment environment"
  type        = string
}

#S3 Frontend Bucket Information

variable "s3_bucket_name" {
  description = "Name of the S3 bucket containing frontend information"
  type        = string
}

variable "s3_bucket_arn" {
  description = "ARN of the S3 bucket containing frontend information"
  type        = string
}

variable "s3_bucket_regional_domain_name" {
  description = "Regional domain name of the S3 bucket for CloudFront"
  type        = string
}

variable "price_class" {
  description = "CloudFront pricing class"
  type        = string
  default     = "PriceClass_100"
}

# --------------------------------------------------
# General Project Configuration
# --------------------------------------------------

project_name = "munchly"
environment  = "dev"
aws_region   = "ap-south-1"


# --------------------------------------------------
# VPC Configuration
# --------------------------------------------------

vpc_cidr = "10.0.0.0/16"

availability_zones = [
  "ap-south-1a",
  "ap-south-1b"
]

public_subnet_cidrs = [
  "10.0.1.0/24",
  "10.0.2.0/24"
]

private_subnet_cidrs = [
  "10.0.11.0/24",
  "10.0.12.0/24"
]


# --------------------------------------------------
# EKS Configuration
# --------------------------------------------------

eks_cluster_name = "munchly-dev-eks"

# Replace with an EKS Kubernetes version currently
# supported in ap-south-1 and by your EKS module.
eks_cluster_version = "1.36"

# Replace with your current public IPv4 address followed by /32.
# Example format: "203.0.113.10/32" (example only)
eks_public_access_cidrs = [
  "49.36.58.35/32"
]

eks_node_instance_types = ["t3.small"]

eks_desired_size = 2
eks_min_size     = 2
eks_max_size     = 4

eks_node_disk_size = 20


# --------------------------------------------------
# RDS Configuration
# --------------------------------------------------

rds_db_identifier = "munchly-dev-postgres"

rds_engine_version = "16"

rds_instance_class = "db.t3.micro"

rds_allocated_storage     = 20
rds_max_allocated_storage = 50

rds_multi_az = false

rds_deletion_protection = false

rds_backup_retention_period = 1


# --------------------------------------------------
# ECR Configuration
# --------------------------------------------------

ecr_repository_names = [
  "api-gateway",
  "user-service",
  "restaurant-service",
  "order-service",
  "payment-service",
  "delivery-service"
]


# --------------------------------------------------
# Frontend S3 Configuration
# --------------------------------------------------

# S3 bucket names must be globally unique.
# Add a unique suffix before using this name.
frontend_bucket_name = "munchly-dev-frontend-devops-09081998"

frontend_bucket_force_destroy = false


# --------------------------------------------------
# CloudFront Configuration
# --------------------------------------------------

cloudfront_price_class = "PriceClass_100"

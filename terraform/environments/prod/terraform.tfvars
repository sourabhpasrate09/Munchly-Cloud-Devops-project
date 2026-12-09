
# --------------------------------------------------
# Project Information
# --------------------------------------------------

project_name = "munchly"
environment  = "prod"
aws_region   = "ap-south-1"


# --------------------------------------------------
# VPC Configuration
# --------------------------------------------------

# Production uses a separate network range.
vpc_cidr = "10.2.0.0/16"

availability_zones = [
  "ap-south-1a",
  "ap-south-1b"
]

public_subnet_cidrs = [
  "10.2.1.0/24",
  "10.2.2.0/24"
]

private_subnet_cidrs = [
  "10.2.11.0/24",
  "10.2.12.0/24"
]


# --------------------------------------------------
# EKS Configuration
# --------------------------------------------------

eks_cluster_name    = "munchly-prod-eks"
eks_cluster_version = "1.36"

# Review instance type and cost before deployment.
eks_node_instance_types = ["c7i-flex.large"]

eks_desired_size   = 2
eks_min_size       = 2
eks_max_size       = 4
eks_node_disk_size = 20

# Replace this with your current public IP /32
# before planning or applying.
eks_public_access_cidrs = ["49.36.58.35/32"]


# --------------------------------------------------
# RDS PostgreSQL Configuration
# --------------------------------------------------

rds_db_identifier = "munchly-prod-postgres"

rds_engine_version = "16"
rds_instance_class = "db.t3.micro"

rds_allocated_storage     = 20
rds_max_allocated_storage = 100

rds_storage_type      = "gp3"
rds_storage_encrypted = true

rds_master_username = "MunchlyProdAdmin"

# Production database availability and protection.
rds_multi_az                = false
rds_deletion_protection     = false
rds_backup_retention_period = 1

rds_skip_final_snapshot = true

rds_backup_window      = "03:00-04:00"
rds_maintenance_window = "sun:04:00-sun:05:00"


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

frontend_bucket_name = "munchly-prod-frontend-devops-09081998"

# Do not automatically delete a non-empty
# production frontend bucket.
frontend_bucket_force_destroy = false


# --------------------------------------------------
# CloudFront Configuration
# --------------------------------------------------

cloudfront_price_class = "PriceClass_100"

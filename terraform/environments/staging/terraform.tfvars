# General Project Configuration

project_name = "munchly"
environment  = "staging"
aws_region   = "ap-south-1"


# --------------------------------------------------
# VPC Configuration
# --------------------------------------------------

# Separate CIDR range from Dev (10.0.0.0/16)
vpc_cidr = "10.1.0.0/16"

availability_zones = [
  "ap-south-1a",
  "ap-south-1b"
]

public_subnet_cidrs = [
  "10.1.1.0/24",
  "10.1.2.0/24"
]

private_subnet_cidrs = [
  "10.1.11.0/24",
  "10.1.12.0/24"
]


# --------------------------------------------------
# EKS Configuration
# --------------------------------------------------

eks_cluster_name    = "munchly-staging-eks"
eks_cluster_version = "1.36"

# Verify this is still your current public IPv4 address.
# Restrict access to your own IP using /32.
eks_public_access_cidrs = [
  "49.36.58.35/32"
]

# Cost-conscious staging node configuration
eks_node_instance_types = ["c7i-flex.large"]

eks_desired_size = 2
eks_min_size     = 2
eks_max_size     = 4

eks_node_disk_size = 20


# --------------------------------------------------
# RDS PostgreSQL Configuration
# --------------------------------------------------

rds_db_identifier = "munchly-staging-postgres"

rds_engine_version = "16"

rds_instance_class = "db.t3.micro"

rds_allocated_storage     = 20
rds_max_allocated_storage = 50

rds_storage_type      = "gp3"
rds_storage_encrypted = true

# Use the same intended database master username
# as Dev, unless you want a separate Staging username.
rds_master_username = "MunchlyAdmin"

# Cost-conscious staging settings
rds_multi_az            = false
rds_deletion_protection  = false
rds_backup_retention_period = 3
rds_skip_final_snapshot = true

rds_backup_window     = "03:00-04:00"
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

# Must be globally unique across AWS.
frontend_bucket_name = "munchly-staging-frontend-devops-09081998"

frontend_bucket_force_destroy = false


# --------------------------------------------------
# CloudFront Configuration
# --------------------------------------------------

cloudfront_price_class = "PriceClass_100"

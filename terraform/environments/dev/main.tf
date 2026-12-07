# AWS Provider

provider "aws" {
  region = var.aws_region

  default_tags {
    tags = {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
    }
  }
}

# VPC Module

module "vpc" {
  source = "../../modules/vpc"

  project_name         = var.project_name
  environment          = var.environment
  vpc_cidr             = var.vpc_cidr
  availability_zones   = var.availability_zones
  public_subnet_cidrs  = var.public_subnet_cidrs
  private_subnet_cidrs = var.private_subnet_cidrs

  # Dev environment uses one NAT Gateway to reduce cost.
  nat_gateway_count = 1
}

# IAM Module

module "iam" {
  source = "../../modules/iam"

  project_name = var.project_name
  environment  = var.environment
}


# --------------------------------------------------
# EKS Module
# --------------------------------------------------


module "eks" {
  source = "../../modules/eks"

  project_name    = var.project_name
  environment     = var.environment
  cluster_name    = var.eks_cluster_name
  cluster_version = var.eks_cluster_version

  cluster_role_arn = module.iam.cluster_role_arn
  node_role_arn    = module.iam.node_role_arn

  # Pod Identity IAM roles for EKS add-ons
  cloudwatch_observability_role_arn = module.iam.cloudwatch_observability_role_arn
  ebs_csi_role_arn                  = module.iam.ebs_csi_role_arn

  private_subnet_ids = module.vpc.private_subnet_ids

  instance_types = var.eks_node_instance_types
  desired_size   = var.eks_desired_size
  min_size       = var.eks_min_size
  max_size       = var.eks_max_size
  disk_size      = var.eks_node_disk_size

  cluster_endpoint_public_access_cidrs = var.eks_public_access_cidrs

  # Ensure IAM roles and policies exist before EKS.
  depends_on = [module.iam]
}



# --------------------------------------------------
# RDS PostgreSQL Module
# --------------------------------------------------

module "rds" {
  source = "../../modules/rds"

  project_name = var.project_name
  environment  = var.environment

  db_identifier         = var.rds_db_identifier
  engine_version        = var.rds_engine_version
  instance_class        = var.rds_instance_class
  allocated_storage     = var.rds_allocated_storage
  max_allocated_storage = var.rds_max_allocated_storage

  storage_type      = var.rds_storage_type
  storage_encrypted = var.rds_storage_encrypted
  master_username   = var.rds_master_username

  vpc_id             = module.vpc.vpc_id
  private_subnet_ids = module.vpc.private_subnet_ids

  eks_worker_security_group_id = module.eks.cluster_security_group_id
  db_port                      = 5432

  multi_az                = var.rds_multi_az
  deletion_protection     = var.rds_deletion_protection
  backup_retention_period = var.rds_backup_retention_period
  skip_final_snapshot     = var.rds_skip_final_snapshot
  backup_window           = var.rds_backup_window
  maintenance_window      = var.rds_maintenance_window

  depends_on = [module.eks]
}


# --------------------------------------------------
# ECR Module
# --------------------------------------------------

module "ecr" {
  source = "../../modules/ecr"

  project_name     = var.project_name
  environment      = var.environment
  repository_names = var.ecr_repository_names
}


# --------------------------------------------------
# Frontend S3 Module
# --------------------------------------------------

module "s3" {
  source = "../../modules/s3"

  project_name = var.project_name
  environment  = var.environment

  bucket_name   = var.frontend_bucket_name
  force_destroy = var.frontend_bucket_force_destroy
}


# --------------------------------------------------
# CloudFront Module
# --------------------------------------------------

module "cloudfront" {
  source = "../../modules/cloudfront"

  project_name = var.project_name
  environment  = var.environment

  s3_bucket_name                 = module.s3.bucket_name
  s3_bucket_arn                  = module.s3.bucket_arn
  s3_bucket_regional_domain_name = module.s3.bucket_regional_domain_name

  price_class = var.cloudfront_price_class
}

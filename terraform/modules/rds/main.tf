resource "aws_db_subnet_group" "main" {

  name        = "${var.project_name}-${var.environment}-db-subnet-group"
  description = "private subnet group for Munchly RDS"

  subnet_ids = var.private_subnet_ids

  tags = {
    Name        = "${var.project_name}-${var.environment}-db-subnet-group"
    Project     = var.project_name
    Environment = var.environment
  }

}

#RDS security group

resource "aws_security_group" "rds" {

  name        = "${var.project_name}-${var.environment}-rds-sg"
  description = "Allow PostgreSQL access from Munchly EKS worker nodes"
  vpc_id      = var.vpc_id

  #Inbound PostgresSQL traffic

  ingress {
    description     = "PostgreSQL access from EKS worker nodes"
    from_port       = var.db_port
    to_port         = var.db_port
    protocol        = "tcp"
    security_groups = [var.eks_worker_security_group_id]
  }

  tags = {
    Name        = "${var.project_name}-${var.environment}-rds-sg"
    Project     = var.project_name
    Environment = var.environment
  }

}

#RDS PostgreSQL Instance

resource "aws_db_instance" "main" {

  identifier     = var.db_identifier
  engine         = "postgres"
  engine_version = var.engine_version
  instance_class = var.instance_class
  username       = var.master_username

  #Database Credentials
  manage_master_user_password = true

  #Storage Configuration
  allocated_storage     = var.allocated_storage
  max_allocated_storage = var.max_allocated_storage
  storage_type          = var.storage_type
  storage_encrypted     = var.storage_encrypted

  #Network Configuration
  db_subnet_group_name   = aws_db_subnet_group.main.name
  vpc_security_group_ids = [aws_security_group.rds.id]
  port                   = var.db_port
  publicly_accessible    = false

  #Availability Configuration
  multi_az            = var.multi_az
  deletion_protection = var.deletion_protection

  #Backup Configuration
  backup_retention_period = var.backup_retention_period
  backup_window           = var.backup_window
  skip_final_snapshot     = var.skip_final_snapshot

  final_snapshot_identifier = var.skip_final_snapshot ? null : "${var.db_identifier}-final-snapshot-20261205"

  #maintenance Configuration

  maintenance_window = var.maintenance_window

  #Snapshot Tags
  copy_tags_to_snapshot = true

  tags = {

    Name        = var.db_identifier
    Project     = var.project_name
    Environment = var.environment
  }

}
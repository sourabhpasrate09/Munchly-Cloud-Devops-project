#ECR Repositories for Munchly Microservices

resource "aws_ecr_repository" "microservices" {
  for_each = toset(var.repository_names)

  name                 = "${var.project_name}-${var.environment}-${each.value}"
  image_tag_mutability = "IMMUTABLE"
  force_delete         = false

  image_scanning_configuration {
    scan_on_push = true
  }

  encryption_configuration {
    encryption_type = "AES256"
  }

  tags = {
    Name        = "${var.project_name}-${var.environment}-${each.value}"
    Project     = var.project_name
    Environment = var.environment
  }

}
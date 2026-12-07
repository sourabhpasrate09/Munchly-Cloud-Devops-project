#ECR Repository URLs

output "repository_urls" {

  description = "URLs of all Munchly ECR repositories"

  value = {
    for name, repository in aws_ecr_repository.microservices :
    name => repository.repository_url
  }

}



# ECR Repository ARNs

output "repository_arns" {
  description = "ARNs of all Munchly ECR repositories"

  value = {
    for name, repository in aws_ecr_repository.microservices :
    name => repository.arn
  }
}

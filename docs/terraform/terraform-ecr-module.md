# Munchly Terraform ECR Module Documentation

## 1. Module overview

**Path:** `terraform/modules/ecr/`

This module defines six Amazon Elastic Container Registry (ECR)
repositories for Munchly's backend microservices:

-   API Gateway
-   User Service
-   Restaurant Service
-   Order Service
-   Payment Service
-   Delivery Service

It uses Terraform `for_each` to create one repository per service from a
single resource block.

**Recorded status:** `terraform fmt`, `terraform init`, and
`terraform validate` completed successfully. No `terraform apply` has
been run for this module, so the repositories have not yet been
confirmed as created in AWS.

## 2. Folder structure

``` text
terraform/modules/ecr/
├── variables.tf
├── main.tf
├── outputs.tf
├── .terraform.lock.hcl
└── .terraform/              # Generated working directory; do not commit
```

Commit `.terraform.lock.hcl` to source control so provider selections
are reproducible. Do not commit the generated `.terraform/` directory.

## 3. Intended architecture

``` text
Jenkins application pipeline
        |
        | build and test
        v
   Docker images
        |
        | authenticate and push
        v
 Six ECR repositories
        |
        | worker nodes pull
        v
     Amazon EKS
```

This module only defines repositories and outputs. It does not build
images, configure Jenkins authentication, push images, or deploy
Kubernetes workloads.

## 4. `variables.tf` --- Inputs

### Current code

``` hcl
variable "project_name" {
  description = "Name of the project"
  type        = string
}

variable "environment" {
  description = "Deployment environment"
  type        = string
}

variable "repository_names" {
  description = "Names of the microservice repositories"
  type        = list(string)

  validation {
    condition     = length(var.repository_names) == 6
    error_message = "Exactly six ECR repositories are required for Munchly."
  }
}
```

### Explanation

**`project_name`** - Declares a required input named `project_name`. -
`description` documents its purpose. - `type = string` requires text,
such as `"munchly"`. - It is used in repository names and tags rather
than hardcoding the project name throughout the module.

**`environment`** - Declares the environment input, such as `dev`,
`staging`, or `prod`. - It allows the same reusable module to create
separately named resources for each environment.

**`repository_names`** - `type = list(string)` requires a list of text
values. - `validation` defines a condition that the input must
satisfy. - `length(var.repository_names) == 6` requires six list
entries. - `error_message` is displayed when the condition fails.

The intended values are:

``` hcl
repository_names = [
  "api-gateway",
  "user-service",
  "restaurant-service",
  "order-service",
  "payment-service",
  "delivery-service"
]
```

**Important limitation:** The current validation checks the number of
entries, not that all entries are distinct. Since `toset()` in `main.tf`
removes duplicates, six input entries containing a duplicate could
result in fewer than six repositories. Add a uniqueness check before
relying on arbitrary input.

## 5. `main.tf` --- ECR resources

### Current code

``` hcl
# ECR Repositories for Munchly Microservices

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
```

### Line-by-line explanation

**Resource declaration**

``` hcl
resource "aws_ecr_repository" "microservices" {
```

-   `resource` declares infrastructure Terraform should manage.
-   `aws_ecr_repository` is the AWS provider resource type for an ECR
    repository.
-   `microservices` is the Terraform local name used to reference these
    resource instances.

**`for_each`**

``` hcl
for_each = toset(var.repository_names)
```

-   `var.repository_names` reads the input list.
-   `toset(...)` converts it to a set of unique strings.
-   `for_each` creates one resource instance per set member.
-   `each.value` refers to the current service name.

Terraform will create instances addressed by keys such as:

``` text
aws_ecr_repository.microservices["api-gateway"]
aws_ecr_repository.microservices["user-service"]
aws_ecr_repository.microservices["restaurant-service"]
aws_ecr_repository.microservices["order-service"]
aws_ecr_repository.microservices["payment-service"]
aws_ecr_repository.microservices["delivery-service"]
```

This avoids six duplicated resource blocks and uses service names as
stable instance keys.

**Repository name**

``` hcl
name = "${var.project_name}-${var.environment}-${each.value}"
```

Terraform interpolation combines the project, environment, and current
service name. For example, `munchly`, `dev`, and `user-service` produce:

``` text
munchly-dev-user-service
```

**Immutable image tags**

``` hcl
image_tag_mutability = "IMMUTABLE"
```

Prevents an existing image tag from being overwritten by a different
image. Jenkins should publish uniquely identifiable tags, such as Git
commit SHAs. With immutable tags, the pipeline should not expect to push
a different image under a tag that already exists.

**Force delete**

``` hcl
force_delete = false
```

Prevents force deletion of a repository while it contains images. This
is a safety setting. When destroying an environment, images may need to
be removed deliberately before Terraform can delete the repositories.

**Scan on push**

``` hcl
image_scanning_configuration {
  scan_on_push = true
}
```

Enables image scanning when images are pushed. Scanning can identify
known vulnerabilities, but does not itself make an image secure.
Findings still need review and remediation.

**Encryption**

``` hcl
encryption_configuration {
  encryption_type = "AES256"
}
```

Configures AES-256 encryption at rest for repository images, using the
service-managed encryption option rather than a customer-managed KMS
key.

**Tags**

``` hcl
tags = {
  Name        = "${var.project_name}-${var.environment}-${each.value}"
  Project     = var.project_name
  Environment = var.environment
}
```

-   `Name` identifies the specific repository.
-   `Project` identifies the Munchly project.
-   `Environment` identifies the environment.

Tags make resources easier to organize, search, and report on.

## 6. `outputs.tf` --- Exposed values

### Current code

``` hcl
output "repository_urls" {
  description = "URLs of all Munchly ECR repositories"

  value = {
    for name, repository in aws_ecr_repository.microservices :
    name => repository.repository_url
  }
}

output "repository_arns" {
  description = "ARNs of all Munchly ECR repositories"

  value = {
    for name, repository in aws_ecr_repository.microservices :
    name => repository.arn
  }
}
```

**Repository URLs**

-   `output` exposes a value from the module.
-   `repository_urls` is the output name.
-   The `for` expression iterates over all
    `aws_ecr_repository.microservices` instances.
-   `name` is the `for_each` key, such as `user-service`.
-   `repository` is the corresponding resource object.
-   `repository.repository_url` reads its registry/repository URL.
-   `name => repository.repository_url` builds a map from service name
    to repository URL.

A calling environment can reference this output as
`module.ecr.repository_urls`. Jenkins can use the repository URLs to tag
and push images. Kubernetes manifests will later use the actual image
URIs.

**Repository ARNs**

The second output uses the same map pattern but reads `repository.arn`.
An ARN uniquely identifies an AWS resource and is useful when scoping
IAM permissions. Exposing an ARN does not grant permissions by itself.

## 7. How repository names are passed into the module

The module declares its inputs, while an environment configuration
supplies their values.

Example future file `terraform/environments/dev/terraform.tfvars`:

``` hcl
repository_names = [
  "api-gateway",
  "user-service",
  "restaurant-service",
  "order-service",
  "payment-service",
  "delivery-service"
]
```

The environment's `main.tf` will call the module:

``` hcl
module "ecr" {
  source = "../../modules/ecr"

  project_name      = var.project_name
  environment       = var.environment
  repository_names  = var.repository_names
}
```

In `repository_names = var.repository_names`, the left side is the input
expected by the ECR module; the right side is the environment-level
variable populated by the environment configuration.

Flow:

``` text
Environment terraform.tfvars
          |
          v
Environment-level variables
          |
          v
Environment module "ecr" call
          |
          v
ECR module variables.tf
          |
          v
ECR module main.tf
          |
          v
Six repositories
          |
          v
ECR module outputs.tf
          |
          v
Repository URL and ARN maps
```

The environment configurations have not yet been wired together in the
recorded progress. These snippets show the intended integration.

## 8. Environment-specific naming

The same six service names can be passed to each environment. The
`environment` input changes the resulting names.

  Environment   Example repository
  ------------- --------------------------------
  Dev           `munchly-dev-user-service`
  Staging       `munchly-staging-user-service`
  Production    `munchly-prod-user-service`

Each environment must be run with its correct configuration and state to
maintain this separation.

## 9. Jenkins and EKS permissions

The module creates repositories; it does not configure IAM permissions.

**Jenkins --- push** - Jenkins needs permission to authenticate to ECR
and push images to the intended repositories. - Its IAM permissions
should be scoped to the required repositories where practical. - The
repository ARN outputs can be used in repository-scoped IAM policies.
ECR authentication also requires the appropriate authorization-token
permission.

**EKS worker nodes --- pull** - Worker nodes need permission to retrieve
private images so Kubernetes can start Pods. - The Munchly IAM module
was configured with the AWS managed `AmazonEC2ContainerRegistryPullOnly`
policy on the worker-node role.

Keep these responsibilities separate:

  Identity                   Responsibility
  -------------------------- ------------------------------
  Jenkins IAM identity       Authenticate and push images
  EKS worker-node IAM role   Pull images for workloads

Do not grant image-push permissions to worker nodes simply because
Jenkins needs to push.

## 10. Validation and recorded results

Commands run from the Munchly project root:

``` powershell
terraform fmt -recursive .\terraform\modules\ecr\
terraform -chdir=terraform/modules/ecr init
terraform -chdir=terraform/modules/ecr validate
```

Recorded results: - `terraform fmt` formatted `main.tf` and
`outputs.tf`. - `terraform init` initialized the working directory and
installed `hashicorp/aws v6.74.0`. - Terraform created
`.terraform.lock.hcl`. - `terraform validate` returned:

``` text
Success! The configuration is valid.
```

What these checks mean: - `terraform fmt` formats Terraform files
consistently. - `terraform init` initializes the working directory and
installs the selected provider. - `terraform validate` checks
configuration syntax and internal consistency.

What they do not prove: - They do not prove AWS will successfully create
the repositories. - They do not prove the AWS identity has sufficient
permissions. - They do not prove Jenkins can push or EKS can pull
images.

No `terraform plan` or `terraform apply` was run for this module in the
recorded progress. Therefore, repository creation in AWS has not been
confirmed.

## 11. Production-readiness considerations

1.  **Unique names:** Add explicit uniqueness validation, for example by
    requiring
    `length(distinct(var.repository_names)) == length(var.repository_names)`
    alongside the six-entry condition.
2.  **Unique image tags:** Use a Git commit SHA or another unique build
    identifier in Jenkins.
3.  **Image retention:** Consider an ECR lifecycle policy to expire
    untagged or old images. This module does not currently define one.
4.  **Vulnerability response:** Scanning is enabled, but the pipeline
    still needs a process for reviewing and responding to findings.
5.  **Separate identities:** Keep Jenkins push permissions separate from
    EKS worker-node pull permissions.
6.  **Deletion planning:** With `force_delete = false`, repositories
    containing images need deliberate cleanup before destruction.
7.  **Environment wiring:** Ensure each environment passes the correct
    project name, environment, and six service names.

## 12. Interview questions and answers

**Q1. What is Amazon ECR?**\
Amazon Elastic Container Registry is a managed container image registry.
It stores container images so systems such as Amazon EKS can retrieve
them.

**Q2. Why create separate repositories for each microservice?**\
Each service has its own image lifecycle and deployment. Separate
repositories make images easier to organize, scan, permission, and
manage.

**Q3. Why use `for_each`?**\
It creates one resource instance per item in a collection. It avoids
duplicated resource blocks and uses service names as stable keys.

**Q4. What does `toset()` do?**\
It converts a list into a set of unique values. Duplicate entries are
removed, which is why explicit uniqueness validation is useful.

**Q5. What is the difference between a repository URL and an ARN?**\
The URL identifies the registry/repository location used for image
operations. The ARN is the AWS resource identifier commonly used in IAM
policies and resource references.

**Q6. Why use immutable tags?**\
They prevent an existing tag from being overwritten with a different
image, improving traceability and reducing ambiguity about deployed
versions.

**Q7. Why enable scanning on push?**\
It helps identify known vulnerabilities soon after upload. Findings
still need to be assessed and fixed.

**Q8. Why set `force_delete = false`?**\
It avoids force-deleting repositories that still contain images. It
protects artifacts but can require cleanup before Terraform destruction.

**Q9. Why does Jenkins need ECR permissions?**\
Jenkins needs to authenticate and push the images produced by its
application pipeline.

**Q10. Why do EKS worker nodes need ECR permissions?**\
They need to pull private images so Kubernetes can start application
containers.

**Q11. Does `terraform validate` create repositories?**\
No. It validates configuration. A reviewed plan and approved apply are
needed to provision resources, and AWS permissions and service
constraints must also be satisfied.

**Q12. How does this module support multiple environments?**\
It accepts an `environment` input and incorporates it into repository
names. Each environment should use its intended configuration and
Terraform state.

## 13. Completion checklist

-   [x] `variables.tf` created
-   [x] `main.tf` created
-   [x] `outputs.tf` created
-   [x] Six services represented using one `for_each` resource
-   [x] Immutable image tags configured
-   [x] Scan-on-push configured
-   [x] AES-256 encryption configured
-   [x] Force deletion disabled
-   [x] Repository URL outputs configured
-   [x] Repository ARN outputs configured
-   [x] `terraform fmt` completed
-   [x] `terraform init` completed
-   [x] `terraform validate` successful
-   [ ] Add explicit uniqueness validation
-   [ ] Connect the module to environment configurations
-   [ ] Review Terraform plan
-   [ ] Provision through the approved Jenkins infrastructure pipeline
-   [ ] Verify repositories in AWS
-   [ ] Configure Jenkins ECR push permissions
-   [ ] Build and push service images
-   [ ] Update Kubernetes image references with actual repository URLs

------------------------------------------------------------------------

**Key takeaway:** The Munchly ECR module defines six
environment-specific image repositories and exposes their URLs and ARNs.
It is formatted, initialized, and validated, but it has not yet
provisioned AWS resources.

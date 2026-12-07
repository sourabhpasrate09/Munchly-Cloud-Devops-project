# Munchly Terraform – RDS PostgreSQL Module

## 1. Purpose and status

This reusable module provisions the Munchly Amazon RDS PostgreSQL DB instance and its supporting network resources.

The intended design is one PostgreSQL RDS instance hosting the logical databases used by the User, Order, and Payment services: `userdb`, `orderdb`, and `paymentdb`. **This module creates the RDS instance, not those three logical databases.** A separate initialization/migration step is required.

The user ran `terraform fmt`, `terraform init`, and `terraform validate` successfully. Terraform reported:

```text
Success! The configuration is valid.
```

This confirms Terraform accepts the configuration structure and references. It does not deploy AWS resources or verify live AWS permissions, regional capacity, routing, secret access, or runtime connectivity. No `terraform apply` is recorded.

## 2. Files

```text
terraform/modules/rds/
├── variables.tf
├── main.tf
├── outputs.tf
├── .terraform.lock.hcl
└── .terraform/              # generated; do not commit
```

- `variables.tf`: inputs supplied by the environment configuration.
- `main.tf`: DB subnet group, RDS security group, and PostgreSQL DB instance.
- `outputs.tf`: database connection metadata and managed master-secret ARN.
- `.terraform.lock.hcl`: records provider selection; commit this file.
- `.terraform/`: generated working data; do not commit it.

The module initialized with AWS provider `hashicorp/aws` version `6.74.0`.

## 3. Architecture

```text
Munchly application workloads on EKS
             |
             | PostgreSQL TCP (default port 5432)
             v
     RDS Security Group
     Source: configured EKS worker-node security group
             |
             v
       RDS PostgreSQL
       Private DB subnet group
       Private subnets across multiple AZs
             |
             +---- RDS-managed master password
                   stored in AWS Secrets Manager
```

The DB instance is configured with `publicly_accessible = false`. Its security group allows PostgreSQL traffic from the configured EKS worker-node security group. Verify that this is the security group actually attached to the network interfaces used by application traffic; the EKS control-plane cluster security group and worker-node security group are not necessarily interchangeable.

## 4. `variables.tf` – Inputs and why they exist

### Project identity

```hcl
variable "project_name" {
  description = "Name of the project"
  type        = string
}

variable "environment" {
  description = "Deployment environment"
  type        = string
}
```

`variable` declares an input. `project_name` identifies Munchly; `environment` distinguishes `dev`, `staging`, and `prod`. `type = string` requires text. These inputs let the same module create environment-specific resource names and tags.

### RDS identity and engine

```hcl
variable "db_identifier" {
  description = "Unique identifier for the RDS instance"
  type        = string
}

variable "engine_version" {
  description = "PostgreSQL engine version"
  type        = string
}

variable "instance_class" {
  description = "RDS instance class"
  type        = string
}
```

- `db_identifier`: AWS identifier for the DB instance.
- `engine_version`: PostgreSQL version to request.
- `instance_class`: compute class determining database CPU and memory.

These are inputs so each environment can choose suitable values. Confirm version and instance-class support and capacity in `ap-south-1` before applying.

### Storage

```hcl
variable "allocated_storage" {
  description = "Initial allocated storage for the RDS instance in GB"
  type        = number
}

variable "max_allocated_storage" {
  description = "Maximum storage capacity for RDS storage autoscaling in GB"
  type        = number
}

variable "storage_type" {
  description = "Storage type for the RDS instance"
  type        = string
  default     = "gp3"
}

variable "storage_encrypted" {
  description = "Enable encryption for RDS storage"
  type        = bool
  default     = true
}
```

- `allocated_storage`: initial DB storage allocation.
- `max_allocated_storage`: upper threshold for storage autoscaling.
- `storage_type`: storage type; the default is General Purpose SSD `gp3`.
- `storage_encrypted`: enables encryption at rest by default.

The maximum allocation must be greater than or equal to the initial allocation and both values must be supported by the selected RDS configuration. Add validation for this relationship before deployment.

### Authentication

```hcl
variable "master_username" {
  description = "Master username for the RDS PostgreSQL instance"
  type        = string
}
```

This supplies the database master username. The password is not declared as a Terraform variable; `main.tf` enables RDS-managed master password management through AWS Secrets Manager. The master account is administrative. Do not distribute its credentials to every microservice; use appropriately scoped application users and secrets.

### Network

```hcl
variable "vpc_id" {
  description = "ID of the VPC where RDS will be deployed"
  type        = string
}

variable "private_subnet_ids" {
  description = "Private subnet IDs for the RDS subnet group"
  type        = list(string)

  validation {
    condition     = length(var.private_subnet_ids) >= 2
    error_message = "At least two private subnets are required for RDS."
  }
}

variable "eks_worker_security_group_id" {
  description = "Security group ID attached to EKS worker nodes allowed to connect to RDS"
  type        = string
}

variable "db_port" {
  description = "Port used by PostgreSQL"
  type        = number
  default     = 5432
}
```

- `vpc_id`: VPC in which the RDS security group is created.
- `private_subnet_ids`: list of subnet IDs for the DB subnet group.
- `list(string)`: list of text values.
- `validation`: checks the supplied list; `length(...) >= 2` requires at least two entries. `error_message` is shown if it fails.
- `eks_worker_security_group_id`: source security group allowed to connect to PostgreSQL.
- `db_port`: PostgreSQL port, default `5432`.

The validation checks the number of subnet IDs, not whether they belong to distinct Availability Zones. Confirm that the DB subnet group covers at least two AZs.

### Availability and deletion safety

```hcl
variable "multi_az" {
  description = "Enable Multi-AZ deployment for RDS"
  type        = bool
}

variable "deletion_protection" {
  description = "Prevent accidental deletion of the RDS instance"
  type        = bool
}
```

`multi_az` controls the selected supported Multi-AZ deployment behavior. `deletion_protection` protects the DB instance from accidental deletion. Production normally needs stronger availability and deletion safeguards than development.

### Backups

```hcl
variable "backup_retention_period" {
  description = "Number of days automated backups are retained"
  type        = number
}

variable "skip_final_snapshot" {
  description = "Whether to skip the final snapshot when deleting RDS"
  type        = bool
}

variable "backup_window" {
  description = "Preferred daily backup window in UTC"
  type        = string
}
```

- `backup_retention_period`: number of days automated backups are retained.
- `skip_final_snapshot`: whether deletion skips the final snapshot.
- `backup_window`: preferred daily backup window in UTC.

Use retention and final-snapshot settings appropriate to each environment. Supply valid AWS RDS window values and retention ranges.

### Maintenance

```hcl
variable "maintenance_window" {
  description = "Preferred weekly maintenance window in UTC"
  type        = string
}
```

This is the preferred weekly window in UTC for eligible RDS maintenance operations.

## 5. `main.tf` – Resources

### 5.1 DB subnet group

```hcl
resource "aws_db_subnet_group" "main" {
  name        = "${var.project_name}-${var.environment}-db-subnet-group"
  description = "Private subnet group for Munchly RDS"
  subnet_ids  = var.private_subnet_ids

  tags = {
    Name        = "${var.project_name}-${var.environment}-db-subnet-group"
    Project     = var.project_name
    Environment = var.environment
  }
}
```

- `resource` tells Terraform to manage an AWS resource.
- `aws_db_subnet_group` is the provider resource type; `main` is its Terraform-local name.
- `name` builds an environment-specific name using Terraform interpolation `${...}`. For example, `munchly` + `dev` becomes `munchly-dev-db-subnet-group`.
- `description` documents its purpose.
- `subnet_ids` tells RDS which VPC subnets it may use for DB network placement.
- `tags` label the resource for identification and organization.

RDS uses a DB subnet group for VPC placement. It should span at least two AZs.

### 5.2 RDS security group

```hcl
resource "aws_security_group" "rds" {
  name        = "${var.project_name}-${var.environment}-rds-sg"
  description = "Allow PostgreSQL access from Munchly EKS worker nodes"
  vpc_id      = var.vpc_id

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
```

- `aws_security_group` creates a VPC security group; `rds` is its local Terraform name.
- `name` and `description` identify and explain the security group.
- `vpc_id` places it in the VPC supplied by the VPC module.
- `ingress` defines inbound traffic allowed to resources associated with this security group.
- `from_port` and `to_port` define the allowed port range. Both use `var.db_port`, so only that port is allowed.
- `protocol = "tcp"` selects TCP, used by PostgreSQL.
- `security_groups = [var.eks_worker_security_group_id]` allows traffic sourced from network interfaces associated with that security group, rather than hardcoding node IPs or opening a broad CIDR.
- `tags` identify the project and environment.

The source security group must actually be attached to the network interfaces used by application traffic. Security groups are stateful, so response traffic for an allowed connection is automatically permitted. Review the intended egress policy before production deployment.

### 5.3 PostgreSQL DB instance

```hcl
resource "aws_db_instance" "main" {
  identifier     = var.db_identifier
  engine         = "postgres"
  engine_version = var.engine_version
  instance_class = var.instance_class
  username       = var.master_username

  manage_master_user_password = true

  allocated_storage     = var.allocated_storage
  max_allocated_storage = var.max_allocated_storage
  storage_type          = var.storage_type
  storage_encrypted     = var.storage_encrypted

  db_subnet_group_name   = aws_db_subnet_group.main.name
  vpc_security_group_ids = [aws_security_group.rds.id]
  port                   = var.db_port
  publicly_accessible    = false

  multi_az            = var.multi_az
  deletion_protection = var.deletion_protection

  backup_retention_period = var.backup_retention_period
  backup_window           = var.backup_window
  skip_final_snapshot     = var.skip_final_snapshot

  final_snapshot_identifier = var.skip_final_snapshot ? null : "${var.db_identifier}-final-snapshot"

  maintenance_window = var.maintenance_window

  copy_tags_to_snapshot = true

  tags = {
    Name        = var.db_identifier
    Project     = var.project_name
    Environment = var.environment
  }
}
```

**Resource and identity**

- `aws_db_instance` is the AWS provider resource type for an RDS DB instance; `main` is its local name.
- `identifier` sets its AWS identifier.
- `engine = "postgres"` selects PostgreSQL.
- `engine_version` chooses the requested engine version.
- `instance_class` chooses compute capacity.
- `username` sets the master database username.

**Managed password**

`manage_master_user_password = true` asks RDS to manage the master password and store it in AWS Secrets Manager. The module does not hardcode the password. An authorized identity still needs permission to retrieve the secret. Application services should use dedicated database users/secrets rather than the master account.

**Storage**

- `allocated_storage` sets initial storage.
- `max_allocated_storage` sets the storage-autoscaling upper threshold.
- `storage_type` selects the storage type.
- `storage_encrypted` enables encryption at rest.

Validate that the maximum is not below the initial allocation and that the selected values are supported.

**Network**

- `db_subnet_group_name = aws_db_subnet_group.main.name` attaches the subnet group created above.
- `vpc_security_group_ids = [aws_security_group.rds.id]` attaches the RDS security group.
- `port` sets the PostgreSQL port.
- `publicly_accessible = false` configures the DB instance not to be publicly accessible.

The references to `aws_db_subnet_group.main` and `aws_security_group.rds` create implicit Terraform dependencies. Terraform creates those resources before the DB instance that references them.

**Availability and deletion**

- `multi_az` selects the configured Multi-AZ behavior.
- `deletion_protection` prevents accidental DB instance deletion while enabled. It must be disabled before a protected DB instance can be deleted.

**Backups and final snapshot**

- `backup_retention_period` sets automated backup retention.
- `backup_window` sets the preferred daily backup window.
- `skip_final_snapshot` controls whether deletion skips a final snapshot.
- `final_snapshot_identifier` uses a conditional expression: `condition ? value_if_true : value_if_false`.

If `skip_final_snapshot` is true, the expression returns `null`. Otherwise, it supplies `${var.db_identifier}-final-snapshot`. This current name is deterministic; a previous snapshot with the same name can cause a collision on a later deletion. Consider making the identifier unique or supplying it through controlled configuration before repeated create/delete cycles.

**Maintenance, snapshots, and tags**

- `maintenance_window` sets the preferred weekly maintenance window.
- `copy_tags_to_snapshot = true` asks RDS to copy DB instance tags to snapshots.
- `tags` identify the DB instance by name, project, and environment.

## 6. `outputs.tf` – Values exposed to callers

```hcl
output "db_instance_identifier" {
  description = "Identifier of the RDS database instance"
  value       = aws_db_instance.main.identifier
}

output "db_endpoint" {
  description = "Endpoint address of the RDS PostgreSQL instance"
  value       = aws_db_instance.main.endpoint
}

output "db_address" {
  description = "Hostname of the RDS PostgreSQL instance"
  value       = aws_db_instance.main.address
}

output "db_port" {
  description = "Port on which PostgreSQL accepts connections"
  value       = aws_db_instance.main.port
}

output "db_security_group_id" {
  description = "Security group ID attached to the RDS instance"
  value       = aws_security_group.rds.id
}

output "db_subnet_group_name" {
  description = "Name of the RDS DB subnet group"
  value       = aws_db_subnet_group.main.name
}

output "master_user_secret_arn" {
  description = "ARN of the AWS Secrets Manager secret containing the RDS master credentials"
  value       = aws_db_instance.main.master_user_secret[0].secret_arn
}
```

An `output` exposes a value to the module caller, which can reference it as `module.rds.<output_name>`.

- `db_instance_identifier`: AWS DB instance identifier.
- `db_endpoint`: connection endpoint, including hostname and port.
- `db_address`: hostname without the port.
- `db_port`: configured PostgreSQL port.
- `db_security_group_id`: RDS security group ID.
- `db_subnet_group_name`: DB subnet group name.
- `master_user_secret_arn`: ARN of the RDS-managed master secret.

`master_user_secret[0].secret_arn` selects the first object in the provider's master-user-secret list and reads its ARN. It exposes the secret identifier, not the password value. The secret value remains protected by Secrets Manager permissions.

The endpoint/address and secret ARN are computed by AWS and are only known after creation.

## 7. Connections to other modules

| RDS input | Source | Purpose |
|---|---|---|
| `vpc_id` | VPC module | Places the RDS security group in the correct VPC |
| `private_subnet_ids` | VPC module | Supplies private subnets to the DB subnet group |
| `eks_worker_security_group_id` | EKS/network configuration | Restricts PostgreSQL inbound traffic to the intended application source |
| Engine, class, backup and availability values | Environment configuration | Allows dev, staging and prod to use different settings |

The RDS outputs can be consumed by environment-level Terraform and controlled deployment workflows. Do not expose database passwords as ordinary Terraform outputs.

## 8. Deployment-readiness checks

These are checks and improvements to address before an AWS apply. They are not errors reported by `terraform validate`.

1. **Storage validation:** Add validation ensuring `max_allocated_storage` is not less than `allocated_storage`; confirm both values are supported.
2. **Subnet AZ coverage:** Confirm the subnet IDs cover at least two distinct AZs. Current validation checks only list length.
3. **Backup settings:** Validate the backup-retention range and supply valid backup and maintenance window strings.
4. **Final snapshot naming:** Avoid collisions from the current deterministic final snapshot identifier.
5. **EKS source security group:** Verify the supplied group is attached to the source network interfaces used by application pods. Do not assume the EKS control-plane security group is the worker-node group.
6. **Master secret access:** Restrict Secrets Manager read access. Give services dedicated database users/secrets rather than the master credential.
7. **Logical database creation:** Initialize `userdb`, `orderdb`, and `paymentdb` separately; this module provisions the RDS instance only.
8. **Production safeguards:** Review Multi-AZ, deletion protection, backup retention, final snapshots, and maintenance windows.
9. **Regional support:** Confirm engine version, instance class, storage settings, and Multi-AZ support in `ap-south-1`.
10. **Private connectivity:** Confirm EKS nodes can route to RDS and the RDS security group permits the intended source.

## 9. Formatting, initialization, and validation

Commands run from the Munchly project root:

```powershell
terraform fmt -recursive .\terraform\modules\rds\
terraform -chdir=terraform/modules/rds init
terraform -chdir=terraform/modules/rds validate
```

Observed results:

```text
terraform fmt -recursive .\terraform\modules\rds\
terraform\modules\rds\main.tf
terraform\modules\rds\variables.tf

Initializing provider plugins...
- Installing hashicorp/aws v6.74.0...

Terraform has been successfully initialized!

Success! The configuration is valid.
```

The user ran formatting twice; the second run reported no further files to format. Terraform selected AWS provider `hashicorp/aws` version `6.74.0` and created `.terraform.lock.hcl`.

`terraform validate` checks Terraform syntax and internal configuration consistency. It does not create resources, perform an AWS deployment, verify live IAM permissions, guarantee regional capacity, or prove application connectivity. No `terraform apply` is recorded.

## 10. Interview questions

**1. What is Amazon RDS?**  
AWS's managed relational database service. AWS handles many database administration tasks such as provisioning, backups, patching, and supported high-availability options.

**2. Why use a DB subnet group?**  
It tells RDS which VPC subnets it can use for database network placement. It should span at least two Availability Zones.

**3. Why is RDS not publicly accessible?**  
Munchly workloads run in the VPC on EKS. Private placement reduces public exposure and supports private application-to-database communication.

**4. What does the RDS security group do?**  
It controls network traffic to the DB instance. This module allows inbound PostgreSQL TCP traffic from the configured EKS worker-node security group.

**5. Why reference a security group instead of a CIDR?**  
A security-group source identifies permitted network interfaces by security-group membership rather than relying on node IPs that may change.

**6. What is Multi-AZ?**  
A supported RDS Multi-AZ deployment maintains standby capacity in another AZ for failover. It is not the same as a read replica for read scaling.

**7. What is storage autoscaling?**  
RDS can increase allocated storage when supported conditions are met, up to the configured maximum.

**8. What does `manage_master_user_password = true` do?**  
It asks RDS to manage the master password through AWS Secrets Manager instead of requiring a hardcoded password in Terraform.

**9. What is the difference between endpoint and address?**  
The `address` is the DB hostname; the `endpoint` is the connection endpoint including hostname and port.

**10. Does this module create `userdb`, `orderdb`, and `paymentdb`?**  
No. It provisions the RDS instance. The logical databases require a separate initialization step.

**11. What does `publicly_accessible = false` do?**  
It configures the DB instance not to be publicly accessible through a public IP address.

**12. Does successful `terraform validate` mean RDS is deployed?**  
No. It validates Terraform configuration structure. Deployment requires a reviewed plan and apply with appropriate permissions and supported settings.

## 11. Completion checklist

- [x] `variables.tf` created
- [x] `main.tf` defines the DB subnet group
- [x] `main.tf` defines the RDS security group
- [x] `main.tf` defines the PostgreSQL DB instance
- [x] `outputs.tf` exposes connection metadata and master-secret ARN
- [x] Terraform formatting run
- [x] Terraform initialization completed
- [x] AWS provider `hashicorp/aws` v6.74.0 selected
- [x] Terraform validation reported successful
- [ ] Add storage input validation
- [ ] Verify DB subnet AZ diversity
- [ ] Verify EKS worker-node security group source
- [ ] Review backup/maintenance values and final snapshot naming
- [ ] Initialize the three logical databases and configure application users
- [ ] Review and approve an AWS plan
- [ ] Deploy RDS and verify connectivity

**Module status: Terraform configuration written, formatted, initialized, and validated. Deployment-readiness checks remain.**

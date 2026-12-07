# Munchly Terraform – EKS Module

## 1. Purpose and status

This reusable module defines the Munchly Amazon EKS cluster and its managed EC2 worker node group. It is intended to be called by the `dev`, `staging`, and `prod` environment configurations.

**Status:** The user ran `terraform fmt`, initialized the module, and reported that `terraform validate` succeeded. This validates Terraform syntax and configuration consistency; it does not deploy AWS resources or verify live AWS permissions, quotas, regional capacity, or runtime behavior. No apply is recorded.

## 2. Files

```text
terraform/modules/eks/
├── variables.tf
├── main.tf
└── outputs.tf
```

- `variables.tf`: declares values supplied by the calling environment.
- `main.tf`: defines the EKS control plane and managed node group.
- `outputs.tf`: exposes useful values to the calling configuration and deployment tooling.

## 3. Architecture

```text
Jenkins / Administrator
        |
   AWS IAM identity
        |
   EKS Kubernetes API (public + private endpoints)
        |
   Amazon EKS control plane
        |
   Private VPC subnets in two Availability Zones
        |
   EKS managed node group (On-Demand EC2)
        |
   Worker nodes running Munchly Kubernetes pods
```

Worker nodes are placed in private subnets. The public Kubernetes API endpoint is restricted by a CIDR allowlist; the private endpoint supports access from within the VPC.

## 4. `variables.tf` – Inputs

The module inputs assembled for this project are:

| Variable | Type / default | Purpose |
|---|---|---|
| `project_name` | `string` | Project identity used in tags |
| `environment` | `string` | Environment label, such as dev/staging/prod |
| `cluster_name` | `string` | EKS cluster name |
| `cluster_version` | `string` | Requested Kubernetes version |
| `cluster_role_arn` | `string` | IAM role ARN for the EKS control plane |
| `node_role_arn` | `string` | IAM role ARN for EC2 worker nodes |
| `private_subnet_ids` | `list(string)` | Private subnet IDs used by EKS and nodes |
| `instance_types` | `list(string)` | EC2 instance type choices for nodes |
| `desired_size` | `number`, default `2` | Target number of worker nodes |
| `min_size` | `number`, default `2` | Minimum worker-node count |
| `max_size` | `number`, default `4` | Maximum worker-node count |
| `disk_size` | `number`, default `20` | Worker-node root disk size in GiB |
| `cluster_endpoint_public_access_cidrs` | `list(string)` | Public source CIDRs allowed to reach the API endpoint |

### Variable concepts

- `variable` declares an input that the caller supplies.
- `type` constrains the kind of value Terraform accepts. `list(string)` is a list of text values; `number` is numeric.
- `default` supplies a value when the caller does not override it.
- `description` documents the intended use of an input.
- The `private_subnet_ids` validation checks `length(var.private_subnet_ids) >= 2`. `length` counts list elements; the condition requires at least two private subnet IDs. If it fails, Terraform displays the configured `error_message`.
- The `instance_types`, Kubernetes version, and public API CIDR allowlist are environment inputs rather than hardcoded module values. Confirm version support, EC2 type support, and regional/AZ capacity before deployment.
- The public endpoint allowlist should contain the trusted Jenkins public IP as a `/32` when appropriate. Avoid `0.0.0.0/0`.

The `desired_size = 2`, `min_size = 2`, and `max_size = 4` defaults configure the managed node group's target and permitted size range. They do not, by themselves, configure CPU-based node autoscaling or Kubernetes pod autoscaling.

## 5. `main.tf` – Resources

### 5.1 EKS cluster

```hcl
resource "aws_eks_cluster" "main" {
  name     = var.cluster_name
  role_arn = var.cluster_role_arn
  version  = var.cluster_version

  access_config {
    authentication_mode                         = "API_AND_CONFIG_MAP"
    bootstrap_cluster_creator_admin_permissions = true
  }

  vpc_config {
    subnet_ids              = var.private_subnet_ids
    endpoint_private_access = true
    endpoint_public_access  = true
    public_access_cidrs     = var.cluster_endpoint_public_access_cidrs
  }

  tags = {
    Name        = var.cluster_name
    Project     = var.project_name
    Environment = var.environment
  }
}
```

**Resource declaration**

- `resource` tells Terraform to manage an infrastructure object.
- `aws_eks_cluster` is the AWS provider resource type.
- `main` is the Terraform-local resource name. Other expressions in this module refer to it as `aws_eks_cluster.main`.

**Cluster arguments**

- `name` sets the EKS cluster name from the input variable.
- `role_arn` supplies the IAM role assumed by the EKS control plane.
- `version` supplies the Kubernetes version requested for the cluster.

**`access_config`**

- `authentication_mode = "API_AND_CONFIG_MAP"` enables both EKS access entries (API) and the `aws-auth` ConfigMap authentication mechanism.
- `bootstrap_cluster_creator_admin_permissions = true` grants the identity that creates the cluster initial cluster-admin permissions. This is powerful access; protect the AWS identity used by the infrastructure pipeline.

**`vpc_config`**

- `subnet_ids` supplies the selected private subnet IDs for the EKS cluster's VPC configuration.
- `endpoint_private_access = true` enables access to the Kubernetes API endpoint from within the VPC.
- `endpoint_public_access = true` enables the public API endpoint.
- `public_access_cidrs` restricts public endpoint access to the supplied source CIDR ranges.

The CIDR allowlist is a network restriction, not Kubernetes authentication or authorization. Jenkins still needs AWS IAM authentication and EKS permissions.

**Tags**

`Name`, `Project`, and `Environment` identify the resource for organization, filtering, and cost-management purposes.

### 5.2 Managed node group

```hcl
resource "aws_eks_node_group" "main" {
  cluster_name    = aws_eks_cluster.main.name
  node_group_name = "${var.cluster_name}-node-group"
  node_role_arn   = var.node_role_arn

  subnet_ids     = var.private_subnet_ids
  instance_types = var.instance_types
  capacity_type  = "ON_DEMAND"
  disk_size      = var.disk_size

  scaling_config {
    desired_size = var.desired_size
    min_size     = var.min_size
    max_size     = var.max_size
  }

  update_config {
    max_unavailable = 1
  }

  tags = {
    Name        = "${var.cluster_name}-node-group"
    Project     = var.project_name
    Environment = var.environment
  }
}
```

- `aws_eks_node_group` is the managed node group resource type; `main` is its local Terraform name.
- `cluster_name = aws_eks_cluster.main.name` reads the cluster name from the cluster resource. This reference creates an implicit dependency so Terraform creates the cluster before its node group.
- `node_group_name` builds a name from the cluster name. `${...}` is Terraform string interpolation.
- `node_role_arn` supplies the IAM role used by the worker nodes.
- `subnet_ids` places worker nodes in private subnets.
- `instance_types` supplies the EC2 instance type list.
- `capacity_type = "ON_DEMAND"` selects On-Demand EC2 capacity rather than Spot.
- `disk_size` sets each node's root disk size in GiB.

**`scaling_config`**

- `desired_size`: target node count.
- `min_size`: minimum node count.
- `max_size`: maximum node count.

This controls EC2 worker-node capacity. It is different from Kubernetes HPA, which scales pod replicas.

**`update_config`**

`max_unavailable = 1` limits the number of nodes that can be unavailable at once during a managed node group update. It does not alone guarantee application availability; replicas, disruption budgets, and spare capacity matter too.

**Tags**

The node group receives `Name`, `Project`, and `Environment` tags.

## 6. `outputs.tf` – Exported values

```hcl
output "cluster_name" {
  description = "Name of the EKS cluster"
  value       = aws_eks_cluster.main.name
}

output "cluster_endpoint" {
  description = "Endpoint URL of the cluster"
  value       = aws_eks_cluster.main.endpoint
}

output "cluster_certificate_authority_data" {
  description = "Certificate authority data for the EKS cluster"
  value       = aws_eks_cluster.main.certificate_authority[0].data
}

output "cluster_security_group_id" {
  description = "Security group ID associated with the EKS cluster"
  value       = aws_eks_cluster.main.vpc_config[0].cluster_security_group_id
}

output "node_group_name" {
  description = "Name of the EKS managed node group"
  value       = aws_eks_node_group.main.node_group_name
}

output "node_group_arn" {
  description = "ARN of the EKS managed node group"
  value       = aws_eks_node_group.main.arn
}

output "node_group_status" {
  description = "Status of the EKS managed node group"
  value       = aws_eks_node_group.main.status
}
```

An `output` makes a resource attribute available to the module caller. For example, the caller can refer to `module.eks.cluster_name`.

- `cluster_name`: cluster name.
- `cluster_endpoint`: Kubernetes API endpoint URL.
- `cluster_certificate_authority_data`: Base64-encoded CA certificate data used by Kubernetes clients to verify the API server's identity.
- `cluster_security_group_id`: ID of the security group associated with the EKS cluster.
- `node_group_name`: managed node group name.
- `node_group_arn`: managed node group ARN.
- `node_group_status`: status reported for the managed node group.

### Why `[0]` is used

The AWS provider exposes `certificate_authority` and `vpc_config` as list-like nested attributes. `[0]` selects the first object in each list:

- `certificate_authority[0].data` selects the first CA object and reads its `data`.
- `vpc_config[0].cluster_security_group_id` selects the first VPC configuration object and reads the cluster security group ID.

The CA data verifies the API server's identity; it does not grant Jenkins access. The cluster security group is not automatically the security group for every worker node or the future Application Load Balancer.

## 7. How the modules connect

| EKS module input | Source | Why it is needed |
|---|---|---|
| `private_subnet_ids` | VPC module output | Places EKS and nodes in the VPC's private subnets |
| `cluster_role_arn` | IAM module output | Role for the EKS control plane |
| `node_role_arn` | IAM module output | Role for EC2 worker nodes |
| Cluster name/version, instance type, sizing | Environment configuration | Environment-specific settings |
| Public endpoint CIDR allowlist | Environment configuration | Restricts public Kubernetes API access |

The environment/root configuration should ensure EKS creation waits for the required IAM role policy attachments. A reference to a role ARN alone may not create a dependency on separate policy-attachment resources; a module-level dependency on the IAM module can enforce the intended ordering.

## 8. Before deploying to AWS

These are outstanding deployment-readiness checks, not errors reported by `terraform validate`:

1. **VPC CNI permissions:** The IAM module intentionally omitted the Amazon VPC CNI policy from the worker-node role. Configure dedicated VPC CNI permissions (for example, an appropriate EKS Pod Identity or IRSA arrangement) before relying on pod networking.
2. **Jenkins access:** Ensure the IAM identity used by the application pipeline has an EKS access entry and appropriate access policy/RBAC permissions. The cluster-creator bootstrap permission applies to the identity that creates the cluster.
3. **Public API allowlist:** Supply the trusted Jenkins public IP CIDR, typically `/32`; do not open the endpoint to `0.0.0.0/0`.
4. **Kubernetes version:** Confirm the requested version is supported in the target region at deployment time.
5. **EC2 capacity:** Confirm selected instance types are supported and available in the selected Availability Zones, and have enough CPU and memory for Kubernetes system components and workloads.
6. **Private subnet egress:** Verify NAT gateway routes or suitable VPC endpoints provide required outbound connectivity, including image pulls and AWS service access.
7. **IAM ordering:** Ensure required cluster and node role policies are attached before creating EKS resources.
8. **Environment inputs:** Review all environment-specific values before creating a plan.

## 9. Formatting and validation

Commands used:

```powershell
terraform fmt -recursive .\terraform\modules\eks\
terraform -chdir=terraform/modules/eks init
terraform -chdir=terraform/modules/eks validate
```

The user reported successful validation. Expected output:

```text
Success! The configuration is valid.
```

`terraform validate` checks Terraform syntax and internal configuration consistency. It does not create AWS resources, verify actual AWS permissions, guarantee EC2 capacity, or prove runtime connectivity. No `terraform apply` or AWS deployment is recorded for this module.

## 10. Interview questions

**1. What is Amazon EKS?**  
AWS's managed Kubernetes service. AWS manages the Kubernetes control plane; worker compute is provided by managed node groups or other supported compute options.

**2. What is the difference between the control plane and worker nodes?**  
The control plane manages and coordinates the cluster. Worker nodes provide compute where application pods run.

**3. Why put worker nodes in private subnets?**  
It reduces direct public exposure of the worker instances. Controlled outbound access can be provided through NAT gateways or VPC endpoints.

**4. Why enable both public and private API endpoints?**  
The private endpoint supports VPC clients. The public endpoint can support approved external clients, such as locally hosted Jenkins, when their source IP is allowlisted.

**5. Does the CIDR allowlist authenticate Jenkins?**  
No. It is a network-level restriction. Jenkins still needs IAM authentication and Kubernetes authorization.

**6. What is the purpose of the EKS cluster IAM role?**  
It is assumed by the EKS control plane so the service can perform required AWS operations.

**7. What is the purpose of the worker-node IAM role?**  
It grants worker nodes the AWS permissions needed for node-level operations. Workload-specific AWS access should generally use workload identity rather than broad node permissions.

**8. What does `ON_DEMAND` mean?**  
The managed node group requests On-Demand EC2 capacity rather than Spot capacity.

**9. How is node group scaling different from HPA?**  
Node group scaling changes the number of EC2 worker nodes. HPA changes the number of pod replicas.

**10. What does `max_unavailable = 1` do?**  
It limits how many nodes can be unavailable simultaneously during a managed node group update.

**11. Why does the CA output use `[0].data`?**  
The provider exposes CA information as a list of objects. `[0]` selects the first object and `.data` reads its certificate data.

**12. Does successful `terraform validate` mean EKS is deployed?**  
No. It validates configuration structure. Deployment requires a reviewed plan and apply with suitable AWS credentials, permissions, quotas, and supported resource settings.

## 11. Completion checklist

- [x] `variables.tf` created
- [x] EKS cluster resource defined
- [x] Managed node group resource defined
- [x] Seven outputs defined
- [x] Cluster security group output references `cluster_security_group_id`
- [x] Terraform formatting run
- [x] Terraform initialization completed
- [x] Terraform validation reported successful
- [ ] Environment values supplied and reviewed
- [ ] Dedicated VPC CNI permissions configured
- [ ] Jenkins EKS access configured
- [ ] AWS plan reviewed and approved
- [ ] EKS resources deployed and verified

**Module status: Terraform configuration completed and validated; AWS deployment-readiness tasks remain.**

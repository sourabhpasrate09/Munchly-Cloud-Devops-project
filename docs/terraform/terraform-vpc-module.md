# Munchly --- Terraform VPC Module Documentation

**Module:** `terraform/modules/vpc/`\
**AWS region:** `ap-south-1` (Mumbai)\
**Verified locally:** `terraform fmt`, `terraform init`, and
`terraform validate` succeeded.

## 1. Module purpose

This module creates the network foundation for Munchly:

-   One VPC.
-   An Internet Gateway attached to the VPC.
-   Public and private subnets across at least two Availability Zones.
-   A shared public route table and public subnet associations.
-   Elastic IPs and NAT Gateways.
-   One private route table per private subnet.
-   Private default routes through NAT Gateways and private subnet
    associations.

Intended placement: - Public subnets: internet-facing load balancer and
NAT Gateways. - Private subnets: EKS worker nodes and other private
workloads; RDS can use private subnets. - NAT Gateway: outbound IPv4
connectivity initiated from private subnets.

This module does not create EKS, RDS, an ALB, or Kubernetes workloads.

## 2. Files and how they connect

``` text
terraform/
└── modules/
    └── vpc/
        ├── variables.tf
        ├── main.tf
        ├── outputs.tf
        ├── .terraform.lock.hcl
        └── .terraform/       # generated working directory; do not commit
```

Terraform loads all `.tf` files in this directory as one module. File
names organize the code; they do not define execution order.

``` text
Environment configuration (dev/staging/prod)
          | supplies input values
          v
     variables.tf
          | var.project_name, var.vpc_cidr, ...
          v
        main.tf  ---> AWS network resources
          |
          v
      outputs.tf
          |
          v
   EKS / RDS / other modules
```

The environment caller files were not part of this module review. The
examples below explain the module interface and how a caller can consume
it; they do not claim that those callers have already been implemented.

------------------------------------------------------------------------

## 3. `variables.tf` --- inputs

Variables make the module reusable. The environment configuration
supplies values for dev, staging, and production.

### `project_name`

``` hcl
variable "project_name" {
  description = "name of the project"
  type        = string
}
```

-   `variable "project_name"` declares an input named `project_name`.
-   `description` documents the input.
-   `type = string` requires one text value, for example `"munchly"`.
-   No default is set, so the caller must supply it.

**Referenced in `main.tf`:** `var.project_name` is used in resource Name
tags and the `Project` tag. For example,
`"${var.project_name}-${var.environment}-vpc"` becomes `munchly-dev-vpc`
when the inputs are `munchly` and `dev`.

### `environment`

``` hcl
variable "environment" {
  description = "Deployment environment"
  type        = string
}
```

-   Declares the environment label.
-   `string` is appropriate for one value such as `dev`, `staging`, or
    `prod`.
-   It has no default, so the caller supplies it.

\*\*Referenced in
`main.tf:**`var.environment`is included in resource names and`Environment\`
tags.

### `vpc_cidr`

``` hcl
variable "vpc_cidr" {
  description = "CIDR block for the vpc"
  type        = string
}
```

-   Declares the IPv4 CIDR range for the VPC.
-   It is a `string` because one VPC receives one CIDR, such as
    `"10.0.0.0/16"`.
-   It is passed to the VPC through `cidr_block = var.vpc_cidr`.

**Reference chain:** caller value → `var.vpc_cidr` →
`aws_vpc.main.cidr_block` → output `vpc_cidr`.

### `availability_zones`

``` hcl
variable "availability_zones" {
  description = "Availability zones for the vpc"
  type        = list(string)

  validation {
    condition     = length(var.availability_zones) >= 2
    error_message = "At least two Availability Zones are required."
  }
}
```

-   `list(string)` means an ordered list of text values, for example
    `["ap-south-1a", "ap-south-1b"]`.
-   `length(...)` returns the number of list elements.
-   `>= 2` requires at least two AZs.
-   The `validation` block checks the input and displays the custom
    error if the condition is false.

**Referenced in both subnet resources:**
`var.availability_zones[count.index]` places subnet instance 0 in AZ 0,
instance 1 in AZ 1, and so on.

### `public_subnet_cidrs`

``` hcl
variable "public_subnet_cidrs" {
  description = "CIDR block for the public subnets"
  type        = list(string)

  validation {
    condition     = length(var.public_subnet_cidrs) == length(var.availability_zones)
    error_message = "The number of public subnets must match the number of Availability Zones."
  }
}
```

-   This is a list because the module creates multiple public subnets.
-   Example: `["10.0.1.0/24", "10.0.2.0/24"]`.
-   The validation requires one public subnet CIDR per AZ.
-   `==` requires both list lengths to be equal.

**Referenced in `aws_subnet.public`:** it controls `count` and supplies
each subnet's `cidr_block`.

### `private_subnet_cidrs`

``` hcl
variable "private_subnet_cidrs" {
  description = "CIDR block for the private subnets"
  type        = list(string)

  validation {
    condition     = length(var.private_subnet_cidrs) == length(var.availability_zones)
    error_message = "The number of private subnets must match the number of Availability Zones."
  }
}
```

-   Holds the CIDR range for each private subnet.
-   Example: `["10.0.11.0/24", "10.0.12.0/24"]`.
-   Validation requires the private subnet count to match the AZ count.

**Referenced by:** private subnet creation, private route-table
creation, and private route creation.

### `nat_gateway_count`

The final validation condition used in the module is:

``` hcl
validation {
  condition = (
    var.nat_gateway_count >= 1 &&
    var.nat_gateway_count <= length(var.public_subnet_cidrs) &&
    (
      var.nat_gateway_count == 1 ||
      var.nat_gateway_count == length(var.private_subnet_cidrs)
    )
  )
  error_message = "NAT Gateway count must be at least 1 and cannot exceed the number of public subnets."
}
```

-   `type = number` means this input is numeric.
-   `>= 1` requires at least one NAT Gateway.
-   `<= length(var.public_subnet_cidrs)` prevents requesting more NAT
    Gateways than public subnets.
-   `== 1` allows one shared NAT Gateway.
-   `== length(var.private_subnet_cidrs)` allows one NAT Gateway per
    private subnet.
-   `&&` means all the outer conditions must be true.
-   `||` means either NAT layout alternative can be true.

The intended supported configurations are one shared NAT Gateway, or one
NAT Gateway for every private subnet. For two private subnets, valid
counts are 1 or 2.

**Referenced by:** `aws_eip.nat` and `aws_nat_gateway.nat` to determine
their `count`, and by the private route's conditional expression to
choose a NAT Gateway.

**Validation scope:** These input checks do not test CIDR overlap,
whether AZ names are valid for the account/region, or AWS service
quotas.

------------------------------------------------------------------------

## 4. `main.tf` --- resources, line by line

Terraform resource syntax:

``` hcl
resource "PROVIDER_RESOURCE_TYPE" "LOCAL_NAME" {
  argument = value
}
```

-   `resource` declares infrastructure Terraform should manage.
-   `aws_vpc` is the AWS provider resource type.
-   `main` is the Terraform-local name used in references.
-   `aws_vpc.main.id` means the ID attribute of the resource declared as
    `aws_vpc.main`.

### 4.1 VPC

``` hcl
resource "aws_vpc" "main" {
  cidr_block           = var.vpc_cidr
  enable_dns_support   = true
  enable_dns_hostnames = true

  tags = {
    Name        = "${var.project_name}-${var.environment}-vpc"
    Environment = var.environment
    Project     = var.project_name
  }
}
```

-   `resource "aws_vpc" "main"` declares the VPC; its local Terraform
    reference is `aws_vpc.main`.
-   `cidr_block` assigns the range supplied through `var.vpc_cidr`.
-   `enable_dns_support = true` enables DNS resolution support in the
    VPC.
-   `enable_dns_hostnames = true` enables DNS hostnames for eligible
    resources in the VPC.
-   `tags` add searchable metadata.
-   `Name` builds a human-readable name from project and environment.
-   `Environment` and `Project` support filtering and identification.

**Why:** Every subnet and route table belongs to this VPC.

**References:** `aws_vpc.main.id` is used as `vpc_id` by the Internet
Gateway, subnets, and route tables. `aws_vpc.main.cidr_block` is
exported as `vpc_cidr`.

### 4.2 Internet Gateway

``` hcl
resource "aws_internet_gateway" "igw" {
  vpc_id = aws_vpc.main.id

  tags = {
    Name        = "${var.project_name}-${var.environment}-igw"
    Environment = var.environment
    Project     = var.project_name
  }
}
```

-   Declares an Internet Gateway named `igw` in Terraform.
-   `vpc_id = aws_vpc.main.id` attaches it to this VPC. This reference
    also creates an implicit dependency on the VPC.
-   Tags identify the gateway.

**Why:** An Internet Gateway provides internet connectivity to resources
with appropriate public routing and public addressing. Merely attaching
an IGW does not make every subnet public.

**References:** `aws_internet_gateway.igw.id` is the `gateway_id` in the
public default route and is exported as `internet_gateway_id`.

### 4.3 Public subnets

``` hcl
resource "aws_subnet" "public" {
  count                   = length(var.public_subnet_cidrs)
  vpc_id                  = aws_vpc.main.id
  cidr_block              = var.public_subnet_cidrs[count.index]
  availability_zone       = var.availability_zones[count.index]
  map_public_ip_on_launch = true

  tags = {
    Name        = "${var.project_name}-${var.environment}-public-${count.index + 1}"
    Environment = var.environment
    Project     = var.project_name
    Type        = "Public"
  }
}
```

-   Declares public subnet instances.
-   `count` creates one subnet per public CIDR.
-   `vpc_id` places each subnet in the VPC.
-   `cidr_block` selects the CIDR at the current index.
-   `availability_zone` selects the AZ at the same index.
-   `count.index` is zero-based: 0, 1, and so on.
-   `map_public_ip_on_launch = true` requests automatic public IPv4
    assignment for eligible instances launched in the subnet. This
    setting alone does not make the subnet public; a route to the IGW is
    also needed.
-   `Name` uses `count.index + 1` so names start at 1 rather than 0.
-   Tags identify project, environment, and subnet type.

**Why:** Intended for resources such as an internet-facing load balancer
and NAT Gateways.

**References:** `aws_subnet.public[count.index].id` is used by public
route-table associations and NAT Gateways. `aws_subnet.public[*].id`
exports all public subnet IDs.

### 4.4 Private subnets

``` hcl
resource "aws_subnet" "private" {
  count             = length(var.private_subnet_cidrs)
  vpc_id            = aws_vpc.main.id
  cidr_block        = var.private_subnet_cidrs[count.index]
  availability_zone = var.availability_zones[count.index]

  tags = {
    Name        = "${var.project_name}-${var.environment}-private-${count.index + 1}"
    Environment = var.environment
    Project     = var.project_name
    Type        = "Private"
  }
}
```

-   `count` creates one private subnet per private CIDR.
-   `vpc_id` places each subnet in the VPC.
-   `cidr_block` selects the current private CIDR.
-   `availability_zone` selects the matching AZ.
-   Tags identify the subnet.

There is no `map_public_ip_on_launch = true` here.

**Why:** Intended for EKS worker nodes and other workloads that should
not be directly exposed to the public internet.

**Important:** A subnet's public/private behavior is determined by its
effective routes, not just its name or public-IP setting. This module
associates private subnets with route tables whose default route points
to a NAT Gateway, not directly to the IGW.

**References:** Private route tables and private associations reference
individual private subnet instances. `aws_subnet.private[*].id` exports
all private subnet IDs.

### 4.5 Public route table

``` hcl
resource "aws_route_table" "public" {
  vpc_id = aws_vpc.main.id

  tags = {
    Name        = "${var.project_name}-${var.environment}-public-rt"
    Environment = var.environment
    Project     = var.project_name
    Type        = "Public"
  }
}
```

-   Declares one shared public route table.
-   `vpc_id` places it in the VPC.
-   Tags identify it.

**Why:** Route tables hold rules that direct traffic leaving associated
subnets.

**References:** Its ID is used by the public route and public
associations, and exported as `public_route_table_id`.

### 4.6 Public route to the Internet Gateway

``` hcl
resource "aws_route" "public_internet" {
  route_table_id         = aws_route_table.public.id
  destination_cidr_block = "0.0.0.0/0"
  gateway_id             = aws_internet_gateway.igw.id
}
```

-   Declares a route in the public route table.
-   `route_table_id` identifies the table receiving the route.
-   `0.0.0.0/0` means all IPv4 destinations not matched by a
    more-specific route.
-   `gateway_id` directs that traffic to the Internet Gateway.

**Why:** Provides a default internet route for subnets associated with
this public route table, subject to public addressing and security
rules.

**References:** It consumes `aws_route_table.public.id` and
`aws_internet_gateway.igw.id`. The NAT Gateway explicitly depends on
this route.

### 4.7 Public subnet associations

``` hcl
resource "aws_route_table_association" "public" {
  count          = length(aws_subnet.public)
  subnet_id      = aws_subnet.public[count.index].id
  route_table_id = aws_route_table.public.id
}
```

-   Declares subnet-to-route-table associations.
-   `count` creates one association for each public subnet.
-   `subnet_id` selects the current public subnet.
-   `route_table_id` selects the shared public route table.

**Why:** Creating a route table does not attach it to a subnet. This
resource makes each public subnet use the public route table.

**References:** It uses public subnet IDs and the public route table ID.
NAT Gateway creation explicitly waits for these associations.

### 4.8 Elastic IPs

``` hcl
resource "aws_eip" "nat" {
  count  = var.nat_gateway_count
  domain = "vpc"

  tags = {
    Name        = "${var.project_name}-${var.environment}-nat-eip-${count.index + 1}"
    Environment = var.environment
    Project     = var.project_name
    Type        = "NAT"
  }
}
```

-   Declares Elastic IP addresses.
-   `count` creates one EIP per requested NAT Gateway.
-   `domain = "vpc"` allocates the address for use with VPC resources.
-   Tags identify the address and its purpose.

**Why:** A public NAT Gateway uses an Elastic IP as its public source
address for outbound internet communication.

**References:** `aws_eip.nat[count.index].id` supplies the allocation ID
to the matching NAT Gateway.

### 4.9 NAT Gateways

``` hcl
resource "aws_nat_gateway" "nat" {
  count         = var.nat_gateway_count
  allocation_id = aws_eip.nat[count.index].id
  subnet_id     = aws_subnet.public[count.index].id

  tags = {
    Name        = "${var.project_name}-${var.environment}-nat-${count.index + 1}"
    Environment = var.environment
    Project     = var.project_name
    Type        = "NAT"
  }

  depends_on = [
    aws_route.public_internet,
    aws_route_table_association.public
  ]
}
```

-   Declares NAT Gateway instances.
-   `count` determines how many are created.
-   `allocation_id` attaches the corresponding EIP.
-   `subnet_id` places each NAT Gateway in the corresponding public
    subnet.
-   Tags identify each gateway.
-   `depends_on` explicitly orders NAT Gateway creation after the public
    route and public subnet associations.

The references to the EIP and subnet also create implicit dependencies.
Explicit dependencies are used where the required ordering is not fully
represented by the NAT Gateway's argument references.

**Why:** Allows private subnet resources to initiate outbound IPv4
connections without accepting unsolicited inbound internet connections
through the NAT Gateway.

**References:** Private routes reference `aws_nat_gateway.nat`. NAT
Gateways reference `aws_eip.nat` and `aws_subnet.public`.

### 4.10 Private route tables

``` hcl
resource "aws_route_table" "private" {
  count  = length(var.private_subnet_cidrs)
  vpc_id = aws_vpc.main.id

  tags = {
    Name        = "${var.project_name}-${var.environment}-private-rt-${count.index + 1}"
    Environment = var.environment
    Project     = var.project_name
    Type        = "Private"
  }
}
```

-   Declares private route-table instances.
-   `count` creates one route table per private subnet CIDR.
-   `vpc_id` places each route table in the VPC.
-   Tags give each table a numbered name and identify it as private.

**Why:** Separate route tables allow each private subnet to use a local
NAT Gateway in the two-NAT layout, or a shared NAT Gateway in the
one-NAT layout.

**References:** Private routes and private subnet associations use
`aws_route_table.private[count.index].id`. The list of IDs is exported
through `private_route_table_ids`.

### 4.11 Private routes through NAT Gateways

``` hcl
resource "aws_route" "private_nat" {
  count                  = length(var.private_subnet_cidrs)
  route_table_id         = aws_route_table.private[count.index].id
  destination_cidr_block = "0.0.0.0/0"

  nat_gateway_id = aws_nat_gateway.nat[
    var.nat_gateway_count == 1 ? 0 : count.index
  ].id
}
```

-   `count` creates one default route per private subnet.
-   `route_table_id` selects the private route table at the same index.
-   `0.0.0.0/0` matches all IPv4 destinations not matched by a
    more-specific route.
-   `nat_gateway_id` selects the NAT Gateway that receives the traffic.

The expression `condition ? value_if_true : value_if_false` is a
conditional expression:

``` hcl
var.nat_gateway_count == 1 ? 0 : count.index
```

-   If there is one NAT Gateway, every private route uses NAT index 0.
-   Otherwise, each private route uses the matching index. The input
    validation is intended to ensure this means one NAT Gateway per
    private subnet.

For two private subnets:

  NAT configuration   Private route 1   Private route 2
  ------------------- ----------------- -----------------
  One NAT             NAT 1             NAT 1
  Two NATs            NAT 1             NAT 2

**Why:** Without this default route, the private route table has no
route to send general IPv4 internet-bound traffic through the NAT
Gateway.

**References:** Each route references the matching private route table
and the selected NAT Gateway. These references create implicit
dependencies.

### 4.12 Private subnet associations

``` hcl
resource "aws_route_table_association" "private" {
  count          = length(aws_subnet.private)
  subnet_id      = aws_subnet.private[count.index].id
  route_table_id = aws_route_table.private[count.index].id
}
```

-   `count` creates one association per private subnet.
-   `subnet_id` selects the current private subnet.
-   `route_table_id` selects the private route table at the same index.

**Why:** A route table must be associated with a subnet for that subnet
to use its routes. Without this association, the subnet retains its
existing association, normally the VPC main route table.

**References:** Connects each `aws_subnet.private` instance to its
corresponding `aws_route_table.private` instance.

------------------------------------------------------------------------

## 5. How references and indexing work

### Resource references

A reference such as `aws_vpc.main.id` means: - `aws_vpc`: provider
resource type. - `main`: Terraform-local resource name. - `id`:
attribute exported by that resource.

References both pass real values (such as resource IDs) and allow
Terraform to infer dependency ordering.

### `count.index`

`count.index` is zero-based:

  Instance     `count.index`   Display suffix `count.index + 1`
  ---------- --------------- ----------------------------------
  First                    0                                  1
  Second                   1                                  2

It pairs the first subnet CIDR with the first AZ, the second CIDR with
the second AZ, and so on.

### Splat expression `[*].id`

For example:

``` hcl
aws_subnet.private[*].id
```

collects the IDs of all counted private subnet instances into a list.
This is useful for module outputs and for passing subnet IDs to EKS.

------------------------------------------------------------------------

## 6. `outputs.tf` --- exported values

Outputs expose resource attributes to the calling configuration and
other modules.

### VPC ID

``` hcl
output "vpc_id" {
  description = "ID of the VPC"
  value       = aws_vpc.main.id
}
```

Declares `vpc_id` and exports the VPC's ID. EKS and other modules can
use it to identify the network.

### VPC CIDR

``` hcl
output "vpc_cidr" {
  description = "CIDR block of the VPC"
  value       = aws_vpc.main.cidr_block
}
```

Exports the VPC's CIDR range for other network configuration.

### Internet Gateway ID

``` hcl
output "internet_gateway_id" {
  description = "ID of the Internet Gateway"
  value       = aws_internet_gateway.igw.id
}
```

Exports the Internet Gateway ID.

### Public subnet IDs

``` hcl
output "public_subnet_ids" {
  description = "IDs of the public subnets"
  value       = aws_subnet.public[*].id
}
```

Exports a list containing all public subnet IDs. An internet-facing load
balancer can consume these IDs.

### Private subnet IDs

``` hcl
output "private_subnet_ids" {
  description = "IDs of the private subnets"
  value       = aws_subnet.private[*].id
}
```

Exports all private subnet IDs. The EKS module is intended to consume
these for private worker-node placement.

### NAT Gateway IDs

``` hcl
output "nat_gateway_ids" {
  description = "IDs of the NAT Gateways"
  value       = aws_nat_gateway.nat[*].id
}
```

Exports all NAT Gateway IDs as a list.

### Public route table ID

``` hcl
output "public_route_table_id" {
  description = "ID of the public route table"
  value       = aws_route_table.public.id
}
```

Exports the shared public route table ID.

### Private route table IDs

``` hcl
output "private_route_table_ids" {
  description = "IDs of the private route tables"
  value       = aws_route_table.private[*].id
}
```

Exports all private route table IDs.

### How another module consumes an output

If the root configuration calls this child module using the local name
`vpc`, its outputs are referenced as:

``` hcl
module.vpc.vpc_id
module.vpc.public_subnet_ids
module.vpc.private_subnet_ids
```

Illustrative EKS module inputs:

``` hcl
module "eks" {
  # source and other EKS inputs would be declared here
  vpc_id     = module.vpc.vpc_id
  subnet_ids = module.vpc.private_subnet_ids
}
```

This illustrates the module interface; it is not evidence that the EKS
module call has already been written or validated.

------------------------------------------------------------------------

## 7. Traffic flow

### Public subnet

``` text
Resource in public subnet
        |
        v
Public subnet route-table association
        |
        v
Public route table
        | 0.0.0.0/0
        v
Internet Gateway
        |
        v
Internet
```

A resource also needs suitable public addressing and security rules for
the communication it needs.

### Private subnet

``` text
EKS node / private workload
        |
        v
Private subnet association
        |
        v
Private route table
        | 0.0.0.0/0
        v
NAT Gateway in public subnet
        |
        v
Internet Gateway
        |
        v
Internet
```

The NAT Gateway translates the source address for outbound IPv4
connections. Return traffic for connections initiated from the private
side can return through the NAT Gateway. It does not allow unsolicited
inbound internet connections to private resources.

### One NAT versus two NAT Gateways

  ------------------------------------------------------------------------
  Environment                  NAT count Route behavior   Trade-off
  design                                                  
  ---------------- --------------------- ---------------- ----------------
  Dev                                  1 Both private     Lower cost,
                                         route tables use shared outbound
                                         the same NAT     dependency

  Staging                              1 Both private     Lower cost,
                                         route tables use shared outbound
                                         the same NAT     dependency

  Production                           2 Each private     AZ-local egress
                                         route table uses and better fault
                                         its              isolation,
                                         corresponding    higher cost
                                         NAT              
  ------------------------------------------------------------------------

**Availability caveat:** Two NAT Gateways do not automatically provide
cross-AZ failover. Each private route table points to its corresponding
NAT Gateway. If one fails, the associated private subnet's outbound
route is affected until recovery or a route change is made.

With one NAT Gateway shared by both private subnets, its failure affects
outbound internet connectivity for both. Inbound traffic to a public
load balancer and traffic that remains inside the VPC do not normally
depend on NAT. VPC endpoints can separately provide private connectivity
to supported AWS services.

------------------------------------------------------------------------

## 8. Validation and commands performed

Commands were run from the Munchly project root.

### Format

``` powershell
terraform fmt -recursive .\terraform\modules\vpc\
```

**Observed:** Terraform formatted `main.tf`, `outputs.tf`, and
`variables.tf`.

**Purpose:** Standardizes Terraform formatting. It does not validate AWS
deployment or create infrastructure.

### Initialize

``` powershell
terraform -chdir=terraform/modules/vpc init
```

**Observed:** - Terraform initialized successfully. - AWS provider
`hashicorp/aws` version `6.74.0` was installed. - `.terraform.lock.hcl`
was created.

**Purpose:** Initializes the working directory and downloads provider
plugins. It does not create AWS resources.

Commit `.terraform.lock.hcl` so the selected provider version and
checksums remain consistent. Do not commit the generated `.terraform/`
directory.

### Validate

``` powershell
terraform validate
```

**Observed output:**

``` text
Success! The configuration is valid.
```

**Purpose:** Checks Terraform syntax and internal configuration
consistency that Terraform can validate locally.

**This does not prove:** - AWS credentials work. - AZ names are valid
and available to the account. - CIDR ranges do not overlap. - AWS quotas
are sufficient. - AWS will successfully provision the resources. - NAT
traffic works in a deployed VPC. - EKS or RDS integration works.

No `terraform plan` or `terraform apply` result is recorded here. The
module is locally formatted, initialized, and validated; it has not been
demonstrated as deployed infrastructure.

------------------------------------------------------------------------

## 9. Design considerations for later hardening

These are follow-up considerations, not features claimed as implemented:

1.  **CIDR overlap:** Ensure VPC and subnet CIDRs do not overlap each
    other or connected networks.
2.  **AZ availability:** Confirm configured AZ names are valid for the
    AWS account and selected region.
3.  **NAT cost:** NAT Gateways have hourly and data-processing charges.
    One per AZ improves AZ-local egress but costs more.
4.  **VPC endpoints:** Consider S3, ECR API, ECR Docker registry,
    CloudWatch, and Systems Manager endpoints to reduce NAT dependence
    for supported AWS traffic.
5.  **IPv6:** This module currently defines IPv4 routing. IPv6 needs
    separate design and resources.
6.  **Security controls:** Review security groups, network ACLs, subnet
    tags, endpoint policies, and logging separately.
7.  **NAT failure handling:** Cross-AZ failover is not configured by the
    current route design.

------------------------------------------------------------------------

## 10. Interview questions

**1. What is a VPC?**\
An isolated virtual network in AWS where resources such as EC2
instances, EKS worker nodes, and RDS databases can be placed.

**2. What makes a subnet public or private?**\
Its effective routing. A public subnet has a route to an Internet
Gateway. In this design, private subnets use a default route through a
NAT Gateway and have no direct default route to the IGW.

**3. Does `map_public_ip_on_launch = true` alone make a subnet
public?**\
No. A route to an Internet Gateway is also required, along with suitable
addressing and security rules.

**4. What does an Internet Gateway do?**\
It provides internet connectivity for VPC resources with appropriate
public routing and addressing.

**5. What does a NAT Gateway do?**\
It allows private subnet resources to initiate outbound IPv4 connections
without accepting unsolicited inbound internet connections.

**6. Why does a public NAT Gateway use an Elastic IP?**\
The EIP is its public source address for outbound internet traffic.

**7. Why are route-table associations necessary?**\
They attach a route table to a subnet. Creating a route table alone does
not make a subnet use it.

**8. Why one NAT in dev and two in production?**\
One NAT reduces cost but creates a shared outbound dependency. Two NATs
provide AZ-local egress and better fault isolation at higher cost.

**9. Do two NAT Gateways automatically fail over?**\
No. The current design routes each private subnet to its corresponding
NAT. Cross-AZ failover is not configured.

**10. What are Terraform outputs used for?**\
They expose values such as VPC and subnet IDs so root configurations and
other modules can consume them.

**11. What is `count.index`?**\
The zero-based index for the current instance of a resource created with
`count`.

**12. What is the difference between `terraform init` and
`terraform validate`?**\
`init` initializes the working directory and downloads providers.
`validate` checks syntax and internal configuration consistency. Neither
provisions infrastructure.

**13. What is an implicit dependency?**\
Terraform infers it from a resource reference, such as using
`aws_vpc.main.id`.

**14. What is an explicit dependency?**\
A dependency declared using `depends_on` when required ordering is not
fully expressed by resource argument references.

------------------------------------------------------------------------

## 11. Completion checklist

-   [x] `variables.tf` inputs declared.
-   [x] Input validation blocks added.
-   [x] VPC and Internet Gateway defined.
-   [x] Public and private subnets defined.
-   [x] Public and private route tables defined.
-   [x] Public Internet Gateway route defined.
-   [x] Elastic IPs and NAT Gateways defined.
-   [x] Private routes through NAT Gateways defined.
-   [x] Public and private subnet associations defined.
-   [x] `outputs.tf` exports network IDs and CIDR.
-   [x] `terraform fmt` completed.
-   [x] `terraform init` completed with AWS provider v6.74.0.
-   [x] `terraform validate` returned
    `Success! The configuration is valid.`
-   [ ] Terraform plan reviewed.
-   [ ] AWS infrastructure provisioned and verified.
-   [ ] EKS/RDS integration tested.

**Completion status:** The VPC module configuration has been formatted,
initialized, and locally validated. AWS deployment and integration
remain future steps.

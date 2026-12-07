variable "project_name" {
  description = "name of the project"
  type        = string
}

variable "environment" {
  description = "Deployment environment"
  type        = string

}

variable "vpc_cidr" {
  description = "CIDR block for the vpc"
  type        = string
}

variable "availability_zones" {
  description = "Availability zones for the vpc"
  type        = list(string)

  validation {
    condition     = length(var.availability_zones) >= 2
    error_message = "At least two Availability Zones are required."
  }
}

variable "public_subnet_cidrs" {
  description = "CIDR block for the public subnets"
  type        = list(string)

  validation {
    condition     = length(var.public_subnet_cidrs) == length(var.availability_zones)
    error_message = "The number of public subnets must match the number of Availability Zones."
  }
}

variable "private_subnet_cidrs" {
  description = "CIDR block for the private subnets"
  type        = list(string)

  validation {
    condition     = length(var.private_subnet_cidrs) == length(var.availability_zones)
    error_message = "The number of private subnets must match the number of Availability Zones."
  }
}

variable "nat_gateway_count" {
  description = "number of NAT gateways to create"
  type        = number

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

}
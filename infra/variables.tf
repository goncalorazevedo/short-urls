variable "account_id" {
  type        = string
  description = "Cloudflare account ID"
}

variable "zone_id" {
  type        = string
  description = "Cloudflare zone ID of the domain"
}

variable "hostname" {
  type        = string
  description = "Public hostname without scheme, e.g. s.example.com"
}

output "tunnel_token" {
  description = "Value for CLOUDFLARE_TUNNEL_TOKEN in .env"
  value       = data.cloudflare_zero_trust_tunnel_cloudflared_token.this.token
  sensitive   = true
}

# Cloudflare tunnel

Terraform creates the Cloudflare Tunnel and its DNS record for `just live`. Through `just tf`, it reads everything from `.env`, so there's no `terraform.tfvars` to fill in.

1. Create a Cloudflare API token with `Cloudflare Tunnel: Edit` (account) and `DNS: Edit` (zone), and set it as `CLOUDFLARE_API_TOKEN` in `.env`.
2. Look up the account and zone IDs for your domain (the zone name, e.g. `yourdomain.com`, not `s.yourdomain.com`):

```sh
source .env
curl -s -H "Authorization: Bearer $CLOUDFLARE_API_TOKEN" \
    "https://api.cloudflare.com/client/v4/zones?name=example.com" \
    | jq '.result[] | {zone_id: .id, account_id: .account.id}'
```

   Set them as `TF_VAR_zone_id` and `TF_VAR_account_id` in `.env`. `TF_VAR_hostname` defaults to `PUBLIC_DOMAIN`.
3. `just tf init`, then `just tf apply`.
4. Set `CLOUDFLARE_TUNNEL_TOKEN` in `.env` to the output of `just tf output -raw tunnel_token`.

The state file holds the tunnel token: keep it private and backed up. To adopt an existing tunnel or record, import it first:

```sh
just tf import cloudflare_zero_trust_tunnel_cloudflared.this <account_id>/<tunnel_id>
just tf import cloudflare_dns_record.this <zone_id>/<record_id>
```

If running `terraform` directly copy `terraform.tfvars.example` to `terraform.tfvars` and fill it in.

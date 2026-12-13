# Deployment comparison: our local deployment vs two cloud options

**Author:** Youssef (Member 4). Prices are **estimates** (US dollars, December 2026, pay as you
go, no discounts) from public price lists; check the provider's calculator before using them.

| | 1. Local: Docker Compose on the team laptop (what we use) | 2. Cloud VM: Azure Standard_B2s (2 vCPU, 4 GB) running the same compose file | 3. Managed containers: Azure Container Apps + managed PostgreSQL |
| --- | --- | --- | --- |
| **How it runs** | `docker compose up`; GitHub self-hosted runner deploys on push to `main` | Same compose file on a Linux VM; the runner (or SSH) deploys | App image in a container registry; Azure runs and scales the containers; database and broker as services |
| **Cost** | Free (own laptop and electricity) | About $30 per month for the VM (Linux, East US, $0.0416 per hour x 730 h), plus disk and public IP | Consumption plan: the first 180,000 vCPU-seconds, 360,000 GiB-seconds and 2 million requests each month are free; beyond that, pay per second used. Managed PostgreSQL and a broker are billed separately and usually cost more than the app itself |
| **Scaling** | None: one laptop; to grow, buy a bigger laptop | Manual: resize the VM (vertical) or add VMs and a load balancer (much more work) | Automatic: replicas scale with HTTP traffic or events, also down to zero when idle |
| **Availability** | Only when the laptop is on, awake and online; no redundancy | Runs 24/7; still one VM (a VM restart means downtime); we patch the OS and Docker ourselves | Provider runs several replicas and restarts failed ones; managed database has backups and failover options |
| **Operational work** | Very low to start; we already know it | Medium: OS updates, firewall, TLS certificate, backups, monitoring are ours | Low for servers, but new things to learn: registry, secrets, managed DB networking, provider-specific config |
| **Risk** | High for production: data lost if the laptop disk fails; not reachable from the internet; laptop sleep stops the CD runner | Medium: a single VM is a single point of failure; security is our job | Lower for uptime; risks are cost surprises if scaling is not limited, and lock-in to one provider |
| **Good for** | Development, testing and the course demo | A small pilot with real users at a fixed low cost | A real product with changing traffic |

**Our choice for the course:** option 1. The brief asks for a local deployment with a health
check and rollback, it costs nothing and it is enough for the demo. If PayLink went live, the
next step would be **option 2** (same compose file, smallest change), then **option 3** when
traffic and availability needs grow. Moving to option 3 would need: the image pushed to a
registry, secrets out of `docker-compose.yml`, and the mock billers moved out of the app.

Sources: Azure Standard_B2s Linux pay-as-you-go price (azurespeed.com, from the Azure Retail
Prices API); Azure Container Apps pricing page and billing documentation (azure.microsoft.com,
learn.microsoft.com).

---
name: docker-compose-local
description: Design a reproducible local Docker Compose setup for Airflow, PostgreSQL, and related developer workflows.
license: MIT
compatibility: opencode
metadata:
  audience: infrastructure-engineers
  domain: local-runtime
---
## What I do

- Define service topology and startup order.
- Recommend env vars and volume mounts.
- Keep optional services behind Compose profiles when useful.
- Document first-run and day-to-day commands.

## Guardrails

- Do not commit secrets.
- Prefer explicit health checks for stateful services.
- Keep developer startup steps short and predictable.

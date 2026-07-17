---
name: hh-api-analysis
description: Analyze HH API entities, response fields, pagination behavior, and ingestion considerations for vacancy-related pipelines.
license: MIT
compatibility: opencode
metadata:
  audience: data-team
  domain: hh-api
---
## What I do

- Identify relevant HH API endpoints and fields.
- Call out pagination, filtering, and rate-limit considerations.
- Highlight source identifiers and timestamp fields.
- Recommend how to preserve source fidelity in raw ingestion.

## Focus areas

- vacancy identifiers
- area and employer attributes
- publication timestamps
- salary fields and nullability
- incremental extraction opportunities

## Guardrails

- Do not assume fields are always present.
- Separate source facts from inferred business meaning.

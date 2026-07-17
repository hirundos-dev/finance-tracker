---
name: python-etl
description: Implement small Python ETL components that keep extraction, normalization, and persistence responsibilities separate.
license: MIT
compatibility: opencode
metadata:
  audience: data-engineers
  domain: python
---
## What I do

- Separate API client code from transformation logic.
- Normalize records into predictable structures.
- Keep ETL helpers easy to call from Airflow tasks.
- Favor standard-library solutions unless extra dependencies are justified.

## Structure guidance

- `clients/` for source integrations
- `pipelines/` for transformation and orchestration helpers
- `config/` for environment-driven settings

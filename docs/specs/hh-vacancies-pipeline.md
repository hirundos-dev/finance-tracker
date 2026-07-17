# HH Vacancies Pipeline Spec

## Goal

Build a practical ingestion slice for understanding current demand on the Moscow vacancy market via HH API.

## Source Scope

- System: `hh.ru API`
- Entities:
  - `professional_roles`
  - `vacancies`
- Area: Moscow by default via `HH_AREA_ID=1`

## Pipeline Flow

1. Ensure local PostgreSQL raw objects exist.
2. Load the current list of professional roles from HH API.
3. Read the role list from PostgreSQL for dynamic task mapping in Airflow.
4. Fetch paginated vacancies for each professional role.
5. Upsert current vacancy state into `raw_hh_vacancies`.
6. Expose analytical aggregates through dbt and application APIs.

## Deduplication Rule

This slice intentionally keeps a current-state raw table for product use.

- `raw_hh_professional_roles`: upsert by `role_id`
- `raw_hh_vacancies`: upsert by `(vacancy_id, professional_role_id)`

This is an explicit exception to append-only raw ingestion because the first product goal is current market visibility rather than historical reconstruction.

## Important Raw Fields

### `raw_hh_professional_roles`

- `role_id`
- `role_name`
- `category_id`
- `category_name`
- `payload`
- `ingested_at`

### `raw_hh_vacancies`

- vacancy identity and URLs
- professional role id and name
- employer identity, name, and logo
- salary range and currency
- publication timestamp
- vacancy snippets
- work format metadata when present
- original source payload
- insert and update timestamps

## UI-Oriented Outputs

The first product interfaces should support:

1. Company table with logo, company name, vacancy count, and salary signal.
2. Direction search over HH professional roles.
3. Vacancy explorer for understanding what kinds of jobs exist.
4. Realtime-like overview using the latest synchronized database state.

## Acceptance Criteria

- Airflow DAG syncs roles and vacancies into PostgreSQL.
- PostgreSQL contains enough fields for company, direction, and vacancy explorer interfaces.
- dbt contains staging models plus marts for companies and directions.
- Backend API can serve overview, companies, directions, vacancies, and realtime updates.
- Frontend renders the first dashboard and empty states when no data has been loaded yet.

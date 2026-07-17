# HH Market Interfaces

## Product Intent

Help a user quickly understand what the current HH vacancy market demands, who hires most actively, and which professional directions are growing.

## Interface Surfaces

### 1. Market Overview

- total vacancies in the current synchronized dataset
- distinct companies
- distinct professional directions
- salary coverage and midpoint signal
- freshness marker based on the latest database update

### 2. Companies View

- table-based layout instead of tile-only layout
- square logo preview when available
- company name
- number of vacancies
- salary signal
- sample vacancy titles

### 3. Directions Search

- search over professional role names
- show category, vacancy count, employer count, and latest publication timestamp
- allow selecting a direction to filter vacancy explorer

### 4. Vacancy Explorer

- search by vacancy title, company, or direction
- filter by selected direction
- show publication time, company, direction, salary, and short requirement snippet

### 5. Analyst Chat

- simple chat panel in the interface
- initial version can be rule-based and metric-aware
- should answer questions like:
  - who is hiring most actively
  - which directions are most demanded
  - how complete salary data is
  - what the latest market snapshot suggests

## Realtime Semantics

- this product is near-realtime, not true streaming from HH
- backend should publish the latest overview state via SSE
- frontend should show stale-state and freshness information clearly

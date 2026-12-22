#!/usr/bin/env bash
# Applies all migrations to an empty local Postgres and checks the server rules (rules.sql).
# Needs a running Postgres and a user that may create databases (standard PG* variables).
set -euo pipefail
cd "$(dirname "$0")/.."
DB=yummi_rules_$$
psql -qd postgres -c "create database $DB"
trap 'psql -qd postgres -c "drop database if exists $DB" -c "drop role if exists anon, authenticated, service_role"' EXIT
run() { psql -d "$DB" -v ON_ERROR_STOP=1 -q "$@"; }
run -f tests/stub.sql
for f in migrations/*.sql; do
  # pg_net isn't in a plain Postgres; the stub has the one function we call.
  sed 's/^create extension if not exists pg_net.*//' "$f" | run
done
run -f tests/rules.sql
echo "All server rules hold."

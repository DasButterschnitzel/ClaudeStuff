#!/usr/bin/env bash
# Rebuilds the Hodi schema in a fresh local PostgreSQL database and runs the
# adversarial authorization suite twice (clean build, then after re-applying
# every schema file to prove idempotency).
#
# Usage:  PGUSER=postgres [PGHOST=localhost] supabase/test/run_tests.sh [dbname]
# Needs:  psql/createdb/dropdb for PostgreSQL 15+ with the pg_trgm extension.
set -euo pipefail
DB="${1:-hodi_ci}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

apply() { psql -X -q -v ON_ERROR_STOP=1 -d "$DB" -f "$1" >/dev/null; }
run_suite() {
  local out
  out="$(psql -X -q -d "$DB" -f "$ROOT/test/rls_security_tests.sql" 2>&1 || true)"
  echo "$out" | grep -E "TEST RESULT|^ - |FAIL" || true
  if ! echo "$out" | grep -q "TEST RESULT: [0-9]* passed"; then
    echo "::error::authorization suite did not complete"; echo "$out" | tail -20; exit 1
  fi
}

dropdb --if-exists "$DB"
createdb -T template0 "$DB"
apply "$ROOT/test/000_supabase_stub.sql"
for f in "$ROOT"/schema/0*.sql; do echo "apply $(basename "$f")"; apply "$f"; done
echo "== clean build"; run_suite
for f in "$ROOT"/schema/0*.sql; do apply "$f"; done
echo "== after re-applying all schema files"; run_suite

#!/bin/sh
# Recrea las tablas y carga los datos de prueba en la base del contenedor de docker-compose.yml.
set -e
cd "$(dirname "$0")/.."
docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U postgres -d gestion_evaluaciones \
  -f /docker-entrypoint-initdb.d/esquema.sql -f /docker-entrypoint-initdb.d/seed.sql
echo "Base de datos recreada con los datos de prueba."

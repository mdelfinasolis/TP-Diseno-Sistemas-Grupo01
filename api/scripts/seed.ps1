# Recrea las tablas y carga los datos de prueba en la base del contenedor de docker-compose.yml.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U postgres -d gestion_evaluaciones `
  -f /docker-entrypoint-initdb.d/esquema.sql -f /docker-entrypoint-initdb.d/seed.sql
if ($LASTEXITCODE -ne 0) { throw "No se pudo cargar la base de datos" }
Write-Host "Base de datos recreada con los datos de prueba."

#!/usr/bin/env bash
# Crea un usuario de Oracle por microservicio. La imagen lo ejecuta una sola vez,
# al crear la base. La contraseña llega en la variable DB_PASS (ver .env.example).
set -euo pipefail
: "${DB_PASS:?Falta DB_PASS: copia .env.example a .env y complétalo}"

{
  echo 'WHENEVER SQLERROR EXIT FAILURE'
  echo 'SET DEFINE OFF'
  echo 'ALTER SESSION SET "_ORACLE_SCRIPT"=true;'
  # ms_alerts va al final: el healthcheck de docker-compose.yml espera a que exista.
  for usuario in ms_auth ms_border ms_users ms_identity ms_visa ms_logistics ms_health ms_audit ms_alerts; do
    echo "CREATE USER ${usuario} IDENTIFIED BY \"${DB_PASS}\";"
    echo "GRANT DBA TO ${usuario};"
  done
  echo 'EXIT'
} | sqlplus -S / as sysdba

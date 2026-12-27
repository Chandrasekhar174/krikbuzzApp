#!/bin/bash
# Run once: bash setup.sh
set -e
sudo apt update
sudo apt install -y postgresql redis-server
sudo systemctl start postgresql redis-server
sudo -u postgres psql -tc "SELECT 1 FROM pg_roles WHERE rolname='krik'" | grep -q 1 \
  || sudo -u postgres psql -c "CREATE USER krik WITH PASSWORD 'krik'"
sudo -u postgres psql -tc "SELECT 1 FROM pg_database WHERE datname='krikbuzz'" | grep -q 1 \
  || sudo -u postgres psql -c "CREATE DATABASE krikbuzz OWNER krik"
redis-cli ping
echo "Postgres port:"; sudo -u postgres psql -tAc "SHOW port"

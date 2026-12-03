#!/usr/bin/env bash
# Sobe o Reserva Aí escolhendo as portas automaticamente:
#   front 3000 (ou 3001), API 8081 (ou 8082) e banco a partir de 5433.
# Uso (Linux, macOS ou Git Bash, na pasta do compose.yaml):  ./iniciar.sh
set -e

porta_livre() {
  local p=$1
  while (echo > /dev/tcp/127.0.0.1/$p) 2>/dev/null; do p=$((p + 1)); done
  echo "$p"
}

porta_da_lista() {
  local nome=$1; shift
  for p in "$@"; do
    if ! (echo > /dev/tcp/127.0.0.1/$p) 2>/dev/null; then echo "$p"; return; fi
  done
  echo "As portas $* do $nome estão em uso. Libere uma delas e rode de novo." >&2
  exit 1
}

# Para o projeto antes, para liberar as portas que ele mesmo estiver usando
docker compose down > /dev/null 2>&1 || true

FRONT_PORT=$(porta_da_lista "front-end" 3000 3001)
API_PORT=$(porta_da_lista "back-end" 8081 8082)
export FRONT_PORT API_PORT
export DB_PORT=$(porta_livre 5433)

docker compose up -d

echo
echo "Reserva Aí subindo (a API leva uns 30 segundos):"
echo "  Aplicação: http://localhost:$FRONT_PORT"
echo "  Swagger:   http://localhost:$API_PORT/swagger-ui.html"
echo "  Banco:     localhost:$DB_PORT"

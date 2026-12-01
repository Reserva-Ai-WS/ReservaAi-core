#!/usr/bin/env bash
# Sobe o Reserva Aí escolhendo portas livres automaticamente.
# Uso (Linux, macOS ou Git Bash, na pasta do compose.yaml):  ./iniciar.sh
set -e

porta_livre() {
  local p=$1
  while (echo > /dev/tcp/127.0.0.1/$p) 2>/dev/null; do p=$((p + 1)); done
  echo "$p"
}

# Para o projeto antes, para liberar as portas que ele mesmo estiver usando
docker compose down > /dev/null 2>&1 || true

export FRONT_PORT=$(porta_livre 3000)
export API_PORT=$(porta_livre 8081)
[ "$API_PORT" = "$FRONT_PORT" ] && export API_PORT=$(porta_livre $((FRONT_PORT + 1)))
export DB_PORT=$(porta_livre 5433)

docker compose up -d

echo
echo "Reserva Aí subindo (a API leva uns 30 segundos):"
echo "  Aplicação: http://localhost:$FRONT_PORT"
echo "  Swagger:   http://localhost:$API_PORT/swagger-ui.html"
echo "  Banco:     localhost:$DB_PORT"

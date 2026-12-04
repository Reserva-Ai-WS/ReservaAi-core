#!/usr/bin/env bash
# Reserva Ai - sobe o sistema completo (banco, API e front-end) com o Docker.
#
# Em qualquer pasta (Linux, macOS ou Git Bash):
#   curl -fsSL https://raw.githubusercontent.com/Reserva-Ai-WS/ReservaAi-core/main/iniciar.sh | bash
#
# O que ele faz:
#   1. Abre o Docker, se estiver parado, e espera ficar pronto.
#   2. Usa o compose.yaml da pasta atual; se nao houver, cria a pasta "reservaai" e baixa o compose.yaml.
#   3. Escolhe as portas: front 3000 (ou 3001), API 8081 (ou 8082), banco a partir de 5433.
#   4. Baixa as imagens mais novas, sobe tudo, espera ficar pronto e abre o navegador.
set -euo pipefail

COMPOSE_URL="https://raw.githubusercontent.com/Reserva-Ai-WS/ReservaAi-core/main/compose.yaml"

falhar() { echo; echo "$1" >&2; exit 1; }

docker_ok() { docker info > /dev/null 2>&1; }

iniciar_docker() {
  command -v docker > /dev/null || falhar "Docker nao encontrado. Instale em https://www.docker.com/products/docker-desktop/"
  docker_ok && return

  echo "Iniciando o Docker..."
  if docker desktop start > /dev/null 2>&1; then :
  elif [ "$(uname)" = "Darwin" ]; then open -a Docker
  elif command -v systemctl > /dev/null; then
    systemctl --user start docker-desktop 2> /dev/null || sudo systemctl start docker
  elif command -v "Docker Desktop.exe" > /dev/null; then "Docker Desktop.exe" &
  elif [ -f "/c/Program Files/Docker/Docker/Docker Desktop.exe" ]; then "/c/Program Files/Docker/Docker/Docker Desktop.exe" &
  fi

  for _ in $(seq 60); do docker_ok && { echo "Docker pronto."; return; }; sleep 3; done
  falhar "O Docker nao terminou de iniciar. Abra o Docker Desktop, espere 'Engine running' e rode de novo."
}

em_uso() { (echo > "/dev/tcp/127.0.0.1/$1") 2> /dev/null; }

porta_da_lista() {
  local nome=$1; shift
  for p in "$@"; do em_uso "$p" || { echo "$p"; return; }; done
  echo "As portas $* do $nome estao em uso. Libere uma delas e rode de novo." >&2
  return 1
}

porta_livre() { local p=$1; while em_uso "$p"; do p=$((p + 1)); done; echo "$p"; }

abrir() {
  if command -v xdg-open > /dev/null; then xdg-open "$1" > /dev/null 2>&1 || true
  elif command -v open > /dev/null; then open "$1"
  elif command -v cmd.exe > /dev/null; then cmd.exe /c start "" "$1"
  fi
}

iniciar_docker

if [ ! -f compose.yaml ]; then
  mkdir -p reservaai && cd reservaai
  echo "Baixando o compose.yaml em $(pwd)..."
  curl -fsSL "$COMPOSE_URL" -o compose.yaml
fi

# Para uma execucao anterior, para liberar as portas que o proprio Reserva Ai estiver usando
docker compose down > /dev/null 2>&1 || true

FRONT_PORT=$(porta_da_lista "front-end" 3000 3001) || exit 1
API_PORT=$(porta_da_lista "back-end" 8081 8082) || exit 1
DB_PORT=$(porta_livre 5433)
export FRONT_PORT API_PORT DB_PORT

echo "Baixando as imagens mais novas..."
docker compose pull || echo "Nao foi possivel atualizar as imagens; usando as que ja existem."

echo "Subindo o Reserva Ai (a primeira vez pode levar alguns minutos)..."
docker compose up -d --wait --wait-timeout 300 || falhar "Algo deu errado ao subir. Veja os logs com: docker compose logs backend"

APP="http://localhost:$FRONT_PORT"
echo
echo "Reserva Ai no ar!"
echo "  Aplicacao: $APP"
echo "  Swagger:   http://localhost:$API_PORT/swagger-ui.html"
echo "  Banco:     localhost:$DB_PORT (usuario e senha: reservaai)"
echo "  Pasta:     $(pwd)"
echo
echo "Para parar: rode 'docker compose down' nessa pasta."
abrir "$APP"

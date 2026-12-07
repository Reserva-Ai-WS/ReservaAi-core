#!/usr/bin/env bash
# Reserva Ai - sobe o sistema completo (banco, API e front-end) com o Docker.
#
# Em qualquer pasta (Linux, macOS ou Git Bash):
#   curl -fsSL https://raw.githubusercontent.com/Reserva-Ai-WS/ReservaAi-core/main/iniciar.sh | bash
#
# O que ele faz:
#   1. Abre o Docker, se estiver parado, e espera ficar pronto.
#   2. Acha a pasta "reservaai" (ou cria, na pasta atual ou na pasta do usuario) e baixa o compose.yaml
#      mais novo. Se a pasta ja existir, so atualiza o compose.yaml. Dentro do repositorio ReservaAi-core,
#      usa o compose.yaml do proprio repositorio.
#   3. Escolhe as portas: front 3000 (ou 3001), API 8081 (ou 8082), banco a partir de 5433.
#   4. Baixa as imagens mais novas, recria os containers (se ja existirem, sao atualizados; os dados
#      do banco sao mantidos), espera ficar pronto e abre o navegador.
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

pasta_gravavel() { mkdir -p "$1" 2> /dev/null && touch "$1/.teste-gravacao" 2> /dev/null && rm -f "$1/.teste-gravacao"; }

compose_reservaai() { [ -f "$1/compose.yaml" ] && grep -qE '^name:[[:space:]]*reservaai' "$1/compose.yaml"; }

atualizar_compose() {
  if ! curl -fsSL "$COMPOSE_URL" -o compose.yaml.novo; then
    rm -f compose.yaml.novo
    [ -f compose.yaml ] && { echo "Nao foi possivel baixar o compose.yaml mais novo; usando o que ja existe."; return; }
    falhar "Nao foi possivel baixar o compose.yaml. Confira a internet e rode de novo."
  fi
  if [ ! -f compose.yaml ]; then mv compose.yaml.novo compose.yaml; echo "compose.yaml baixado."
  elif cmp -s compose.yaml.novo compose.yaml; then rm -f compose.yaml.novo; echo "compose.yaml ja esta na versao mais nova."
  else mv -f compose.yaml.novo compose.yaml; echo "compose.yaml atualizado."
  fi
}

# 1. Pasta e compose.yaml
if compose_reservaai "$PWD" && [ -d .git ]; then
  echo "Usando o compose.yaml do repositorio em $PWD."
else
  EXISTENTE=""
  for pasta in "$PWD" "$PWD/reservaai" "$HOME/reservaai"; do
    if compose_reservaai "$pasta"; then EXISTENTE=$pasta; break; fi
  done
  if [ -n "$EXISTENTE" ]; then
    cd "$EXISTENTE"; echo "Instalacao encontrada em $EXISTENTE. Atualizando..."
  elif pasta_gravavel "$PWD/reservaai"; then cd "$PWD/reservaai"; echo "Instalando em $PWD..."
  elif pasta_gravavel "$HOME/reservaai"; then cd "$HOME/reservaai"; echo "Instalando em $PWD..."
  else falhar "Nao foi possivel criar a pasta 'reservaai'. Rode o comando a partir da sua pasta de usuario (cd ~)."
  fi
  atualizar_compose
fi

# 2. Imagens novas (baixadas antes de parar, para o sistema ficar fora do ar o minimo possivel)
ATUALIZANDO=""
if [ -n "$(docker ps -a -q --filter label=com.docker.compose.project=reservaai 2> /dev/null)" ]; then
  ATUALIZANDO=1
  echo "Containers do Reserva Ai encontrados: serao atualizados (os dados do banco sao mantidos)."
fi
echo "Baixando as imagens mais novas..."
docker compose pull || echo "Nao foi possivel atualizar as imagens; usando as que ja existem."

# 3. Remove os containers antigos (libera as portas), escolhe as portas e sobe de novo
docker compose down --remove-orphans > /dev/null 2>&1 || true

FRONT_PORT=$(porta_da_lista "front-end" 3000 3001) || exit 1
API_PORT=$(porta_da_lista "back-end" 8081 8082) || exit 1
DB_PORT=$(porta_livre 5433)
export FRONT_PORT API_PORT DB_PORT

echo "Subindo o Reserva Ai (a primeira vez pode levar alguns minutos)..."
docker compose up -d --wait --wait-timeout 300 --remove-orphans || falhar "Algo deu errado ao subir. Veja os logs com: docker compose logs backend"

APP="http://localhost:$FRONT_PORT"
echo
if [ -n "$ATUALIZANDO" ]; then echo "Reserva Ai atualizado e no ar!"; else echo "Reserva Ai no ar!"; fi
echo "  Aplicacao: $APP"
echo "  Swagger:   http://localhost:$API_PORT/swagger-ui.html"
echo "  Banco:     localhost:$DB_PORT (usuario e senha: reservaai)"
echo "  Pasta:     $(pwd)"
echo
echo "Para parar: rode 'docker compose down' nessa pasta."
abrir "$APP"

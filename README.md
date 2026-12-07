# Reserva Aí — Back-end (ReservaAi-core)

O **Reserva Aí** é o sistema de reserva das **salas** do CentroWEG e de **dispositivos** (tablets, notebooks e fones de ouvido) para as equipes WEG e SENAI. Os usuários solicitam reservas, os responsáveis aprovam ou recusam, e as reservas aprovadas aparecem num calendário compartilhado. Cada decisão é avisada por e-mail.

O sistema é dividido em dois repositórios:

| Repositório | O que contém |
|---|---|
| [ReservaAi-core](https://github.com/Reserva-Ai-WS/ReservaAi-core) | API REST (Java + Spring Boot) e o `compose.yaml` que sobe o sistema inteiro |
| [ReservaAi-frontend](https://github.com/Reserva-Ai-WS/ReservaAi-frontend) | Interface web (Next.js) |

**Este repositório é o back-end:** a API REST que guarda os dados, aplica as regras de negócio e envia os e-mails.

## Sumário

1. [Rodar o sistema completo (Docker)](#1-rodar-o-sistema-completo-docker)
2. [Usuários de teste](#2-usuários-de-teste)
3. [Perfis e fluxo de aprovação](#3-perfis-e-fluxo-de-aprovação)
4. [Desenvolvimento](#4-desenvolvimento)
5. [Variáveis de ambiente](#5-variáveis-de-ambiente)
6. [Tecnologias e estrutura](#6-tecnologias-e-estrutura)
7. [API](#7-api)
8. [Produção](#8-produção)
9. [Problemas comuns](#9-problemas-comuns)

## 1. Rodar o sistema completo (Docker)

É o jeito recomendado para usar ou testar o sistema. Sobe o banco PostgreSQL, a API e o front-end de uma vez. **Não precisa de Java, Node nem AWS**, só do [Docker Desktop](https://www.docker.com/products/docker-desktop/) instalado.

Abra o terminal na pasta onde quer instalar e rode **um** comando:

```bash
# Windows (CMD ou PowerShell)
powershell -NoProfile -ExecutionPolicy Bypass -Command "irm https://raw.githubusercontent.com/Reserva-Ai-WS/ReservaAi-core/main/iniciar.ps1 | iex"

# Linux, macOS ou Git Bash
curl -fsSL https://raw.githubusercontent.com/Reserva-Ai-WS/ReservaAi-core/main/iniciar.sh | bash
```

O script faz tudo sozinho:

1. Abre o Docker Desktop, se estiver fechado, e espera ele ficar pronto.
2. Procura uma instalação anterior (pasta `reservaai` na pasta atual ou na sua pasta de usuário). Se encontrar, **atualiza o `compose.yaml` dela**; se não, cria a pasta `reservaai` na pasta atual e baixa o `compose.yaml`. Se não tiver permissão para gravar ali (por exemplo, em `C:\Windows\System32`), cria em `C:\Users\<seu usuário>\reservaai`. Dentro do repositório ReservaAi-core, usa o `compose.yaml` do próprio repositório.
3. Escolhe as portas: front na **3000** (ou **3001**, se estiver em uso), API na **8081** (ou **8082**) e banco a partir da **5433**.
4. Baixa as imagens mais novas, **recria os containers** (se já existirem, são atualizados, e os dados do banco são mantidos), espera a API ficar pronta e abre o navegador.

No final, ele mostra os endereços:

| Serviço | Endereço no seu computador |
|---|---|
| Aplicação (front-end) | http://localhost:3000 (ou 3001) |
| API | http://localhost:8081/api/v1 (ou 8082) |
| Swagger UI (documentação da API) | http://localhost:8081/swagger-ui.html (mesma porta da API) |
| Banco PostgreSQL | `localhost:5433` (banco, usuário e senha: `reservaai`) |

Para **atualizar** o sistema para a versão mais nova, ou subir de novo depois, basta rodar o mesmo comando.

Na primeira vez que o Docker Desktop é aberto, ele pode pedir para aceitar os termos de uso. Aceite e rode o comando de novo.

Comandos úteis (rode na pasta `reservaai`):

```bash
docker compose logs -f backend   # ver os logs da API
docker compose down              # parar (os dados continuam salvos)
docker compose down -v           # parar e apagar todos os dados do banco
```

No Docker, os e-mails são enviados de verdade pela conta da equipe, e os links apontam para a porta em que o front subiu. Para só ver os e-mails no log da API (com o corpo, incluindo senhas provisórias e códigos), crie na pasta `reservaai` um arquivo `.env` com `MAIL_ENABLED=false` antes de subir.

### Porta ocupada

O script resolve isso sozinho: se a **3000** estiver em uso, o front sobe na **3001**; se a **8081** estiver em uso, a API sobe na **8082**. Se as duas opções estiverem ocupadas, ele avisa e não sobe.

Sem o script, o `docker compose up -d` usa sempre as portas **3000**, **8081** e **5433**, e falha com `ports are not available` se alguma estiver em uso. Nesse caso, escolha as portas manualmente com `FRONT_PORT`, `API_PORT` e `DB_PORT`:

```bash
$env:FRONT_PORT=3001; $env:API_PORT=8082; docker compose up -d   # PowerShell
FRONT_PORT=3001 API_PORT=8082 docker compose up -d               # Bash
```

Trocar essas portas não exige mudança no código: entre os containers, o front sempre acessa `backend:8081` e a API sempre acessa `db:5432`.

As imagens são publicadas automaticamente no Docker Hub (`viniciuszick08/reservaai-core` e `viniciuszick08/reservaai-frontend`) a cada push na branch `develop`.

## 2. Usuários de teste

O perfil `local` (sempre ligado no `compose.yaml`) cria estes usuários automaticamente, todos com a senha **`Senha@123`** e sem troca de senha obrigatória. O login aceita o e-mail ou a matrícula.

| Perfil | E-mail | Matrícula |
|---|---|---|
| `ADMIN` | admin@reservaai.local | 10001 |
| `WEG` | weg@reservaai.local | 10002 |
| `MANAGEMENT` | gestor@reservaai.local | 10003 |
| `SENAI` | senai@reservaai.local | 10004 |

Para ver o fluxo completo: entre como **WEG** e cadastre uma sala; entre como **SENAI** e solicite uma reserva dessa sala; aprove como **MANAGEMENT** e depois como **WEG**. A reserva passa a aparecer no calendário.

## 3. Perfis e fluxo de aprovação

| Perfil | O que pode fazer | Telas |
|---|---|---|
| `ADMIN` | Cadastra e remove usuários | Usuários |
| `WEG` | Cadastra e altera salas, gerencia dispositivos e dá a aprovação final de todas as reservas de sala | Calendário, Minhas reservas, Aprovações, Salas e Dispositivos |
| `MANAGEMENT` | Gerencia dispositivos e faz a primeira aprovação das reservas de sala feitas por usuários SENAI | Calendário, Minhas reservas, Aprovações e Dispositivos |
| `SENAI` | Solicita reservas de sala e de dispositivos | Calendário, Solicitar reserva e Minhas reservas |

Toda reserva de sala termina com a aprovação do WEG. O ponto de partida depende de quem cria:

```
SENAI       → MANAGEMENT aprova → WEG aprova → aprovada
MANAGEMENT  →                     WEG aprova → aprovada
WEG         →                                  aprovada na hora
```

Na recusa, o motivo é obrigatório. Aprovação, recusa e cancelamento são avisados por e-mail.

Regras das reservas:

- Somente de segunda a sexta, entre 07:30 e 21:45, com início e término no mesmo dia.
- Não é possível reservar data ou horário que já passou (não existe antecedência mínima).
- Salas e dispositivos com reservas ativas não podem ser removidos.
- Matrícula de usuário e número de série de dispositivo têm exatamente 5 números.
- Novos usuários recebem uma senha provisória por e-mail e precisam trocá-la no primeiro acesso.

## 4. Desenvolvimento

Para alterar o código do back-end, rode a API pelo Maven usando o banco do Docker.

**Pré-requisitos:** JDK 21 (confira com `java -version`), Git e Docker Desktop. O Maven não precisa ser instalado, porque o projeto já traz o wrapper (`mvnw`).

1. Clone o repositório e entre na pasta:

   ```bash
   git clone https://github.com/Reserva-Ai-WS/ReservaAi-core.git
   cd ReservaAi-core
   ```

2. Crie o arquivo `.env` a partir do exemplo. Os valores do exemplo já apontam para o banco do Docker:

   ```bash
   copy .env.example .env        # Windows (CMD)
   cp .env.example .env          # Linux, macOS ou Git Bash
   ```

3. Suba só o banco:

   ```bash
   docker compose up -d db
   ```

4. Rode a API com os perfis `docker` (banco local) e `local` (usuários de teste):

   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=docker,local          # Linux, macOS ou Git Bash
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=docker,local"    # Windows (PowerShell)
   ```

5. Quando aparecer `Started CoreApplication`, a API estará em **http://localhost:8081/api/v1**.

Para usar a interface junto, rode o front pelo Node seguindo a seção "Desenvolvimento" do [ReservaAi-frontend](https://github.com/Reserva-Ai-WS/ReservaAi-frontend) (pule o passo que sobe a API pelo Docker, já que ela está rodando pelo Maven).

Comandos:

| Comando | O que faz |
|---|---|
| `./mvnw clean test` | Roda os testes (usam H2 em memória, não precisam do banco) |
| `./mvnw clean verify` | Testes + verificação de cobertura mínima de 70% (o mesmo que o CI roda) |
| `./mvnw process-classes` | Gera o Javadoc, servido em `/javadoc/` |
| `docker build -t reservaai-core .` | Gera a imagem Docker localmente |

O CI roda os testes a cada push ou pull request para `main` e `develop`.

## 5. Variáveis de ambiente

Lidas do arquivo `.env` na raiz (veja o `.env.example`). Esse arquivo não vai para o Git. No Docker, o `compose.yaml` já define todas.

| Variável | Quando usar | Descrição |
|---|---|---|
| `JWT_SECRET` | Sempre | Chave que assina os tokens de login (texto longo e aleatório) |
| `JWT_ISSUER` | Opcional | Emissor do token (padrão `reserva-ai-api`) |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_PASSWORD` | Perfil `docker` | Endereço e acesso do PostgreSQL local (padrão `localhost`, `5433`, `reservaai`, `reservaai`) |
| `DB_USERNAME` | Sempre | Usuário do banco (`reservaai` no local, usuário IAM em produção) |
| `AWS_ENDPOINT`, `DB_REGION` | Produção | Endereço e região do banco no AWS RDS |
| `MAIL_ENABLED` | Opcional | `true` envia e-mails de verdade; `false` só escreve no log. Padrão `false` pelo Maven e `true` no `compose.yaml` |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | Se `MAIL_ENABLED=true` | Servidor SMTP e remetente. No `compose.yaml` já vêm preenchidos com o Gmail da equipe |
| `APP_LOGIN_URL` | Opcional | Link da tela de login usado nos e-mails (padrão `http://localhost:3000/login`) |

## 6. Tecnologias e estrutura

- Java 21 e Spring Boot 4
- Spring Modulith (monolito modular, módulos conversam por eventos)
- Spring Security com JWT
- Spring Data JPA e Flyway
- PostgreSQL (AWS RDS em produção, Docker localmente) e H2 (só nos testes)
- Swagger UI (springdoc) e Javadoc
- JUnit, Mockito e JaCoCo

```
src/main/java/br/com/reservaai/core/
├── identity/       Usuários, login, JWT e senhas
├── room/           Salas
├── devices/        Dispositivos
├── reservations/   Reservas (solicitação, aprovação, cancelamento, calendário)
├── notification/   Envio de e-mails
└── shared/         Exceções e tratamento global de erros
```

## 7. API

Todas as rotas ficam sob `/api/v1`. A lista completa, com exemplos, está no **Swagger UI** (http://localhost:8081/swagger-ui.html).

O login (`POST /auth/login`) recebe o e-mail ou a matrícula em `username` e a senha em `password`:

```json
{ "username": "weg@reservaai.local", "password": "Senha@123" }
```

Se der certo (200), a resposta grava os cookies `token` e `role`. As demais rotas exigem o token no cabeçalho `Authorization: Bearer <token>`. Para testar pelo Swagger, faça o login, copie o `token`, clique em **Authorize** e cole.

Quando a senha ainda é a provisória, o login responde **428** e não gera token. A troca é feita em `POST /auth/first-access`, que já devolve o usuário autenticado:

```json
{ "username": "10005", "temporaryPassword": "senha-recebida-por-email", "newPassword": "MinhaNovaSenha1" }
```

| Método | Rota | Descrição |
|---|---|---|
| POST | `/auth/login` | Login (público) |
| POST | `/auth/first-access` | Troca a senha provisória e já autentica (público) |
| POST | `/auth/logout` | Encerra a sessão |
| GET | `/auth/validate` | Responde 204 enquanto o token for válido |
| POST | `/auth/reset-password` | Redefine a senha (própria conta ou ADMIN) |
| POST | `/users/register` | Cadastra usuário (senha provisória por e-mail) |
| DELETE | `/users/{email}` | Remove usuário |
| POST | `/reserves` | Solicita reserva de sala ou dispositivo |
| GET | `/reserves/monthly` | Reservas aprovadas do mês atual em diante |
| GET | `/reserves/my-reservations` | Reservas do usuário logado |
| PATCH | `/reserves/rooms/{id}`, `/reserves/devices/{id}` | Cancela reserva |
| PATCH | `/reserves/room/{id}/approval` | Aprova ou recusa reserva de sala |

Status das reservas de sala: `PENDING_SENAI` (aguardando MANAGEMENT), `PENDING_WEG` (aguardando WEG), `APPROVED` e `CANCELLED`.

## 8. Produção

Sem nenhum perfil ativo, a API sobe na porta 8081 e conecta ao PostgreSQL no **AWS RDS** com autenticação IAM. É preciso:

- Um banco PostgreSQL no RDS com autenticação IAM habilitada.
- Credenciais AWS na máquina (`aws configure` ou as variáveis `AWS_ACCESS_KEY_ID` e `AWS_SECRET_ACCESS_KEY`).
- No `.env`: `JWT_SECRET`, `AWS_ENDPOINT`, `DB_REGION`, `DB_USERNAME` e as variáveis de e-mail.

As tabelas são criadas e atualizadas automaticamente. Para iniciar:

```bash
./mvnw spring-boot:run
```

## 9. Problemas comuns

- **`error during connect` ou `docker_engine` ao rodar o Docker:** o Docker Desktop não está aberto. Suba pelo script, que abre o Docker sozinho, ou abra o Docker Desktop e espere aparecer "Engine running".
- **`port is already allocated` ou `ports are not available`:** a porta já está em uso. Suba pelo script ou veja [Porta ocupada](#porta-ocupada).
- **O login falha logo depois do `docker compose up`:** a API ainda está iniciando. Espere uns 30 segundos ou acompanhe com `docker compose logs -f backend`.
- **`Connection refused` ao rodar pelo Maven:** o banco não está de pé. Rode `docker compose up -d db` e confira se o `DB_PORT` do `.env` é o mesmo do Docker (padrão `5433`).
- **A API não sobe pelo Maven e reclama de `JWT_SECRET`:** falta o arquivo `.env`. Crie a partir do `.env.example`.

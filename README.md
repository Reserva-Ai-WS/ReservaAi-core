# Reserva Aí — Back-end (core)

API REST do **Reserva Aí**, sistema de reserva de **salas** e **dispositivos** (tablets, notebooks e fones de ouvido). Usuários solicitam reservas, e os responsáveis aprovam ou recusam. O calendário mostra todas as reservas aprovadas do mês em diante.

O front-end está em outro repositório: **ReservaAi-frontend**.

## Tecnologias

- Java 21 e Spring Boot 4.1
- Spring Modulith (módulos: `identity`, `room`, `devices`, `reservations`)
- Spring Security com JWT
- Spring Data JPA e Flyway
- PostgreSQL (produção, AWS RDS) e H2 (desenvolvimento local e testes)
- Documentação: Swagger UI (springdoc) e Javadoc
- Maven (wrapper incluído, não precisa instalar o Maven)

## Perfis de acesso

| Perfil | O que faz |
|---|---|
| `ADMIN` | Cadastra e remove usuários |
| `WEG` | Cadastra e altera salas, gerencia dispositivos e aprova todas as reservas de sala |
| `MANAGEMENT` | Gerencia dispositivos e aprova as reservas de sala feitas por usuários SENAI |
| `SENAI` | Solicita reservas de salas e dispositivos |

## Pré-requisitos

- **JDK 21** (confira com `java -version`)
- **Git**

## Rodando localmente (sem AWS)

Este modo usa um banco H2 em memória e cria usuários de teste automaticamente. Os dados são apagados a cada vez que a aplicação para.

1. Abra o CMD ou o Windows PowerShell, clone o repositório e entre na pasta:

   ```bash
   git clone https://github.com/Reserva-Ai-WS/ReservaAi-core.git
   ```

2. Entre na pasta criada:

   ```bash
   cd ReservaAi-core
   ```

3. Crie o arquivo `.env` na raiz a partir do exemplo:

   ```bash
   copy .env.example .env        # Windows (PowerShell): Copy-Item .env.example .env -Force
   ```

   Para rodar localmente, basta definir `JWT_SECRET` (qualquer texto longo). As variáveis da AWS podem ficar como estão.

4. Suba a aplicação com os perfis `test` (banco H2) e `local` (usuários de teste):

   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=test,local
   ```

   No Windows (PowerShell):

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=test,local"
   ```

5. Quando aparecer `Started CoreApplication`, a API está em **http://localhost:8082**. Você pode realizar as requisições utilizando o Postman ou diretamente pelo nosso Front-End.

   Para usar a interface gráfica, basta clonar o repositório `ReservaAi-frontend` na mesma máquina onde este projeto está localizado.

### Usuários de teste

Usuários criados automaticamente no modo local, todos com a senha `Senha@123` (não precisam trocar a senha):

| Perfil | E-mail | Matrícula |
|---|---|---|
| ADMIN | admin@reservaai.local | 10001 |
| WEG | weg@reservaai.local | 10002 |
| MANAGEMENT | gestor@reservaai.local | 10003 |
| SENAI | senai@reservaai.local | 10004 |

O login aceita e-mail ou matrícula no campo `username`. E a senha deve ser colocada no campo `password`.

Exemplo de um corpo de uma requisição com JSON: 

   ```
   {
       "username": "admin@reservaai.local",
       "password" : "Senha@123"
   }
   ```

Após enviar os dados de login, se a autenticação for bem-sucedida (retorno 200 OK), o token de acesso será gerado e armazenado automaticamente nos Cookies do navegador sob o nome `token`.

### Cadastro de usuário e primeiro acesso

O cadastro (`POST /users/register`) **não recebe senha**: o sistema gera uma senha provisória aleatória e a envia por e-mail.
A matrícula deve ter exatamente 5 números e o e-mail e a matrícula não podem se repetir (409).

Enquanto a senha provisória não for trocada, o login responde **428 (Precondition Required)** e não gera token.
O usuário troca a senha em `POST /auth/first-access` (público). A resposta já é um login: 200 com os cookies `token` e `role`, sem precisar entrar de novo:

   ```
   {
       "username": "10005",
       "temporaryPassword": "senha-recebida-por-email",
       "newPassword": "MinhaNovaSenha1"
   }
   ```

### Endereços úteis (modo local)

| O quê | URL |
|---|---|
| Swagger UI (testar a API) | http://localhost:8080/swagger-ui.html |
| Console do H2 | http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:coredb`, usuário `sa`, senha vazia) |
| Base da API | http://localhost:8080/api/v1 |

Para testar pelo Swagger: use `POST /api/v1/auth/login`, copie o `token` da resposta, clique em **Authorize** e cole o token.

## Rodando em produção (PostgreSQL no AWS RDS)

Sem o perfil `test`, a aplicação sobe na porta **8081** e conecta ao PostgreSQL no AWS RDS com autenticação IAM. Você precisa de:

- Um banco PostgreSQL no RDS com **autenticação IAM** habilitada.
- As tabelas `users`, `room`, `device` e `reservation` já criadas (a aplicação só valida o schema, não cria tabelas).
- Credenciais AWS configuradas na máquina (`aws configure` ou variáveis `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY`).
- No `.env`: `AWS_ENDPOINT`, `DB_REGION`, `DB_USERNAME`, `JWT_SECRET` e `JWT_ISSUER`.

Depois:

```bash
./mvnw spring-boot:run
```

## Variáveis de ambiente

| Variável | Obrigatória | Descrição |
|---|---|---|
| `JWT_SECRET` | Sim | Chave usada para assinar os tokens JWT |
| `JWT_ISSUER` | Não | Emissor do token (padrão `reserva-ai-api`) |
| `AWS_ENDPOINT` | Só em produção | Endereço do banco no RDS |
| `DB_REGION` | Só em produção | Região AWS do banco |
| `DB_USERNAME` | Só em produção | Usuário do banco |

As variáveis são lidas do arquivo `.env` na raiz. Esse arquivo não vai para o Git.

## Testes

```bash
./mvnw clean test
```

Os testes usam o perfil `test` (H2 em memória) e rodam no CI a cada push ou PR para `main` e `develop`.

## Documentação

- **Swagger UI:** `/swagger-ui.html` (endpoints, exemplos e respostas).
- **Javadoc:** gerado no build (`./mvnw process-classes`) e servido em `/javadoc/`.

## Estrutura do projeto

```
src/main/java/br/com/reservaai/core/
├── identity/      Usuários, login e JWT
├── room/          Salas
├── devices/       Dispositivos
├── reservations/  Reservas (solicitação, aprovação, cancelamento, calendário)
└── shared/        Exceções e tratamento global de erros
```

## Principais endpoints

Todos sob `/api/v1`. Exceto o login e o primeiro acesso, exigem `Authorization: Bearer <token>`.

| Método | Rota | Descrição |
|---|---|---|
| POST | `/auth/login` | Login (público) |
| POST | `/auth/first-access` | Troca a senha provisória e já autentica (público) |
| POST | `/auth/logout` | Encerra a sessão (invalida o token) |
| GET | `/auth/validate` | 204 enquanto o token for válido |
| POST | `/auth/reset-password` | Redefine a senha (própria conta ou ADMIN) |
| POST | `/users/register` | Cadastra usuário (senha provisória por e-mail) |
| DELETE | `/users/{email}` | Remove usuário |
| POST | `/reserves` | Solicita reserva de sala ou dispositivo |
| GET | `/reserves/monthly` | Reservas aprovadas do mês em diante |
| GET | `/reserves/my-reservations` | Reservas do usuário logado |
| PATCH | `/reserves/rooms/{id}`, `/reserves/devices/{id}` | Cancela reserva |
| PATCH | `/reserves/room/{id}/approval` | Aprova ou recusa reserva de sala (recusa exige motivo) |

### Regras de reserva validadas no back-end

- Horário entre 07:30 e 21:45, sem sábados e domingos, início e término no mesmo dia, início no futuro (não há antecedência mínima).
- Status inicial da reserva de sala pelo perfil de quem cria: SENAI → `PENDING_SENAI`, MANAGEMENT → `PENDING_WEG`, WEG → `APPROVED`.
- Sala e dispositivo não podem ser removidos com reservas ativas.
- Série de dispositivo e matrícula de usuário têm exatamente 5 números.

A lista completa está no Swagger UI.

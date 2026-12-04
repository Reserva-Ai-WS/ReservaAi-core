# Reserva Ai - sobe o sistema completo (banco, API e front-end) com o Docker.
#
# Em qualquer pasta, no PowerShell ou no CMD:
#   powershell -NoProfile -ExecutionPolicy Bypass -Command "irm https://raw.githubusercontent.com/Reserva-Ai-WS/ReservaAi-core/main/iniciar.ps1 | iex"
#
# O que ele faz:
#   1. Abre o Docker Desktop, se estiver fechado, e espera ficar pronto.
#   2. Usa o compose.yaml da pasta atual; se nao houver, cria a pasta "reservaai" e baixa o compose.yaml.
#   3. Escolhe as portas: front 3000 (ou 3001), API 8081 (ou 8082), banco a partir de 5433.
#   4. Baixa as imagens mais novas, sobe tudo, espera ficar pronto e abre o navegador.
#
# (Texto sem acentos de proposito: assim funciona igual no "irm | iex" e no Windows PowerShell 5.1.)

& {
    # "Continue": no Windows PowerShell 5.1, "Stop" transforma qualquer aviso do docker em erro
    $ErrorActionPreference = "Continue"
    $ProgressPreference = "SilentlyContinue"
    $ComposeUrl = "https://raw.githubusercontent.com/Reserva-Ai-WS/ReservaAi-core/main/compose.yaml"

    function Falhar([string]$mensagem) {
        Write-Host ""
        Write-Host $mensagem -ForegroundColor Red
        throw "RESERVAAI_ABORTADO"
    }

    function Test-Docker {
        docker info *> $null
        return $LASTEXITCODE -eq 0
    }

    function Iniciar-Docker {
        if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
            Falhar "Docker nao encontrado. Instale o Docker Desktop: https://www.docker.com/products/docker-desktop/"
        }
        if (Test-Docker) { return }

        Write-Host "Iniciando o Docker Desktop..." -ForegroundColor Cyan
        docker desktop start *> $null              # Docker Desktop 4.37 ou mais novo
        if ($LASTEXITCODE -ne 0) {
            $exe = Join-Path $env:ProgramFiles "Docker\Docker\Docker Desktop.exe"
            if (-not (Test-Path $exe)) {
                Falhar "Docker Desktop nao encontrado. Instale em https://www.docker.com/products/docker-desktop/"
            }
            Start-Process $exe
        }

        $limite = (Get-Date).AddMinutes(3)
        while (-not (Test-Docker)) {
            if ((Get-Date) -gt $limite) {
                Falhar "O Docker Desktop nao terminou de iniciar. Abra-o, espere aparecer 'Engine running' e rode de novo."
            }
            Start-Sleep -Seconds 3
        }
        Write-Host "Docker pronto." -ForegroundColor Green
    }

    function Test-PortaEmUso([int]$porta) {
        foreach ($endereco in @("127.0.0.1", "::1")) {
            $cliente = [System.Net.Sockets.TcpClient]::new()
            try {
                if ($cliente.ConnectAsync($endereco, $porta).Wait(300)) { return $true }
            } catch { } finally { $cliente.Dispose() }
        }
        try {
            $l = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Any, $porta)
            $l.Start(); $l.Stop()
            return $false
        } catch { return $true }
    }

    function Get-PortaDaLista([int[]]$portas, [string]$nome) {
        foreach ($p in $portas) {
            if (-not (Test-PortaEmUso $p)) { return $p }
        }
        Falhar "As portas $($portas -join ' e ') do $nome estao em uso. Libere uma delas e rode de novo."
    }

    function Get-PortaLivre([int]$porta) {
        while (Test-PortaEmUso $porta) { $porta++ }
        return $porta
    }

    try {
        Iniciar-Docker

        if (-not (Test-Path "compose.yaml")) {
            New-Item -ItemType Directory -Force -Path "reservaai" -ErrorAction Stop | Out-Null
            Set-Location "reservaai"
            Write-Host "Baixando o compose.yaml em $((Get-Location).Path)..." -ForegroundColor Cyan
            Invoke-WebRequest -UseBasicParsing -Uri $ComposeUrl -OutFile "compose.yaml" -ErrorAction Stop
        }

        # Para uma execucao anterior, para liberar as portas que o proprio Reserva Ai estiver usando
        docker compose down *> $null

        $env:FRONT_PORT = Get-PortaDaLista @(3000, 3001) "front-end"
        $env:API_PORT   = Get-PortaDaLista @(8081, 8082) "back-end"
        $env:DB_PORT    = Get-PortaLivre 5433

        Write-Host "Baixando as imagens mais novas..." -ForegroundColor Cyan
        docker compose pull
        if ($LASTEXITCODE -ne 0) { Write-Host "Nao foi possivel atualizar as imagens; usando as que ja existem." -ForegroundColor Yellow }

        Write-Host "Subindo o Reserva Ai (a primeira vez pode levar alguns minutos)..." -ForegroundColor Cyan
        docker compose up -d --wait --wait-timeout 300
        if ($LASTEXITCODE -ne 0) {
            Falhar "Algo deu errado ao subir. Veja os logs com:  docker compose logs backend"
        }

        $app = "http://localhost:$($env:FRONT_PORT)"
        Write-Host ""
        Write-Host "Reserva Ai no ar!" -ForegroundColor Green
        Write-Host "  Aplicacao: $app"
        Write-Host "  Swagger:   http://localhost:$($env:API_PORT)/swagger-ui.html"
        Write-Host "  Banco:     localhost:$($env:DB_PORT) (usuario e senha: reservaai)"
        Write-Host "  Pasta:     $((Get-Location).Path)"
        Write-Host ""
        Write-Host "Para parar: rode 'docker compose down' nessa pasta."
        Start-Process $app
    } catch {
        if ($_.Exception.Message -ne "RESERVAAI_ABORTADO") {
            Write-Host "Erro: $($_.Exception.Message)" -ForegroundColor Red
        }
    }
}

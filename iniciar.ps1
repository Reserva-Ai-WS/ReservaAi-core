# Sobe o Reserva Aí escolhendo as portas automaticamente:
#   front 3000 (ou 3001), API 8081 (ou 8082) e banco a partir de 5433.
# Uso (PowerShell, na pasta do compose.yaml):  .\iniciar.ps1
$ErrorActionPreference = "Stop"

function Get-PortaLivre([int]$porta) {
    while ($true) {
        try {
            $l = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Any, $porta)
            $l.Start(); $l.Stop()
            return $porta
        } catch { $porta++ }
    }
}

function Test-PortaEmUso([int]$porta) {
    # Em uso se alguém responde nela (IPv4 ou IPv6) ou se não dá para abrir a porta
    foreach ($host_ in @("127.0.0.1", "::1")) {
        $c = [System.Net.Sockets.TcpClient]::new()
        try {
            if ($c.ConnectAsync($host_, $porta).Wait(300)) { return $true }
        } catch { } finally { $c.Dispose() }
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
    Write-Host "As portas $($portas -join ' e ') do $nome estão em uso. Libere uma delas e rode de novo." -ForegroundColor Red
    exit 1
}

# Para o projeto antes, para liberar as portas que ele mesmo estiver usando
docker compose down | Out-Null

$env:FRONT_PORT = Get-PortaDaLista @(3000, 3001) "front-end"
$env:API_PORT   = Get-PortaDaLista @(8081, 8082) "back-end"
$env:DB_PORT    = Get-PortaLivre 5433

docker compose up -d
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host ""
Write-Host "Reserva Aí subindo (a API leva uns 30 segundos):"
Write-Host "  Aplicação: http://localhost:$($env:FRONT_PORT)"
Write-Host "  Swagger:   http://localhost:$($env:API_PORT)/swagger-ui.html"
Write-Host "  Banco:     localhost:$($env:DB_PORT)"

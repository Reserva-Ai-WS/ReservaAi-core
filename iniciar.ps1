# Sobe o Reserva Aí escolhendo portas livres automaticamente.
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

# Para o projeto antes, para liberar as portas que ele mesmo estiver usando
docker compose down | Out-Null

$env:FRONT_PORT = Get-PortaLivre 3000
$env:API_PORT   = Get-PortaLivre 8081
if ($env:API_PORT -eq $env:FRONT_PORT) { $env:API_PORT = Get-PortaLivre ([int]$env:FRONT_PORT + 1) }
$env:DB_PORT    = Get-PortaLivre 5433

docker compose up -d
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host ""
Write-Host "Reserva Aí subindo (a API leva uns 30 segundos):"
Write-Host "  Aplicação: http://localhost:$($env:FRONT_PORT)"
Write-Host "  Swagger:   http://localhost:$($env:API_PORT)/swagger-ui.html"
Write-Host "  Banco:     localhost:$($env:DB_PORT)"

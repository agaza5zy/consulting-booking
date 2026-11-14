$ErrorActionPreference = 'Stop'
$project = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
Set-Location -LiteralPath $project
if (-not (Test-Path -LiteralPath '.env')) { Copy-Item -LiteralPath '.env.example' -Destination '.env' }
foreach ($line in Get-Content -LiteralPath '.env') {
    if ($line -match '^([A-Z_]+)=(.*)$') { [Environment]::SetEnvironmentVariable($Matches[1],$Matches[2],'Process') }
}
docker compose up -d mysql mailhog
if ($LASTEXITCODE -ne 0) { throw 'Không khởi động được MySQL/MailHog' }
$env:SERVER_PORT = if ($env:BACKEND_PORT) { $env:BACKEND_PORT } else { '18080' }
Set-Location -LiteralPath (Join-Path $project 'backend')
mvn.cmd spring-boot:run

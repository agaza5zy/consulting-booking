$ErrorActionPreference = 'Stop'
$project = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$backendSource = Join-Path $project 'backend'
$mavenCache = [IO.Path]::GetFullPath((Join-Path $project '../.cache/m2'))
New-Item -ItemType Directory -Path $mavenCache -Force | Out-Null
docker run --rm --memory 1536m --name ptit-consulting-tests `
  --mount "type=bind,source=$backendSource,target=/workspace/backend" `
  --mount "type=bind,source=$mavenCache,target=/root/.m2/repository" `
  --mount 'type=bind,source=/var/run/docker.sock,target=/var/run/docker.sock' `
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal `
  -e MAVEN_OPTS=-Xmx384m `
  -w /workspace/backend maven:3.9.11-eclipse-temurin-17 mvn -B verify
exit $LASTEXITCODE

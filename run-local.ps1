param([switch]$Test)

$ErrorActionPreference = 'Stop'
$envFile = Join-Path $PSScriptRoot '.env.local'
if (-not (Test-Path -LiteralPath $envFile)) {
    throw "Arquivo .env.local não encontrado. Copie .env.local.example para .env.local e ajuste os valores locais."
}

$originalEnvironment = @{}
$exitCode = 1
Push-Location $PSScriptRoot
try {
    Get-Content -LiteralPath $envFile | ForEach-Object {
        if ($_ -match '^\s*(#|$)') { return }
        $name, $value = $_ -split '=', 2
        if (-not $value -and $_ -notmatch '=') { throw "Linha inválida no .env.local: $_" }
        $name = $name.Trim()
        if (-not $originalEnvironment.ContainsKey($name)) {
            $originalEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
        }
        [Environment]::SetEnvironmentVariable($name, $value.Trim(), 'Process')
    }

    if ($Test) {
        # Evita que o valor do .env.local ative o provider real durante os testes.
        if (-not $originalEnvironment.ContainsKey('AI_MOCK_ENABLED')) {
            $originalEnvironment['AI_MOCK_ENABLED'] = [Environment]::GetEnvironmentVariable('AI_MOCK_ENABLED', 'Process')
        }
        $env:AI_MOCK_ENABLED = 'true'

        foreach ($name in @('SPRING_DATASOURCE_URL', 'SPRING_DATASOURCE_USERNAME', 'SPRING_DATASOURCE_PASSWORD')) {
            $originalEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
        }
    }

    & docker compose --env-file .env.local -f compose.dev.yaml up -d mysql mailpit
    if ($LASTEXITCODE -ne 0) {
        $exitCode = $LASTEXITCODE
    }
    else {
        # Ambos os modos dependem do MySQL local estar pronto antes de iniciar.
        $containerId = (& docker compose --env-file .env.local -f compose.dev.yaml ps -q mysql).Trim()
        if (-not $containerId) { throw 'Container MySQL local não foi encontrado após iniciar o Compose.' }
        $healthy = $false
        for ($attempt = 0; $attempt -lt 30; $attempt++) {
            $health = (& docker inspect --format '{{.State.Health.Status}}' $containerId 2>$null).Trim()
            if ($health -eq 'healthy') { $healthy = $true; break }
            if ($health -eq 'unhealthy') { throw 'MySQL local ficou unhealthy; consulte docker compose logs mysql.' }
            Start-Sleep -Seconds 2
        }
        if (-not $healthy) { throw 'MySQL local não ficou saudável no tempo esperado.' }

        if ($Test) {
            $dbPort = $env:DB_PORT
            if ([string]::IsNullOrWhiteSpace($dbPort)) { $dbPort = '3309' }
            $env:SPRING_DATASOURCE_URL = "jdbc:mysql://127.0.0.1:$dbPort/farol_test?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Sao_Paulo"
            $env:SPRING_DATASOURCE_USERNAME = $env:DB_USERNAME
            $env:SPRING_DATASOURCE_PASSWORD = $env:DB_PASSWORD
            & .\mvnw.cmd clean '-DexcludedGroups=gemini-real-api' test
        }
        else {
            # Limpa recursos renomeados que ficaram em target/classes.
            & .\mvnw.cmd clean spring-boot:run
        }
        $exitCode = $LASTEXITCODE
    }
}
finally {
    foreach ($name in $originalEnvironment.Keys) {
        [Environment]::SetEnvironmentVariable($name, $originalEnvironment[$name], 'Process')
    }
    Pop-Location
}

exit $exitCode


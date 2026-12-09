# Run from anywhere: powershell -ExecutionPolicy Bypass -File scripts/setup.ps1
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$utf8 = New-Object System.Text.UTF8Encoding($false)
function New-LocalSecret {
    $bytes = New-Object byte[] 48
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($bytes) } finally { $random.Dispose() }
    return [Convert]::ToBase64String($bytes)
}
$rootConfig = Join-Path $projectRoot '.env'
if (-not (Test-Path -LiteralPath $rootConfig)) {
    $text = "COMPOSE_DB_PASSWORD=$(New-LocalSecret)`nJWT_SECRET_KEY=$(New-LocalSecret)`n"
    [IO.File]::WriteAllText($rootConfig, $text, $utf8)
    Write-Host 'Created root .env with random local secrets.'
} else { Write-Host 'Root .env already exists; kept it.' }
foreach ($folder in @('backend/version1', 'backend/version2', 'frontend')) {
    $name = if ($folder -eq 'frontend') { '.env.local' } else { '.env' }
    $destination = Join-Path (Join-Path $projectRoot $folder) $name
    if (-not (Test-Path -LiteralPath $destination)) {
        # Local backend uses the root demo database via host port5434.
        $example = [IO.File]::ReadAllText((Join-Path (Join-Path $projectRoot $folder) '.env.example'))
        if ($folder -ne 'frontend') {
            # Root secrets stay private; parse only the two keys generated/maintained here.
            $values = @{}
            foreach ($line in [IO.File]::ReadAllLines($rootConfig)) {
                if ($line -match '^(COMPOSE_DB_PASSWORD|JWT_SECRET_KEY)=(.*)$') { $values[$matches[1]] = $matches[2].Trim('"', "'") }
            }
            if (-not $values['COMPOSE_DB_PASSWORD'] -or -not $values['JWT_SECRET_KEY']) { throw 'Root .env must contain COMPOSE_DB_PASSWORD and JWT_SECRET_KEY.' }
            $example = $example.Replace('localhost:5433/officehours', 'localhost:5434/officehours_demo')
            $example = $example.Replace('DB_PASSWORD=officehours_dev', "DB_PASSWORD=$($values['COMPOSE_DB_PASSWORD'])")
            $example = $example.Replace('JWT_SECRET_KEY=replace-with-your-own-random-secret-of-at-least-32-bytes', "JWT_SECRET_KEY=$($values['JWT_SECRET_KEY'])")
        }
        [IO.File]::WriteAllText($destination, $example, $utf8)
        Write-Host "Created $folder/$name."
    } else { Write-Host "$folder/$name already exists; kept it." }
}
Write-Host 'Next: docker compose --profile demo up -d --build'

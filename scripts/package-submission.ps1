[CmdletBinding()]
param([string]$Destination)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
if (-not $Destination) {
    $Destination = Join-Path $projectRoot ('backups/officehours-submission-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.zip')
}
$Destination = [IO.Path]::GetFullPath($Destination)
if (Test-Path -LiteralPath $Destination) { throw 'Destination already exists; choose a new ZIP path.' }
$manifestPath = $Destination + '.manifest.txt'
if (Test-Path -LiteralPath $manifestPath) { throw 'Manifest already exists; choose a new ZIP path.' }
# Git supplies source candidates, including this task's uncommitted files.
# Explicit filters also protect against accidentally tracked local data.
Push-Location $projectRoot
try {
    $previousEncoding = $OutputEncoding
    $previousConsoleEncoding = [Console]::OutputEncoding
    $utf8 = New-Object System.Text.UTF8Encoding($false)
    $OutputEncoding = $utf8
    [Console]::OutputEncoding = $utf8
    $candidates = @(& git -c core.quotepath=false ls-files --cached --others --exclude-standard)
    if ($LASTEXITCODE -ne 0) { throw 'Git source inventory failed.' }
    $files = @($candidates | Sort-Object -Unique | Where-Object {
        $relative = $_
        $leaf = [IO.Path]::GetFileName($relative)
        $relative -notmatch '(^|/)(\.git|node_modules|\.next|target|dist|build|coverage|backups|\.idea|\.vscode|__pycache__)(/|$)' -and
        $relative -notmatch '\.(dump|log|pyc|pyo|tsbuildinfo|zip|pem|key)$' -and
        $relative -notmatch '(^|/)(\.DS_Store|Thumbs\.db)$' -and
        ($leaf -notlike '.env*' -or $leaf -eq '.env.example') -and
        (Test-Path -LiteralPath (Join-Path $projectRoot $relative) -PathType Leaf)
    })
    foreach ($required in @('README.md', 'frontend/package-lock.json', 'backend/version1/pom.xml', 'backend/version2/pom.xml', 'backend/version2/.env.example')) {
        if ($required -notin $files) { throw "Missing required source: $required" }
    }
    Add-Type -AssemblyName System.IO.Compression
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($Destination)) | Out-Null
    $archive = [IO.Compression.ZipFile]::Open($Destination, [IO.Compression.ZipArchiveMode]::Create)
    try {
        foreach ($relative in $files) {
            [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive, (Join-Path $projectRoot $relative), $relative, [IO.Compression.CompressionLevel]::Optimal) | Out-Null
        }
    } finally { $archive.Dispose() }
    [IO.File]::WriteAllLines($manifestPath, [string[]]$files, $utf8)
    Write-Host "Created $Destination ($($files.Count) files). Exact inventory: $manifestPath"
} finally {
    $OutputEncoding = $previousEncoding
    [Console]::OutputEncoding = $previousConsoleEncoding
    Pop-Location
}

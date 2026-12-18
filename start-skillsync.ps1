$ErrorActionPreference = "Stop"

$jdk25 = "C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot"
if (Test-Path $jdk25) {
    $env:JAVA_HOME = $jdk25
    $env:PATH = "$jdk25\bin;$env:PATH"
}

$envFile = Join-Path $PSScriptRoot "backend\.env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        if ($_ -match '^\s*([^#=]+?)\s*=\s*(.*)\s*$') {
            [Environment]::SetEnvironmentVariable($matches[1], $matches[2], 'Process')
        }
    }
}

Write-Host "Starting SkillSync Frontend on http://127.0.0.1:3000 ..."
$frontendJob = Start-Process -FilePath "python" -ArgumentList "-m", "http.server", "3000" -WorkingDirectory $PSScriptRoot -PassThru

Write-Host "Starting SkillSync Backend on http://127.0.0.1:8080 (JAVA_HOME=$env:JAVA_HOME) ..."
try {
    Push-Location (Join-Path $PSScriptRoot "backend")
    & .\mvnw.cmd spring-boot:run
} finally {
    Pop-Location
    if ($frontendJob -and -not $frontendJob.HasExited) {
        Stop-Process -Id $frontendJob.Id -Force -ErrorAction SilentlyContinue
    }
}

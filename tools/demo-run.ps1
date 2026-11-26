#Requires -Version 5.1
# Saves HTML/JSON of all scenarios, topology, health and metrics into artifacts/demo.
# Run: powershell -ExecutionPolicy Bypass -File .\tools\demo-run.ps1
# ASCII-only source: Windows PowerShell 5.1 reads BOM-less files using the ANSI codepage.
param(
    [string]$BaseUrl = 'http://localhost',
    [string]$CatalogUrl = 'http://localhost:8081',
    [string]$ProviderUrl = 'http://localhost:8082'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
    $outDir = Join-Path $root 'artifacts\demo'
    New-Item -ItemType Directory -Force -Path $outDir | Out-Null
    $summary = New-Object System.Collections.Generic.List[string]
    $token = ''

    # curl.exe on Windows cannot open paths with non-ASCII characters: use relative ASCII paths.
    function Write-AsciiJson([string]$name, [string]$json) {
        Set-Content -Path (Join-Path $outDir $name) -Encoding ascii -NoNewline -Value $json
        return "artifacts/demo/$name"
    }

    function Invoke-Capture([string]$label, [string]$method, [string]$url, [string]$outName,
                            [string]$bodyFile = '', [switch]$Anonymous) {
        $outPath = Join-Path $outDir $outName
        $relativeOut = "artifacts/demo/$outName"
        $argsList = @('-sS', '-o', $relativeOut, '-w', '%{http_code}', '-X', $method, '--max-time', '50')
        if ($bodyFile) { $argsList += @('-H', 'Content-Type: application/json', '-d', "@$bodyFile") }
        if (-not $Anonymous -and $token) { $argsList += @('-H', "Authorization: Bearer $token") }
        $argsList += $url
        $status = (& curl.exe @argsList | Out-String).Trim()
        $size = if (Test-Path $outPath) { (Get-Item $outPath).Length } else { 0 }
        $summary.Add(("{0,-24} {1,-5} {2,-4} {3,8} bytes  {4}" -f $label, $method, $status, $size, $outName))
        Write-Host ("{0}: HTTP {1}" -f $label, $status)
        return $status
    }

    $loginBody = Write-AsciiJson 'login-request.json' '{"email":"demo@example.com","password":"demopass123"}'
    $null = Invoke-Capture 'login' 'POST' "$BaseUrl/api/auth/login" 'login.json' $loginBody '' $true
    $loginJson = Get-Content (Join-Path $outDir 'login.json') -Raw -Encoding UTF8 | ConvertFrom-Json
    $token = $loginJson.access_token
    if (-not $token) { throw 'No access_token in login.json' }

    $null = Invoke-Capture 'gateway health' 'GET' "$BaseUrl/actuator/health" 'health-gateway.json' '' $true
    $null = Invoke-Capture 'catalog health' 'GET' "$CatalogUrl/actuator/health" 'health-catalog.json' '' $true
    $null = Invoke-Capture 'provider health' 'GET' "$ProviderUrl/actuator/health" 'health-provider.json' '' $true
    $null = Invoke-Capture 'topology' 'GET' "$BaseUrl/api/topology" 'topology.json'
    $null = Invoke-Capture 'courses' 'GET' "$BaseUrl/api/courses?limit=10" 'courses.json'
    $null = Invoke-Capture 'courses real only' 'GET' "$BaseUrl/api/courses?realOnly=true&limit=10" 'courses-real.json'

    $recommendBody = Write-AsciiJson 'recommend-request.json' '{"goal":"Java","hoursPerWeek":6}'
    $null = Invoke-Capture 'recommend' 'POST' "$BaseUrl/api/recommend" 'recommend.json' $recommendBody

    $planBody = Write-AsciiJson 'plan-request.json' '{"goal":"Java","weeks":12,"hoursPerWeek":6,"courseCount":3,"priority":"speed"}'
    $null = Invoke-Capture 'plan' 'POST' "$BaseUrl/api/plan" 'plan.json' $planBody

    $badPlanBody = Write-AsciiJson 'plan-invalid-request.json' '{"goal":"Java","weeks":12,"hoursPerWeek":1,"courseCount":20}'
    $null = Invoke-Capture 'plan invalid (400)' 'POST' "$BaseUrl/api/plan" 'plan-invalid.json' $badPlanBody

    $progressBody = Write-AsciiJson 'progress-request.json' '{"courseId":"demo-stepik-java","title":"Java","doneModules":3,"totalModules":10,"deadline":"2026-12-31","notes":"demo run"}'
    $null = Invoke-Capture 'progress save' 'POST' "$BaseUrl/api/progress" 'progress-save.json' $progressBody
    $null = Invoke-Capture 'progress list' 'GET' "$BaseUrl/api/progress" 'progress-list.json'

    $null = Invoke-Capture 'metrics catalog' 'GET' "$CatalogUrl/actuator/metrics/pt.cache.access" 'metrics-catalog.json' '' $true
    $null = Invoke-Capture 'metrics provider' 'GET' "$ProviderUrl/actuator/metrics/pt.source.requests" 'metrics-provider.json' '' $true

    $null = Invoke-Capture 'login page' 'GET' "$BaseUrl/login" 'login.html' '' $true
    $null = Invoke-Capture 'courses page' 'GET' "$BaseUrl/ui/courses" 'courses.html'
    $null = Invoke-Capture 'plan page' 'GET' "$BaseUrl/ui/plan" 'plan.html'
    $null = Invoke-Capture 'topology page' 'GET' "$BaseUrl/ui/topology" 'topology.html'
}
catch {
    $summary.Add("ERROR: $($_.Exception.Message)")
    Write-Error $_
}
finally {
    $summaryPath = Join-Path $outDir 'summary.txt'
    $encoding = New-Object System.Text.UTF8Encoding($false)
    $header = @('CourseTracker demo run', "Generated: $(Get-Date -Format o)", "Base: $BaseUrl", '',
                'STATUS  content files in artifacts/demo', '')
    [System.IO.File]::WriteAllLines($summaryPath, ($header + $summary), $encoding)
    Write-Host "Summary: $summaryPath"
    Pop-Location
}

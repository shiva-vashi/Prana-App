<#
.SYNOPSIS
  Install Prana on your phone using the values in secrets.json (repo root, gitignored).

.EXAMPLE
  .\deployments\phone\phone.ps1 pair      # first time only, Wi-Fi
  .\deployments\phone\phone.ps1 connect   # each Wi-Fi session
  .\deployments\phone\phone.ps1 install   # build the release app, install and open (Wi-Fi if connected, else USB)
  .\deployments\phone\phone.ps1 status    # which devices adb sees
#>
param([ValidateSet('pair', 'connect', 'install', 'status')][string]$Action = 'install')

$ErrorActionPreference = 'Stop'
$root = Resolve-Path "$PSScriptRoot\..\.."
$secretsFile = Join-Path $root 'secrets.json'
if (-not (Test-Path $secretsFile)) {
    throw "secrets.json not found. Copy secrets.example.json to secrets.json and fill in your phone's values."
}
$phone = (Get-Content $secretsFile -Raw | ConvertFrom-Json).phone
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
$wifi = "$($phone.ip):$($phone.connectPort)"

function Get-Devices { & $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\sdevice$' } | ForEach-Object { ($_ -split '\s+')[0] } }

switch ($Action) {
    'pair' {
        & $adb pair "$($phone.ip):$($phone.pairPort)" $phone.pairCode
    }
    'connect' {
        if (-not $phone.connectPort) { throw "Set connectPort in secrets.json (Wireless debugging -> IP address & Port)." }
        & $adb connect $wifi
    }
    'status' {
        & $adb devices -l
    }
    'install' {
        $devices = @(Get-Devices)
        $target = if ($devices -contains $wifi) { $wifi } elseif ($devices -contains $phone.usbSerial) { $phone.usbSerial } else { $null }
        if (-not $target) { throw "$($phone.name) not found. Plug in the USB cable, or run 'phone.ps1 connect' for Wi-Fi." }
        Write-Host "Installing on $($phone.name) ($target)..."
        Push-Location $root
        try {
            & .\gradlew.bat :androidApp:assembleRelease
            if ($LASTEXITCODE -ne 0) { throw 'The release build failed.' }
        } finally { Pop-Location }
        & $adb -s $target install -r (Join-Path $root 'androidApp\build\outputs\apk\release\androidApp-release.apk')
        if ($LASTEXITCODE -ne 0) { throw 'The install failed.' }
        & $adb -s $target shell monkey -p com.shivavashi.prana -c android.intent.category.LAUNCHER 1 | Out-Null
        Write-Host "Done. Prana is open on your phone."
    }
}

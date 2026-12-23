# ScreenReader.java on the emulator: building it, starting it, and asking it things.
# smoke-test.ps1 loads this file; it does nothing by itself.

# `uiautomator dump` takes about 2 seconds, nearly all of it to start and to wait. ScreenReader.java reads
# the same way but stays running, which takes about 0.1 seconds. It is built here, with the JDK and the SDK.
function Build-ScreenReader {
    $source = $readerSource
    $build = Join-Path $outDir 'reader'
    $dex = Join-Path $build 'classes.dex'
    if ((Test-Path $dex) -and (Get-Item $dex).LastWriteTime -gt (Get-Item $source).LastWriteTime) { return $dex }
    $javac = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\javac.exe' } else { 'javac' }
    $newest = { [version]($_.Name -replace '^android-', '' -replace '^(\d+)$', '$1.0') }
    $platform = Get-ChildItem (Join-Path $sdk 'platforms') -Directory |
        Where-Object { $_.Name -match '^android-\d+(\.\d+)?$' } | Sort-Object $newest | Select-Object -Last 1
    $tools = Get-ChildItem (Join-Path $sdk 'build-tools') -Directory |
        Where-Object { $_.Name -match '^\d+(\.\d+)+$' } | Sort-Object { [version]$_.Name } | Select-Object -Last 1
    $android = Join-Path $platform.FullName 'android.jar'
    New-Item -ItemType Directory -Force $build | Out-Null
    & $javac --release 11 -nowarn -encoding UTF-8 -cp $android -d $build $source | Out-Host
    if ($LASTEXITCODE -ne 0) { throw 'ScreenReader.java did not compile.' }
    & (Join-Path $tools.FullName 'd8.bat') --min-api 31 --lib $android --output $build (Join-Path $build 'ScreenReader.class') | Out-Host
    if ($LASTEXITCODE -ne 0) { throw 'd8 failed on ScreenReader.' }
    $dex
}

$script:reader = $null

function Read-ReaderLine {
    $line = $script:reader.StandardOutput.ReadLineAsync()
    if (-not $line.Wait(10000)) { throw 'the screen reader does not answer' }
    $line.Result
}

function Start-Reader {
    $info = [Diagnostics.ProcessStartInfo]::new($adbExe)
    $command = "CLASSPATH=/system/framework/uiautomator.jar:$readerPath exec app_process /system/bin ScreenReader"
    foreach ($a in '-s', $serial, 'shell', $command) { $info.ArgumentList.Add($a) }
    $info.RedirectStandardInput = $true
    $info.RedirectStandardOutput = $true
    $info.UseShellExecute = $false
    $info.StandardOutputEncoding = [Text.Encoding]::UTF8
    $script:reader = [Diagnostics.Process]::Start($info)
    if ((Read-ReaderLine) -ne 'READY') { throw 'the screen reader did not start' }
}

function Stop-Reader {
    if ($script:reader -and -not $script:reader.HasExited) {
        $script:reader.StandardInput.Close()   # it ends when there is nothing more to read
        if (-not $script:reader.WaitForExit(3000)) { $script:reader.Kill() }
    }
    $script:reader = $null
}

# Sends the reader one line and returns the line it answers.
function Invoke-Reader([string]$request) {
    # Twice, because the reader ends when adb restarts as root or back.
    for ($try = 1; $try -le 2; $try++) {
        try {
            if (-not $script:reader -or $script:reader.HasExited) { Start-Reader }
            $script:reader.StandardInput.WriteLine($request)
            $line = Read-ReaderLine
            if ($null -ne $line) { return $line }
        } catch { if ($try -eq 2) { throw } }
        Stop-Reader
    }
    ''
}

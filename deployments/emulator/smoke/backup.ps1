# Backup files in Downloads, through the system's file picker.
# smoke-test.ps1 loads this file; it does nothing by itself.

function Get-BackupFiles { @(Adb shell 'ls /sdcard/Download/prana-backup-*.json 2>/dev/null' | Where-Object { $_ }) }

# Saves in the system's file picker, which must be showing Downloads. The file
# is the one that wasn't there before, so other backups are never touched.
function Save-BackupFile {
    $before = Get-BackupFiles
    Invoke-Tap (Wait-Node 'Back up to a file')
    $null = Wait-Node 'Downloads'
    $save = Wait-For "the file picker's Save button" {
        Get-Nodes | Where-Object { $_.Id -ceq 'android:id/button1' } | Select-Object -First 1
    }
    Invoke-Tap $save
    $script:backupFile = Wait-For 'the backup file in Downloads' {
        Get-BackupFiles | Where-Object { $_ -cnotin $before } | Select-Object -First 1
    }
    $script:madeFiles += $script:backupFile
}

function Open-BackupFile {
    if (-not $script:backupFile) { throw 'no backup file from this run' }
    Invoke-Tap (Wait-Node 'Restore from a file')
    Invoke-Tap (Wait-Node ($script:backupFile -replace '^.*/', ''))
}

function Open-DamagedBackupFile {
    if (-not $script:backupFile) { throw 'no backup file from this run' }
    Adb shell "echo damaged > '$($script:backupFile)'"
    Open-BackupFile
}

# Restores one of the backup files in smoke/backups, such as 'empty', from any page.
function Restore-TrackedBackup([string]$name) {
    $script:backupFile = "/sdcard/Download/prana-backup-smoke-$name.json"
    $script:madeFiles += $script:backupFile
    Adb push (Join-Path $PSScriptRoot "backups\$name.json") $script:backupFile *> $null
    if ($LASTEXITCODE -ne 0) { throw "couldn't copy the backup file '$name' to the emulator" }
    Restart-App
    Invoke-Taps 'More', 'Back up and restore'
    Open-BackupFile
    Invoke-Taps 'Replace'
}

# Making, changing and deleting counts and groups in the app.
# smoke-test.ps1 loads this file; it does nothing by itself.

# From Home and back to it: a new count with one japa. It keeps the time it was made as its name.
function Add-CountedCount {
    Invoke-Taps 'Japa', 'Add', 'New count', 'Add one'
    $null = Wait-Node '1'
    $script:counted = (Wait-For 'the new count' {
        Get-Nodes | Where-Object { $_.Text -match '^\d{4}-\d\d-\d\dT\d\d:\d\d' } | Select-Object -First 1
    }).Text
    Invoke-Path '<', '<'
}

# From the Japa list and back to it.
function New-Count([string]$title) {
    Invoke-Taps 'Add', 'New count'
    # A new count is named after the time, so its row can't be mistaken for another.
    $new = Wait-For 'the new count' {
        Get-Nodes | Where-Object { $_.Text -match '^\d{4}-\d\d-\d\dT\d\d:\d\d' } | Select-Object -First 1
    }
    $null = Wait-Node 'Add one'
    Invoke-Action @{ Do = 'back' }
    $null = Wait-Node 'Add'
    Invoke-Action @{ Do = 'menuFor'; Arg = $new.Text, 'More options' }
    Invoke-Taps 'Rename'
    Invoke-Action @{ Do = 'type'; Arg = 'Title', $title }
    Invoke-Taps 'Save'
}

# From the Japa list and back to it.
function New-Group([string]$name, [string[]]$titles) {
    Invoke-Taps 'Add', 'New group'
    Invoke-Action @{ Do = 'type'; Arg = 'Name', $name }
    Invoke-Action @{ Do = 'type'; Arg = 'Target count', '1000' }
    Invoke-Taps $titles
    Invoke-Taps 'Save'
}

# From a page that lists the count, and back to it.
function Set-Japa([string]$title, [int]$japa, [int]$From = 0) {
    Invoke-Taps $title, "^$From done"
    Invoke-Action @{ Do = 'type'; Arg = 'Japa done', "$japa" }
    Invoke-Taps 'Save'
    $null = Wait-Node "^$japa done"
    Invoke-Action @{ Do = 'back' }
}

function Remove-Count([string]$title) {
    Invoke-Action @{ Do = 'menuFor'; Arg = $title, 'More options' }
    Invoke-Taps 'Delete'
    $null = Wait-Node 'Cancel'
    Invoke-Taps 'Delete'
}

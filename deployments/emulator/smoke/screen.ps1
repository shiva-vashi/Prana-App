# What is on the screen: reading it, finding things on it, waiting for them, tapping them, and the keyboard.
# smoke-test.ps1 loads this file; it does nothing by itself.

function Get-Nodes {
    $raw = Invoke-Reader $screenSize
    $script:raw = $raw
    $start = $raw.IndexOf('<?xml')
    if ($start -lt 0) { return @() }
    try { [xml]$doc = $raw.Substring($start) } catch { return @() }
    foreach ($n in $doc.SelectNodes('//node')) {
        if ($n.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
            [pscustomobject]@{
                Text = $n.text; Desc = $n.'content-desc'; Id = $n.'resource-id'
                Checkable = $n.checkable -eq 'true'; Checked = $n.checked -eq 'true'
                Enabled = $n.enabled -eq 'true'; Clickable = $n.clickable -eq 'true'
                X1 = [int]$Matches[1]; Y1 = [int]$Matches[2]; X2 = [int]$Matches[3]; Y2 = [int]$Matches[4]
            }
        }
    }
}

# The screen once it stands still: read until two reads in a row are the same, so that a tap can't land
# where a menu or page was only on its way. The read that let the last step pass counts as the first.
# A screen that never stands still, such as a running Breathe session, is taken as it is after a few reads.
function Get-Screen {
    if (-not $script:screen) {
        for ($i = 1; $i -le 5; $i++) {
            $before = $script:raw
            if ($before) { Start-Sleep -Milliseconds 80 }
            $nodes = @(Get-Nodes)
            if ($before -and $script:raw -ceq $before) { break }
        }
        $script:screen = $nodes
    }
    $script:screen
}

# An expectation is a substring of some node's text or content description;
# prefix '=' for an exact match.
function Test-Expect($nodes, [string]$e) {
    foreach ($n in $nodes) {
        foreach ($v in @($n.Text, $n.Desc)) {
            if (-not $v) { continue }
            if ($e.StartsWith('=')) { if ($v -ceq $e.Substring(1)) { return $true } }
            elseif ($v.Contains($e)) { return $true }
        }
    }
    return $false
}

# Exact text or content description; prefix '^' to match the start instead.
function Find-Node($nodes, [string]$label) {
    if ($label.StartsWith('^')) {
        $p = $label.Substring(1)
        return $nodes | Where-Object { ($_.Text -and $_.Text.StartsWith($p)) -or ($_.Desc -and $_.Desc.StartsWith($p)) } | Select-Object -First 1
    }
    $nodes | Where-Object { $_.Text -ceq $label -or $_.Desc -ceq $label } | Select-Object -First 1
}

# Whether the button with this text, or the row or chip around it, has $test.
function Test-Around($nodes, [string]$label, [scriptblock]$test) {
    $n = Find-Node $nodes $label
    if (-not $n) { return $false }
    [bool]($nodes | Where-Object { $_.X1 -le $n.X1 -and $_.Y1 -le $n.Y1 -and $_.X2 -ge $n.X2 -and $_.Y2 -ge $n.Y2 } |
        Where-Object $test)
}

# The switch beside the label, or the chip, radio row or segment around it.
function Find-Checkable($nodes, [string]$label) {
    $n = Find-Node $nodes $label
    if (-not $n) { return $null }
    $row = @($nodes | Where-Object { $_.Checkable -and $_.Y1 -le $n.Y2 -and $_.Y2 -ge $n.Y1 })
    $around = $row | Where-Object { $_.X1 -le $n.X1 -and $_.X2 -ge $n.X2 } | Select-Object -First 1
    if ($around) { $around } else { $row | Select-Object -First 1 }
}

# What a step expects of the screen and doesn't find there, in words.
function Get-Unmet($step, $nodes) {
    $step.Expect | Where-Object { $_ -and -not (Test-Expect $nodes $_) }
    foreach ($label in $step.Checked | Where-Object { $_ }) {
        $c = Find-Checkable $nodes $label
        if (-not ($c -and $c.Checked)) { "$label (on)" }
    }
    foreach ($label in $step.Unchecked | Where-Object { $_ }) {
        $c = Find-Checkable $nodes $label
        if (-not $c -or $c.Checked) { "$label (off)" }
    }
    foreach ($label in $step.Enabled | Where-Object { $_ }) {
        if (-not (Test-Around $nodes $label { $_.Clickable -and $_.Enabled })) { "$label (can be tapped)" }
    }
    foreach ($label in $step.Disabled | Where-Object { $_ }) {
        if (-not (Test-Around $nodes $label { -not $_.Enabled })) { "$label (can't be tapped)" }
    }
}

function Wait-Node([string]$label) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        $isFresh = -not $script:screen
        $node = Find-Node @(Get-Screen) $label
        if ($node) { return $node }
        $script:screen = $null
        if ($isFresh) { Start-Sleep -Milliseconds 200 }
    } while ((Get-Date) -lt $deadline)
    throw "nothing on screen labelled '$label'"
}

function Invoke-Tap($node) {
    $script:screen = $null
    $script:raw = $null
    $at = "$([int](($node.X1 + $node.X2) / 2)) $([int](($node.Y1 + $node.Y2) / 2))"
    if ((Invoke-Reader "tap $at") -ne 'true') { throw "could not tap at $at" }
}

# Top edge (y) of the on-screen keyboard once it has finished opening, or $null
# if it doesn't open within a few seconds.
function Get-KeyboardTop {
    $deadline = (Get-Date).AddSeconds(3)
    do {
        $win = Adb shell dumpsys window | Out-String
        if ($win -match 'mImeShowing=true' -and $win -match 'type=ime frame=\[\d+,(\d+)\]') { return [int]$Matches[1] }
        Start-Sleep -Milliseconds 250
    } while ((Get-Date) -lt $deadline)
    return $null
}

# Hide the keyboard only if it covers part of the dialog (its buttons, say).
# Back hides it, but a Back that arrives while the keyboard is still opening
# closes the dialog as well and loses the typed text, so: wait until the
# keyboard is fully open, press Back only when needed, then check the field
# is still on screen.
function Hide-KeyboardIfCovering([string]$field) {
    $top = Get-KeyboardTop
    if ($null -eq $top) { return }
    $covered = @(Get-Nodes | Where-Object { ($_.Text -or $_.Desc) -and $_.Y2 -gt $top })
    if (-not $covered.Count) { return }
    Close-Keyboard
    if (-not (Find-Node (Get-Nodes) $field)) { throw "Back closed the dialog along with the keyboard ('$field' is gone)" }
}

# On a page the keyboard hides the fields and buttons below, and takes the next Back for itself. It waits
# for the keyboard to be gone: a second Back while it is still closing would leave the page.
function Close-Keyboard {
    if ((Adb shell dumpsys window | Out-String) -notmatch 'mImeShowing=true') { return }
    Adb shell input keyevent 4
    $null = Wait-For 'the keyboard to close' { (Adb shell dumpsys window | Out-String) -notmatch 'mImeShowing=true' }
}

# Runs $test until it returns something, and returns that.
function Wait-For([string]$what, [scriptblock]$test, [int]$Seconds = $TimeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    do {
        $result = & $test
        if ($result) { return $result }
        Start-Sleep -Milliseconds 200
    } while ((Get-Date) -lt $deadline)
    throw "timed out waiting for $what"
}

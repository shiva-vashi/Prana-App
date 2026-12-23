# What a step does (Invoke-Action), and several taps in one step.
# smoke-test.ps1 loads this file; it does nothing by itself.

# From here on, several taps make one step; each waits for its label.
function Invoke-Taps([string[]]$labels) { foreach ($l in $labels) { Invoke-Tap (Wait-Node $l) } }

# The same, where '<' is Back.
function Invoke-Path([string[]]$path) {
    foreach ($l in $path) {
        if ($l -eq '<') { Invoke-Action @{ Do = 'back' }; Start-Sleep -Milliseconds 400 } else { Invoke-Taps $l }
    }
}

# Taps a button that asks first, checks the question, and taps the dialog's button of the same name.
function Confirm-Tap([string]$label, [string]$question) {
    Invoke-Taps $label
    $null = Wait-Node $question
    $null = Wait-Node 'Cancel'
    Invoke-Tap (Get-Screen | Where-Object { $_.Text -ceq $label } | Select-Object -Last 1)
}

function Invoke-Action($step) {
    switch ($step.Do) {
        'tap'  { Invoke-Tap (Wait-Node $step.Arg) }
        'back' {
            # A dialog that is still closing would take it, so wait until the screen stands still, as for a tap.
            $null = Get-Screen
            Adb shell input keyevent 4
        }
        'key'  { Adb shell input keyevent $step.Arg }
        'type' {
            # Arg = @(field label, text): focus the field, clear it, type.
            # Keys sent before the keyboard is fully open can be lost (the
            # field then keeps part of its old text), so wait for it, and try
            # again if the field doesn't hold exactly the typed text.
            $field, $text = $step.Arg
            for ($try = 1; $try -le 3; $try++) {
                Invoke-Tap (Wait-Node $field)
                $null = Get-KeyboardTop
                $null = Wait-For "'$field' to be emptied" { (Invoke-Reader 'clear') -eq 'true' }
                Adb shell input text ($text -replace ' ', '%s')
                Start-Sleep -Milliseconds 300
                if (Test-Expect @(Get-Nodes) "=$text") { break }
            }
            Hide-KeyboardIfCovering $field
        }
        'fill' {
            # 'type' for a field on a page instead of in a dialog.
            Invoke-Action @{ Do = 'type'; Arg = $step.Arg }
            Close-Keyboard
        }
        'menuFor' {
            # Arg = @(row text, menu content description): the row's ⋮ button.
            $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
            do {
                $nodes = @(Get-Screen)
                $row = Find-Node $nodes $step.Arg[0]
                $btn = if ($row) {
                    $nodes | Where-Object { $_.Desc -ceq $step.Arg[1] -and $_.Y1 -le $row.Y2 -and $_.Y2 -ge $row.Y1 } | Select-Object -First 1
                }
                if ($btn) { Invoke-Tap $btn; return }
                $script:screen = $null
                Start-Sleep -Milliseconds 200
            } while ((Get-Date) -lt $deadline)
            throw "no '$($step.Arg[1])' button next to '$($step.Arg[0])'"
        }
        'switch' {
            # Arg = @(label, on): the switch beside the label, tapped only if it isn't already so.
            $label, $on = $step.Arg
            $row = Wait-Node $label
            $switch = Get-Screen | Where-Object { $_.Checkable -and $_.Y1 -le $row.Y2 -and $_.Y2 -ge $row.Y1 } | Select-Object -First 1
            if (-not $switch) { throw "no switch next to '$label'" }
            if ($switch.Checked -ne $on) { Invoke-Tap $switch }
        }
        'run' { & $step.Arg }
        'none' { }
        default { throw "unknown action '$($step.Do)'" }
    }
}

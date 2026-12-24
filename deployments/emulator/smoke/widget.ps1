# The debug app's widget on the launcher: its page, its buttons and its size.
# smoke-test.ps1 loads this file; it does nothing by itself.

function Get-WidgetId {
    $widget = "id=(\d+)\s*\n\s*host=[^\n]*\n\s*provider=[^\n]*\{$([regex]::Escape($pkg))/"
    if ((Adb shell dumpsys appwidget | Out-String) -notmatch $widget) {
        throw "the launcher has no widget of $pkg; add it to the first page by hand"
    }
    $Matches[1]
}

# As the launcher does when the user edits the widget.
function Open-WidgetSettings {
    Adb shell am start -n "$pkg/com.shivavashi.prana.feature.widget.WidgetSettingsActivity" --ei appWidgetId (Get-WidgetId) *> $null
    $null = Wait-Node 'Widget buttons'
}

# Ticks only these on the widget's page.
function Set-WidgetTicks([string[]]$labels) {
    foreach ($l in "Home's shortcuts", 'Japa', 'Sankalpa', 'Breathe', 'Silence', 'Lotus') {
        Invoke-Action @{ Do = 'switch'; Arg = $l, ($l -in $labels) }
    }
}

function Get-WidgetFrame($nodes = @(Get-Nodes)) {
    $nodes | Where-Object { $_.Desc -ceq 'prana-debug' -and -not $_.Text } | Select-Object -First 1
}

# What the debug app's widget shows. The release app's widget can be on the same page, with the same names.
function Get-WidgetNodes {
    $nodes = @(Get-Nodes)
    $frame = Get-WidgetFrame $nodes
    if ($frame) {
        $nodes | Where-Object { $_.X1 -ge $frame.X1 -and $_.X2 -le $frame.X2 -and $_.Y1 -ge $frame.Y1 -and $_.Y2 -le $frame.Y2 }
    }
}

# The names of its buttons in their order; a small widget has them only for screen readers.
function Get-WidgetLabels {
    Get-WidgetNodes | Where-Object { $_.Desc -cne 'prana-debug' } | ForEach-Object { if ($_.Text) { $_.Text } else { $_.Desc } } | Where-Object { $_ }
}

# Saves, and goes to the launcher.
function Save-Widget {
    Invoke-Taps 'Save'
    Exit-App
}

# Touches and holds the widget, and drags the handle in the middle of its right or lower edge to x or y. The launcher
# rounds that to whole cells, at least one.
function Move-WidgetEdge([ValidateSet('X2', 'Y2')][string]$edge, [int]$to) {
    $null = Wait-For "the widget's edge to move" {
        $frame = Wait-For 'the widget' { Get-WidgetFrame }
        if (-not $script:widgetBefore) { $script:widgetBefore = $frame }
        $x = [int](($frame.X1 + $frame.X2) / 2); $y = [int](($frame.Y1 + $frame.Y2) / 2)
        Adb shell input swipe $x $y $x $y 1200
        Start-Sleep -Milliseconds 800
        if ($edge -eq 'X2') { Adb shell input swipe $frame.X2 $y $to $y 700 }
        else { Adb shell input swipe $x $frame.Y2 $x $to 700 }
        Start-Sleep -Milliseconds 500
        # Takes the handles away.
        Adb shell input keyevent 3
        $now = Wait-For 'the widget' { Get-WidgetFrame }
        # Near enough: the launcher has nothing smaller, or rounded it to a cell. If not, the drag missed the handle.
        [math]::Abs($now.$edge - $to) -lt ($now.$edge - $now.($edge -replace '2', '1')) * 0.75
    } -Seconds 25
}

# The size it had before the first drag.
function Restore-WidgetSize {
    $before = $script:widgetBefore
    if (-not $before) { return }
    Adb shell input keyevent 3
    $null = Wait-For 'the old size of the widget' {
        $frame = Wait-For 'the widget' { Get-WidgetFrame }
        if ($frame.X2 -ne $before.X2) { Move-WidgetEdge 'X2' $before.X2 }
        if ($frame.Y2 -ne $before.Y2) { Move-WidgetEdge 'Y2' $before.Y2 }
        $frame = Get-WidgetFrame
        $frame.X2 -eq $before.X2 -and $frame.Y2 -eq $before.Y2
    } -Seconds 40
    $script:widgetBefore = $null
}

# Whether the widget has the first one above the second, in one column.
function Test-WidgetColumn([string]$first, [string]$second, $nodes = @(Get-WidgetNodes)) {
    $a = Find-Node $nodes $first
    $b = Find-Node $nodes $second
    $a -and $b -and $a.Y2 -le $b.Y1 -and $a.X1 -lt $b.X2 -and $b.X1 -lt $a.X2
}

# Whether the widget has the first one beside the second, in one row.
function Test-WidgetRow([string]$first, [string]$second, $nodes = @(Get-WidgetNodes)) {
    $a = Find-Node $nodes $first
    $b = Find-Node $nodes $second
    $a -and $b -and $a.X2 -le $b.X1 -and $a.Y1 -lt $b.Y2 -and $b.Y1 -lt $a.Y2
}

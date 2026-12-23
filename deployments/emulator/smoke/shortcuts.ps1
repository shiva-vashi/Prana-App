# Home's shortcuts, and the page to choose them and put them in order.
# smoke-test.ps1 loads this file; it does nothing by itself.

# The row with a checkbox on the Edit shortcuts page; what is chosen has another row above, to move it.
function Find-ShortcutChoice([string]$name) {
    $nodes = @(Get-Nodes)
    $rows = $nodes | Where-Object { $_.Checkable }
    $nodes | Where-Object { $_.Text -ceq $name } |
        Where-Object { $n = $_; $rows | Where-Object { $_.Y1 -le $n.Y1 -and $_.Y2 -ge $n.Y2 } } | Select-Object -First 1
}

# Scrolls the Edit shortcuts page down until $find finds something.
function Find-ShortcutBelow([string]$what, [scriptblock]$find) {
    for ($try = 1; $try -le 15; $try++) {
        $found = & $find
        if ($found) { return $found }
        Adb shell input swipe 540 1700 540 1000 400
        Start-Sleep -Milliseconds 300
    }
    throw "no $what on the page"
}

# Opens or closes a group by its heading, such as "Japa · 1 chosen". All are closed when the page opens.
function Switch-ShortcutGroup([string]$group) {
    Invoke-Tap (Find-ShortcutBelow "group '$group'" { Find-Node @(Get-Nodes) "^$group · " })
}

# Opens its group, ticks it, and waits until it is ticked. The group must be closed.
function Add-Shortcut([string]$group, [string]$name) {
    Switch-ShortcutGroup $group
    Invoke-Tap (Find-ShortcutBelow "shortcut '$name'" { Find-ShortcutChoice $name })
    $null = Wait-For "'$name' to be ticked" {
        $choice = Find-ShortcutChoice $name
        $choice -and (Get-Nodes | Where-Object { $_.Checked -and $_.Y1 -le $choice.Y1 -and $_.Y2 -ge $choice.Y2 })
    }
}

# Drags a row's handle to the place of another row, and waits until it is there. Both are in a list to put in order.
function Move-ByDragging([string]$name, [string]$to) {
    $from = Wait-Node "Move $name down"
    $target = Wait-Node "Move $to down"
    $isUp = $target.Y1 -lt $from.Y1
    # Screen readers don't get the handle: it is to the right of the arrows.
    $x = [int]($from.X2 + ($from.X2 - $from.X1) / 2)
    Adb shell input swipe $x ([int](($from.Y1 + $from.Y2) / 2)) $x ([int](($target.Y1 + $target.Y2) / 2)) 800
    $null = Wait-For "'$name' to take the place of '$to'" {
        $nodes = @(Get-Nodes)
        $a = Find-Node $nodes "Move $name down"
        $b = Find-Node $nodes "Move $to down"
        $a -and $b -and $a.Y1 -eq $target.Y1 -and ($a.Y1 -lt $b.Y1) -eq $isUp
    }
}

# Whether a row on Home has the first one to the left of the second.
function Test-ShortcutOrder([string]$first, [string]$second, $nodes = @(Get-Nodes)) {
    $a = Find-Node $nodes $first
    $b = Find-Node $nodes $second
    $a -and $b -and $a.X1 -lt $b.X1
}

function Invoke-LongPress([string]$label) {
    $node = Wait-Node $label
    $x = [int](($node.X1 + $node.X2) / 2); $y = [int](($node.Y1 + $node.Y2) / 2)
    Adb shell input swipe $x $y $x $y 1200
}

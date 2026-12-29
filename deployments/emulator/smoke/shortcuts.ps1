# Home's shortcuts, and the page to choose them and put them in order.
# smoke-test.ps1 loads this file; it does nothing by itself.

# The row under "Add" on the Edit shortcuts page; what is chosen has another row above it, in the order.
function Find-ShortcutChoice([string]$name) {
    $nodes = @(Get-Nodes)
    # Scrolled away, it is above everything on the screen.
    $add = Find-Node $nodes 'Add'
    $rows = $nodes | Where-Object { $_.Checkable -and (-not $add -or $_.Y1 -gt $add.Y1) }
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

# Scrolls the Edit shortcuts page back up to what is chosen; open groups can push it off the screen.
function Show-ChosenShortcuts {
    for ($try = 1; $try -le 15; $try++) {
        if (Find-Node @(Get-Nodes) '^On Home · ') { return }
        Adb shell input swipe 540 1000 540 1700 400
        Start-Sleep -Milliseconds 300
    }
    throw 'the chosen shortcuts are not on the page'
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
        # The new row on top can push the one under "Add" off the screen.
        $row = Find-ShortcutChoice $name
        if (-not $row) { $row = Find-OrderRow $name }
        $row -and (Get-Nodes | Where-Object { $_.Checked -and $_.Y1 -le $row.Y1 -and $_.Y2 -ge $row.Y2 })
    }
}

# The ticked row of the list to put in order, which is above the same name under "Add".
function Find-OrderRow([string]$name, $nodes = @(Get-Nodes)) {
    $add = Find-Node $nodes 'Add'
    $label = Find-Node $nodes $name
    if (-not ($add -and $label -and $label.Y1 -lt $add.Y1)) { return }
    $nodes | Where-Object { $_.Checked -and $_.Y1 -le $label.Y1 -and $_.Y2 -ge $label.Y2 } | Select-Object -First 1
}

# Whether that list has the first one above the second.
function Test-OrderRows([string]$first, [string]$second) {
    $nodes = @(Get-Nodes)
    $a = Find-OrderRow $first $nodes
    $b = Find-OrderRow $second $nodes
    $a -and $b -and $a.Y1 -lt $b.Y1
}

# Drags a row's handle to the place of another row, and waits until it is there. Both are in a list to put in order.
function Move-ByDragging([string]$name, [string]$to) {
    $from = Wait-For "'$name' in the order" { Find-OrderRow $name }
    $target = Wait-For "'$to' in the order" { Find-OrderRow $to }
    $isUp = $target.Y1 -lt $from.Y1
    # Screen readers don't get the handle: it is a square to the left of the row.
    $x = [int]($from.X1 - ($from.Y2 - $from.Y1) / 2)
    Adb shell input swipe $x ([int](($from.Y1 + $from.Y2) / 2)) $x ([int](($target.Y1 + $target.Y2) / 2)) 800
    $null = Wait-For "'$name' to take the place of '$to'" {
        $nodes = @(Get-Nodes)
        $a = Find-OrderRow $name $nodes
        $b = Find-OrderRow $to $nodes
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

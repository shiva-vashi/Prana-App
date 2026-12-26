# Part Widget: the home screen widget.

$widget = @(
    $start
    @{ Name = 'The widget is on the launcher'; Do = 'run'; Arg = { Add-MissingWidget } }
    $start
    @{ Name = 'A count for Home'; Do = 'run'; Arg = { Add-CountedCount; $null = Wait-Node $script:counted }; Expect = '=Silence insights', '=Reminders' }
    @{ Name = "The widget's page"; Do = 'run'; Arg = { Open-WidgetSettings }; Expect = '=On the widget', '=Add', "=Home's shortcuts", '=Lotus', '=Cancel' }
    @{ Name = 'Nothing ticked'; Do = 'run'; Arg = { Set-WidgetTicks }; Unchecked = "Home's shortcuts", 'Japa', 'Lotus'; Absent = 'can read them'; Disabled = 'Save' }
    @{ Name = "Only Home's shortcuts"; Do = 'run'; Arg = { Set-WidgetTicks "Home's shortcuts" }; Checked = "Home's shortcuts"; Unchecked = 'Lotus'; Expect = 'can read them'; Enabled = 'Save' }
    @{ Name = 'They are on the widget'; Do = 'run'; Arg = { Save-Widget; $null = Wait-Node $script:counted }; Expect = '=Silence insights', '=Reminders'; Absent = '=Lotus' }
    @{ Name = 'One opens its page'; Do = 'tap'; Arg = 'Reminders'; Expect = '=Add a reminder' }
    @{ Name = 'Back leads to Home'; Do = 'back'; Expect = '=Calm breathing and Om' }
    @{ Name = 'The last count opens too'; Do = 'run'; Arg = { Exit-App; Invoke-Taps $script:counted }; Expect = '=1', '=Add one' }
    @{ Name = 'Sections below them'; Do = 'run'; Arg = { Open-WidgetSettings; Set-WidgetTicks "Home's shortcuts", 'Lotus', 'Sankalpa'; Save-Widget; $null = Wait-Node $script:counted }; Expect = '=Reminders', '=Lotus', '=Sankalpa' }
    @{ Name = 'A section opens'; Do = 'tap'; Arg = 'Lotus'; Expect = '=Lotus pond' }

    # The widget follows Home
    @{ Name = 'Edit shortcuts'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Edit shortcuts' }; Expect = '=On Home · 3 of 5' }
    @{ Name = 'Take one away'; Do = 'tap'; Arg = 'Last count'; Expect = '=On Home · 2 of 5'; Absent = '=Last count' }
    @{ Name = 'It leaves the widget'; Do = 'run'; Arg = { Exit-App }; Expect = '=Reminders', '=Silence insights'; Absent = '=Last count' }
    @{ Name = 'The count left it as well'; Do = 'run'; Arg = { $null = Wait-For 'the count to leave the widget' { -not (Find-Node @(Get-Nodes) $script:counted) } } }

    # A section that one of Home's shortcuts opens
    @{ Name = "The section's page on Home"; Do = 'run'; Arg = { Restart-App; Invoke-Path 'More', 'Edit shortcuts'; Add-Shortcut 'Lotus pond' 'Lotus pond' } }
    @{ Name = 'It is not there twice'; Do = 'run'; Arg = { Exit-App; $null = Wait-For 'the shortcut to replace its section' { $nodes = @(Get-WidgetNodes); (Find-Node $nodes 'Lotus pond') -and (Find-Node $nodes 'Sankalpa') -and -not (Find-Node $nodes 'Lotus') } } }
    @{ Name = "The widget's page says so"; Do = 'run'; Arg = { Open-WidgetSettings }; Expect = "=Already in Home's shortcuts"; Checked = 'Lotus' }
    @{ Name = "Not without Home's shortcuts"; Do = 'switch'; Arg = "Home's shortcuts", $false; Absent = "Already in Home's shortcuts"; Checked = 'Lotus' }
    # A backup keeps the widget's buttons. The steps up to the restore change them, and last also Home's shortcuts.
    @{ Name = 'Back up'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'More', 'Back up and restore'; Save-BackupFile }; Expect = '=Backup saved.' }

    @{ Name = 'Only sections'; Do = 'run'; Arg = { Open-WidgetSettings; Set-WidgetTicks 'Lotus', 'Sankalpa'; Save-Widget; $null = Wait-For 'only the sections on the widget' { $nodes = @(Get-WidgetNodes); ((Test-WidgetRow 'Sankalpa' 'Lotus' $nodes) -or (Test-WidgetColumn 'Sankalpa' 'Lotus' $nodes)) -and -not (Find-Node $nodes 'Reminders') -and -not (Find-Node $nodes 'Silence insights') } } }
    @{ Name = 'Drag one to the front'; Do = 'run'; Arg = { Open-WidgetSettings; Move-ByDragging 'Lotus' 'Sankalpa'; Save-Widget; $null = Wait-For 'their new order' { (Test-WidgetRow 'Lotus' 'Sankalpa') -or (Test-WidgetColumn 'Lotus' 'Sankalpa') } } }

    @{ Name = "Home's shortcuts between them"; Do = 'run'; Arg = { Open-WidgetSettings; Set-WidgetTicks "Home's shortcuts", 'Breathe', 'Sankalpa'; Save-Widget; $null = Wait-For 'them between the two sections' { $labels = @(Get-WidgetLabels); $labels.Count -gt 3 -and $labels[0] -ceq 'Sankalpa' -and $labels[-1] -ceq 'Breathe' } } }
    @{ Name = 'The page keeps that place'; Do = 'run'; Arg = { Open-WidgetSettings; $null = Wait-For 'the same order' { (Test-OrderRows 'Sankalpa' "Home's shortcuts") -and (Test-OrderRows "Home's shortcuts" 'Breathe') } } }
    @{ Name = 'Drag them to the end'; Do = 'run'; Arg = { Move-ByDragging "Home's shortcuts" 'Breathe'; Save-Widget; $null = Wait-For 'the sections before them' { $labels = @(Get-WidgetLabels); $labels.Count -gt 3 -and $labels[0] -ceq 'Sankalpa' -and $labels[1] -ceq 'Breathe' } } }
    @{ Name = 'Only the two again'; Do = 'run'; Arg = { Open-WidgetSettings; Set-WidgetTicks 'Lotus', 'Sankalpa'; Move-ByDragging 'Lotus' 'Sankalpa'; Save-Widget; $null = Wait-For 'their order' { (Test-WidgetRow 'Lotus' 'Sankalpa') -or (Test-WidgetColumn 'Lotus' 'Sankalpa') } } }

    # Another size: one cell has room for the two only above each other, two cells beside each other
    @{ Name = 'Made small: one column'; Do = 'run'; Arg = { $frame = Get-WidgetFrame; Move-WidgetEdge 'Y2' ($frame.Y1 + 100); Move-WidgetEdge 'X2' ($frame.X1 + 100); $null = Wait-For 'one column' { Test-WidgetColumn 'Lotus' 'Sankalpa' } } }
    @{ Name = 'Made wider: one row'; Do = 'run'; Arg = { $frame = Get-WidgetFrame; Move-WidgetEdge 'X2' ($frame.X2 + ($frame.X2 - $frame.X1) * 1.2); $null = Wait-For 'one row' { Test-WidgetRow 'Lotus' 'Sankalpa' } } }
    @{ Name = 'They open their page there'; Do = 'run'; Arg = { Invoke-Tap (Find-Node @(Get-WidgetNodes) 'Sankalpa') }; Expect = '=Sankalpa'; Absent = '=Lotus' }
    @{ Name = 'Back to its old size'; Do = 'run'; Arg = { Exit-App; Restore-WidgetSize } }

    # Back to the buttons in the backup
    @{ Name = 'Another order on Home'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'More', 'Edit shortcuts'; Move-ByDragging 'Reminders' 'Silence insights'; Restart-App; $null = Wait-For 'their new order' { Test-ShortcutOrder 'Reminders' 'Silence insights' } } }
    @{ Name = 'Pick the backup'; Do = 'run'; Arg = { Invoke-Taps 'More', 'Back up and restore'; Open-BackupFile }; Expect = '=Replace everything?' }
    @{ Name = 'Restore it'; Do = 'tap'; Arg = 'Replace'; Expect = '=Backup restored.' }
    @{ Name = 'The buttons are back'; Do = 'run'; Arg = { Exit-App; $null = Wait-For "Home's shortcuts and the section on the widget" { $nodes = @(Get-WidgetNodes); (Find-Node $nodes 'Silence insights') -and (Find-Node $nodes 'Reminders') -and (Find-Node $nodes 'Lotus pond') -and (Find-Node $nodes 'Sankalpa') -and -not (Find-Node $nodes 'Lotus') } } }
    @{ Name = 'So is the order of the sections'; Do = 'run'; Arg = { Open-WidgetSettings; Invoke-Action @{ Do = 'switch'; Arg = "Home's shortcuts", $false }; $null = Wait-For 'Sankalpa above Lotus' { Test-OrderRows 'Sankalpa' 'Lotus' } } }
    @{ Name = "And that of Home's shortcuts"; Do = 'run'; Arg = { Restart-App; $null = Wait-For 'their old order' { (Test-ShortcutOrder 'Silence insights' 'Reminders') -and (Test-ShortcutOrder 'Reminders' 'Lotus pond') } } }
    @{ Name = 'Clean up: delete the count'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Japa'; Remove-Count $script:counted }; Expect = "Deleted $lq" }
)

# Part Shortcuts: Home's shortcuts.

$shortcuts = @(
    $start
    @{ Name = 'The first shortcuts'; Do = 'run'; Arg = { $null = Wait-For 'their order' { Test-ShortcutOrder 'Silence insights' 'Reminders' } } }
    @{ Name = 'Touch and hold one'; Do = 'run'; Arg = { Invoke-LongPress 'Reminders' }; Expect = '=Shortcuts', '=On Home · 3 of 5', '=Add', '=Japa · 1 chosen', '=Sankalpa · none chosen'; Checked = 'Reminders'; Absent = '=Add a reminder', '=All counts', 'Remove one', '↑', '↓', '=≡', '▸', '▾' }
    @{ Name = 'Open a group'; Do = 'run'; Arg = { Switch-ShortcutGroup 'Japa' }; Expect = '=All counts'; Unchecked = 'All counts' }
    @{ Name = 'Close it again'; Do = 'run'; Arg = { Switch-ShortcutGroup 'Japa' }; Expect = '=Japa · 1 chosen'; Absent = '=All counts' }
    @{ Name = 'Drag it up'; Do = 'run'; Arg = { Move-ByDragging 'Reminders' 'Silence insights' } }
    @{ Name = 'Add a fourth'; Do = 'run'; Arg = { Add-Shortcut 'Japa' 'All counts' }; Expect = '=Japa · 2 chosen' }
    @{ Name = 'Add a fifth'; Do = 'run'; Arg = { Add-Shortcut 'Breathe' 'Om chant' }; Expect = '=Remove one to add another.' }
    @{ Name = 'No more than five'; Do = 'none'; Unchecked = 'Even breath'; Disabled = 'Even breath' }
    @{ Name = 'All five are chosen'; Do = 'run'; Arg = { Show-ChosenShortcuts }; Expect = '=On Home · 5 of 5' }
    @{ Name = 'Tap a tick: it goes'; Do = 'run'; Arg = { Invoke-Tap (Wait-For 'its row' { Find-OrderRow 'Last count' }); $null = Wait-For 'it to leave the order' { -not (Find-OrderRow 'Last count') } }; Expect = '=On Home · 4 of 5'; Absent = 'Remove one' }
    @{ Name = 'Back at the end'; Do = 'run'; Arg = { Switch-ShortcutGroup 'Breathe'; Show-ChosenShortcuts; Invoke-Tap (Find-ShortcutBelow "shortcut 'Last count'" { Find-ShortcutChoice 'Last count' }); Show-ChosenShortcuts; $null = Wait-For 'it to be last' { Test-OrderRows 'Om chant' 'Last count' } }; Expect = '=On Home · 5 of 5' }
    @{ Name = 'On Home in that order'; Do = 'run'; Arg = { Invoke-Path '<'; $null = Wait-For 'their order' { (Test-ShortcutOrder 'Reminders' 'Silence insights') -and (Test-ShortcutOrder 'Silence insights' 'All counts') -and (Test-ShortcutOrder 'All counts' 'Om chant') } } }
    @{ Name = 'Drag the last one to the top'; Do = 'run'; Arg = { Invoke-LongPress 'Om chant'; Move-ByDragging 'Om chant' 'Reminders' } }
    @{ Name = 'Drag one down'; Do = 'run'; Arg = { Move-ByDragging 'Reminders' 'Silence insights' } }
    @{ Name = 'They stay after a restart'; Do = 'run'; Arg = { Restart-App; $null = Wait-For 'the order they were dragged to' { (Test-ShortcutOrder 'Om chant' 'Silence insights') -and (Test-ShortcutOrder 'Silence insights' 'Reminders') -and (Test-ShortcutOrder 'Reminders' 'All counts') } } }
    @{ Name = 'One opens its page'; Do = 'tap'; Arg = 'Om chant'; Checked = 'Om chant'; Enabled = 'Start' }
    @{ Name = 'Clean up: usual rhythm'; Do = 'tap'; Arg = 'Even breath'; Checked = 'Even breath' }
    @{ Name = 'Hide them in Settings'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Settings'; Invoke-Action @{ Do = 'switch'; Arg = 'Shortcuts on Home', $false } }; Unchecked = 'Shortcuts on Home' }
    @{ Name = 'Home is without them'; Do = 'run'; Arg = { Restart-App }; Expect = '=Japa'; Absent = '=All counts', '=Om chant' }
    @{ Name = 'Show them again'; Do = 'run'; Arg = { Invoke-Taps 'More', 'Settings'; Invoke-Action @{ Do = 'switch'; Arg = 'Shortcuts on Home', $true } }; Checked = 'Shortcuts on Home' }
    @{ Name = 'The choice was kept'; Do = 'run'; Arg = { Restart-App }; Expect = '=All counts', '=Om chant' }
    @{ Name = 'Take three away'; Do = 'run'; Arg = { Invoke-LongPress 'Om chant'; foreach ($name in 'Om chant', 'All counts', 'Last count') { Invoke-Tap (Wait-For "'$name' in the order" { Find-OrderRow $name }); $null = Wait-For "'$name' to leave the order" { -not (Find-OrderRow $name) } } }; Expect = '=On Home · 2 of 5' }
    @{ Name = 'Add Deleted counts'; Do = 'run'; Arg = { Add-Shortcut 'Japa' 'Deleted counts'; Show-ChosenShortcuts }; Expect = '=On Home · 3 of 5' }
    @{ Name = 'Add Breathe'; Do = 'run'; Arg = { Restart-App; Invoke-LongPress 'Deleted counts'; Add-Shortcut 'Breathe' 'Breathe'; Show-ChosenShortcuts }; Expect = '=On Home · 4 of 5' }
    @{ Name = 'Add Clean up data'; Do = 'run'; Arg = { Restart-App; Invoke-LongPress 'Deleted counts'; Add-Shortcut 'More' 'Clean up data'; Show-ChosenShortcuts }; Expect = '=On Home · 5 of 5' }
    @{ Name = 'All three on Home'; Do = 'run'; Arg = { Restart-App; $null = Wait-For 'their order' { (Test-ShortcutOrder 'Deleted counts' 'Breathe') -and (Test-ShortcutOrder 'Breathe' 'Clean up data') } } }
    @{ Name = 'Deleted counts opens'; Do = 'tap'; Arg = 'Deleted counts'; Expect = '=No deleted counts.' }
    @{ Name = 'Back leads to Home'; Do = 'back'; Expect = '=Calm breathing and Om' }
    @{ Name = 'Clean up data opens'; Do = 'tap'; Arg = 'Clean up data'; Expect = '=Back up first'; Unchecked = 'Everything' }
    # The shortcut is above the tile of the same name, so it is the one that is tapped.
    @{ Name = 'Breathe opens'; Do = 'run'; Arg = { Restart-App; $null = Wait-Node 'Deleted counts'; Invoke-Taps 'Breathe', 'Box breath' }; Checked = 'Box breath' }
    @{ Name = 'It keeps the last rhythm'; Do = 'run'; Arg = { Restart-App; $null = Wait-Node 'Deleted counts'; Invoke-Taps 'Breathe' }; Checked = 'Box breath'; Enabled = 'Start' }
)

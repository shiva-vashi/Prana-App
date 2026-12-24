# Part Shortcuts: Home's shortcuts.

$shortcuts = @(
    $start
    @{ Name = 'The first shortcuts'; Do = 'run'; Arg = { $null = Wait-For 'their order' { Test-ShortcutOrder 'Silence insights' 'Reminders' } } }
    @{ Name = 'Touch and hold one'; Do = 'run'; Arg = { Invoke-LongPress 'Reminders' }; Expect = '=Shortcuts', '=On Home, in this order', '=Move Reminders up', '=Japa · 1 chosen', '=Sankalpa · none chosen'; Absent = '=Add a reminder', '=All counts', '↑', '↓', '=≡', '▸', '▾' }
    @{ Name = 'Open a group'; Do = 'run'; Arg = { Switch-ShortcutGroup 'Japa' }; Expect = '=All counts'; Unchecked = 'All counts' }
    @{ Name = 'Close it again'; Do = 'run'; Arg = { Switch-ShortcutGroup 'Japa' }; Expect = '=Japa · 1 chosen'; Absent = '=All counts' }
    @{ Name = 'Move it up'; Do = 'tap'; Arg = 'Move Reminders up' }
    @{ Name = 'Add a fourth'; Do = 'run'; Arg = { Add-Shortcut 'Japa' 'All counts' }; Expect = '=Japa · 2 chosen' }
    @{ Name = 'Add a fifth'; Do = 'run'; Arg = { Add-Shortcut 'Breathe' 'Om chant' } }
    @{ Name = 'No more than five'; Do = 'none'; Unchecked = 'Even breath'; Disabled = 'Even breath' }
    @{ Name = 'On Home in that order'; Do = 'run'; Arg = { Invoke-Path '<'; $null = Wait-For 'their order' { (Test-ShortcutOrder 'Reminders' 'Silence insights') -and (Test-ShortcutOrder 'Silence insights' 'All counts') -and (Test-ShortcutOrder 'All counts' 'Om chant') } } }
    @{ Name = 'Drag the last one to the top'; Do = 'run'; Arg = { Invoke-LongPress 'Om chant'; Move-ByDragging 'Om chant' 'Last count' } }
    @{ Name = 'Drag one down'; Do = 'run'; Arg = { Move-ByDragging 'Reminders' 'Silence insights' } }
    @{ Name = 'They stay after a restart'; Do = 'run'; Arg = { Restart-App; $null = Wait-For 'the order they were dragged to' { (Test-ShortcutOrder 'Om chant' 'Silence insights') -and (Test-ShortcutOrder 'Silence insights' 'Reminders') -and (Test-ShortcutOrder 'Reminders' 'All counts') } } }
    @{ Name = 'One opens its page'; Do = 'tap'; Arg = 'Om chant'; Checked = 'Om chant'; Enabled = 'Start' }
    @{ Name = 'Clean up: usual rhythm'; Do = 'tap'; Arg = 'Even breath'; Checked = 'Even breath' }
    @{ Name = 'Hide them in Settings'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Settings'; Invoke-Action @{ Do = 'switch'; Arg = 'Shortcuts on Home', $false } }; Unchecked = 'Shortcuts on Home' }
    @{ Name = 'Home is without them'; Do = 'run'; Arg = { Restart-App }; Expect = '=Japa'; Absent = '=All counts', '=Om chant' }
    @{ Name = 'Show them again'; Do = 'run'; Arg = { Invoke-Taps 'More', 'Settings'; Invoke-Action @{ Do = 'switch'; Arg = 'Shortcuts on Home', $true } }; Checked = 'Shortcuts on Home' }
    @{ Name = 'The choice was kept'; Do = 'run'; Arg = { Restart-App }; Expect = '=All counts', '=Om chant' }
)

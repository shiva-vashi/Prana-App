# Part Breathe: the breathing and Om timer.

function Get-TimeLeft { (Get-Nodes | Where-Object { $_.Text -match '^\d+:\d\d left$' } | Select-Object -First 1).Text }

function Test-BreathStandsStill {
    $before = Wait-For 'the time left' { Get-TimeLeft }
    Start-Sleep -Seconds 2
    $after = Wait-For 'the time left' { Get-TimeLeft }
    if ($after -cne $before) { throw "the time went on while paused: $before, then $after" }
}

$minutesError = 'Enter a number from 0.1 to 60.'
$boxError = 'Enter a number from 2 to 20.'
$breathe = @(
    $start
    @{ Name = 'Breathe'; Do = 'tap'; Arg = 'Breathe'; Expect = '=Box breath', '=Om chant', '=5 min', '=10 min', 'If you feel dizzy'; Absent = $signs }
    # The page remembers the last choices, so an earlier run may have left others.
    @{ Name = 'Even breath'; Do = 'tap'; Arg = 'Even breath'; Checked = 'Even breath' }
    @{ Name = '3 minutes'; Do = 'tap'; Arg = '3 min'; Checked = '3 min'; Enabled = 'Start' }
    @{ Name = 'Own length'; Do = 'fill'; Arg = 'Minutes', '7'; Expect = '=7'; Unchecked = '3 min', '5 min', '10 min'; Enabled = 'Start'; Absent = $minutesError }
    @{ Name = 'No minutes'; Do = 'fill'; Arg = 'Minutes', '0'; Expect = "=$minutesError"; Disabled = 'Start' }
    @{ Name = 'Too many minutes'; Do = 'fill'; Arg = 'Minutes', '61'; Expect = "=$minutesError"; Disabled = 'Start' }
    @{ Name = 'Shortest length'; Do = 'fill'; Arg = 'Minutes', '0.1'; Expect = '=0.1'; Enabled = 'Start'; Absent = $minutesError }
    @{ Name = '5 minutes'; Do = 'tap'; Arg = '5 min'; Expect = '=5'; Checked = '5 min'; Enabled = 'Start'; Absent = $minutesError }
    @{ Name = 'Animations on'; Do = 'run'; Arg = { Set-Animations $true } }
    @{ Name = 'Om chant'; Do = 'tap'; Arg = 'Om chant'; Expect = '=Seconds for the whole Om', '=7 s', '=35 s'; Checked = 'Om chant'; Unchecked = 'Even breath' }
    @{ Name = '14 seconds'; Do = 'tap'; Arg = '14 s'; Expect = 'A for 2, U for 4, M for 8, rest for 4'; Checked = '14 s' }
    @{ Name = '21 seconds'; Do = 'tap'; Arg = '21 s'; Expect = 'A for 3, U for 6, M for 12'; Checked = '21 s'; Unchecked = '14 s' }
    @{ Name = 'Leave Breathe'; Do = 'back'; Expect = '=Breathe', '=Japa' }
    @{ Name = 'Choices are remembered'; Do = 'tap'; Arg = 'Breathe'; Checked = 'Om chant', '21 s', '5 min' }
    @{ Name = 'Chant A'; Do = 'tap'; Arg = 'Start'; Expect = '=A' }
    @{ Name = 'Chant U'; Do = 'none'; Expect = '=U' }
    @{ Name = 'Chant M'; Do = 'none'; Expect = '=M' }
    @{ Name = 'Rest'; Do = 'none'; Expect = '=Rest'; Timeout = 15 }
    @{ Name = 'Stop chanting'; Do = 'tap'; Arg = 'Stop'; Expect = '=Start' }
    @{ Name = 'Box breath'; Do = 'tap'; Arg = 'Box breath'; Expect = '=Seconds for each side'; Checked = 'Box breath' }
    @{ Name = 'Too many seconds'; Do = 'fill'; Arg = 'Seconds for each side', '21'; Expect = "=$boxError"; Disabled = 'Start' }
    @{ Name = 'Own seconds'; Do = 'fill'; Arg = 'Seconds for each side', '6'; Expect = 'In for 6, hold for 6'; Enabled = 'Start'; Absent = $boxError }
    @{ Name = 'Box in'; Do = 'tap'; Arg = 'Start'; Expect = '=Breathe in', ' left' }
    @{ Name = 'Box hold'; Do = 'none'; Expect = '=Hold' }
    @{ Name = 'Stop the box'; Do = 'tap'; Arg = 'Stop'; Expect = '=Start' }
    @{ Name = 'Even breath again'; Do = 'tap'; Arg = 'Even breath'; Checked = 'Even breath' }
    @{ Name = 'Half a minute'; Do = 'fill'; Arg = 'Minutes', '0.5'; Expect = '=0.5'; Enabled = 'Start' }
    @{ Name = 'Start'; Do = 'tap'; Arg = 'Start'; Expect = '=Breathe in', ' left', '=Pause', '=Stop' }
    @{ Name = 'Then out'; Do = 'none'; Expect = '=Breathe out' }
    @{ Name = 'Screen is kept on'; Do = 'run'; Arg = { $null = Wait-For 'the app to keep the screen on' { Test-ScreenKeptOn } } }
    @{ Name = 'Pause'; Do = 'tap'; Arg = 'Pause'; Expect = '=Paused', '=Resume' }
    @{ Name = 'Time stands still'; Do = 'run'; Arg = { Test-BreathStandsStill }; Expect = '=Paused' }
    @{ Name = 'Resume'; Do = 'tap'; Arg = 'Resume'; Expect = '=Pause'; Absent = '=Paused' }
    @{ Name = 'Leave the app'; Do = 'run'; Arg = { Exit-App }; Absent = ' left' }
    @{ Name = 'Come back to a pause'; Do = 'run'; Arg = { Open-App }; Expect = '=Paused', '=Resume' }
    @{ Name = 'It ends by itself'; Do = 'tap'; Arg = 'Resume'; Expect = '=Session complete', '=Done'; Timeout = 90 }
    @{ Name = 'Done'; Do = 'tap'; Arg = 'Done'; Expect = '=Start' }
    @{ Name = 'Back to 3 minutes'; Do = 'tap'; Arg = '3 min'; Checked = '3 min' }
    @{ Name = 'Animations off'; Do = 'run'; Arg = { Set-Animations $false } }

    # A backup keeps the choices and Home's shortcut to the last count
    @{ Name = 'Choices to back up'; Do = 'run'; Arg = { Invoke-Taps 'Box breath', '10 min' }; Expect = '=6'; Checked = 'Box breath', '10 min' }
    @{ Name = 'Count to go on with'; Do = 'run'; Arg = { Invoke-Path '<'; Add-CountedCount; $null = Wait-Node $script:counted }; Expect = '=Silence insights' }
    @{ Name = 'Back up'; Do = 'run'; Arg = { Invoke-Taps 'More', 'Back up and restore'; Save-BackupFile }; Expect = '=Backup saved.' }
    @{ Name = 'Other choices'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Breathe', 'Even breath', '3 min' }; Checked = 'Even breath', '3 min' }
    @{ Name = 'Delete the count'; Do = 'run'; Arg = { Invoke-Path '<', 'Japa'; Remove-Count $script:counted }; Expect = "Deleted $lq" }
    @{ Name = 'Nothing to go on with'; Do = 'back'; Expect = '=Breathe', '=Last count' }
    @{ Name = 'Pick the backup'; Do = 'run'; Arg = { Invoke-Taps 'More', 'Back up and restore'; Open-BackupFile }; Expect = '=Replace everything?' }
    @{ Name = 'Restore it'; Do = 'tap'; Arg = 'Replace'; Expect = '=Backup restored.' }
    @{ Name = 'The shortcut is back'; Do = 'run'; Arg = { Restart-App; $null = Wait-Node $script:counted }; Expect = '=Silence insights'; Absent = '=Last count' }
    @{ Name = 'The choices are back'; Do = 'tap'; Arg = 'Breathe'; Expect = '=6'; Checked = 'Box breath', '10 min' }
    @{ Name = 'Clean up: usual choices'; Do = 'run'; Arg = { Invoke-Taps 'Even breath', '3 min' }; Checked = 'Even breath', '3 min' }
    @{ Name = 'Shortcut opens the count'; Do = 'run'; Arg = { Invoke-Path '<', $script:counted }; Expect = '=1', '=Add one' }
    @{ Name = 'Clean up: delete the count'; Do = 'run'; Arg = { Invoke-Path '<', 'Japa'; Remove-Count $script:counted }; Expect = "Deleted $lq" }
)

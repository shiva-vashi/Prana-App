# Part Silence: timed silence.

$thoughts = 'How many thoughts?'
$attempts = 'How many times did you try to regain calm?'
$sat = 'quiet smoke'
$bellTitle = 'Your silence is complete'

function Test-Vibrating { (Adb shell dumpsys vibrator_manager | Out-String) -match 'CurrentVibration:\s+Vibration:\s+status = running' }

# Pulls down the notifications and taps the bell's, which must also stop the vibration long before its minute is over.
function Invoke-BellTap {
    $null = Wait-For 'the bell to vibrate' { Test-Vibrating } -Seconds 40
    Adb shell cmd statusbar expand-notifications
    Invoke-SystemTap $bellTitle
    $null = Wait-For 'the vibration to stop' { -not (Test-Vibrating) }
}

$silence = @(
    $start
    $allow
    @{ Name = 'Silence'; Do = 'tap'; Arg = 'Silence'; Expect = '=Length', '=Insights'; Absent = '=How was it?' }
    @{ Name = 'No minutes'; Do = 'fill'; Arg = 'Minutes (0.5 is 30 seconds)', '0'; Expect = '=Enter a number from 0.1 to 180.'; Disabled = 'Start' }
    @{ Name = '5 minutes'; Do = 'tap'; Arg = '5 min'; Expect = '=5'; Checked = '5 min'; Enabled = 'Start' }
    @{ Name = 'Start'; Do = 'tap'; Arg = 'Start'; Expect = '=Time left', '=End early' }
    @{ Name = 'Screen is kept on'; Do = 'run'; Arg = { $null = Wait-For 'the app to keep the screen on' { Test-ScreenKeptOn } } }
    @{ Name = 'A tap counts a thought'; Do = 'tap'; Arg = 'Count a thought'; Expect = '=Thoughts: 1' }
    @{ Name = 'End early asks how it was'; Do = 'tap'; Arg = 'End early'; Expect = '=How was it?', 'You sat for', 'Thoughts came at', '=1', '=0'; Enabled = "One less: $thoughts"; Disabled = "One less: $attempts"; Absent = '=−', '=+' }
    @{ Name = 'Two more thoughts'; Do = 'run'; Arg = { Invoke-Taps "One more: $thoughts"; $null = Wait-Node '2'; Invoke-Taps "One more: $thoughts" }; Expect = '=3' }
    @{ Name = 'One less'; Do = 'tap'; Arg = "One less: $thoughts"; Expect = '=2'; Absent = '=3' }
    @{ Name = 'One attempt'; Do = 'tap'; Arg = "One more: $attempts"; Expect = '=2', '=1'; Enabled = "One less: $attempts" }
    @{ Name = 'Note'; Do = 'fill'; Arg = 'Note (optional)', $sat; Expect = "=$sat" }
    @{ Name = 'The form outlasts the app'; Do = 'run'; Arg = { Restore-KilledApp }; Expect = '=How was it?', '=2', '=1', "=$sat"; Timeout = 60 }
    @{ Name = 'Save it'; Do = 'tap'; Arg = 'Save'; Expect = '=Length', '=Start'; Absent = '=How was it?' }
    @{ Name = 'The next sitting'; Do = 'run'; Arg = { Invoke-Taps 'Start', 'End early' }; Expect = '=How was it?', '=0'; Disabled = "One less: $thoughts", "One less: $attempts"; Absent = '=2', "=$sat" }
    @{ Name = 'Discard asks first'; Do = 'tap'; Arg = 'Discard session'; Expect = '=Discard this session?', '=Cancel' }
    @{ Name = 'Discard it'; Do = 'tap'; Arg = 'Discard'; Expect = '=Length', '=Start'; Absent = '=How was it?' }
    @{ Name = 'Insights have the saved one'; Do = 'run'; Arg = { Invoke-Taps 'Insights'; $null = Find-ShortcutBelow 'saved sitting' { Find-Node @(Get-Nodes) $sat } }; Expect = "=$sat", '=Thoughts: 2 · Attempts: 1' }
    @{ Name = 'Open it'; Do = 'tap'; Arg = $sat; Expect = '=Edit session', '=2', '=1', '=Delete' }
    @{ Name = 'Clean up: delete it'; Do = 'run'; Arg = { Confirm-Tap 'Delete' 'Delete this session?' }; Absent = "=$sat", '=Edit session' }
    @{ Name = 'Back to Home'; Do = 'run'; Arg = { Invoke-Path '<', '<' }; Expect = '=Calm breathing and Om' }
    @{ Name = 'A sitting of 12 seconds'; Do = 'run'; Arg = { Invoke-Taps 'Silence'; Invoke-Action @{ Do = 'fill'; Arg = 'Minutes (0.5 is 30 seconds)', '0.2' }; Invoke-Taps 'Start' }; Expect = '=Time left' }
    @{ Name = 'It goes on without its page'; Do = 'back'; Expect = '=Calm breathing and Om' }
    @{ Name = "Tapping the bell's notification stops it and asks how it was"; Do = 'run'; Arg = { Exit-App; Invoke-BellTap }; Expect = '=How was it?'; Timeout = 30 }
    @{ Name = 'Clean up: discard it'; Do = 'run'; Arg = { Invoke-Taps 'Discard session', 'Discard' }; Expect = '=Length', '=Start' }
)

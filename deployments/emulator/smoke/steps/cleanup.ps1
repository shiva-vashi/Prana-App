# Part Cleanup: Japa insights, restoring a deleted count, and Clean up data, on the test data in smoke/backups.

# Scrolls down to it if it isn't on the screen.
function Invoke-TapBelow([string]$label) { Invoke-Tap (Find-ShortcutBelow "'$label'" { Find-Node @(Get-Nodes) $label }) }
function Open-Cleanup { Restart-App; Invoke-Taps 'More'; Invoke-TapBelow 'Clean up data' }

$cleanup = @(
    $start
    @{ Name = 'Restore the test data'; Do = 'run'; Arg = { Restore-TrackedBackup 'test-data' }; Expect = '=Backup restored.' }
    @{ Name = 'Insights of all japa'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Japa', 'Japa insights' }; Expect = '=Total', '=878', '=Longest streak', '=Daily progress' }
    @{ Name = 'The deleted count'; Do = 'run'; Arg = { Invoke-TapBelow 'Deleted counts (1)' }; Expect = '=Test Deleted', '27', '=Restore' }
    @{ Name = 'Restore it'; Do = 'tap'; Arg = 'Restore'; Expect = '=No deleted counts.', "${lq}Test Deleted$rq is back in your list" }
    @{ Name = 'Insights keep their total'; Do = 'back'; Expect = '=878'; Absent = 'Deleted counts (' }
    @{ Name = 'It is in the list again'; Do = 'back'; Expect = '=Test Deleted', '=Test Family' }

    @{ Name = 'Clean up data'; Do = 'run'; Arg = { Open-Cleanup }; Expect = '=Back up first'; Unchecked = 'Everything', 'Counts and groups' }
    @{ Name = 'Nothing ticked, nothing to erase'; Do = 'run'; Arg = { $null = Find-ShortcutBelow 'Erase' { Find-Node @(Get-Nodes) 'Erase…' } }; Disabled = 'Erase…' }
    @{ Name = 'Tick only Silence'; Do = 'tap'; Arg = 'Silence'; Checked = 'Silence'; Unchecked = 'Sankalpas'; Enabled = 'Erase…' }
    @{ Name = 'It asks first'; Do = 'tap'; Arg = 'Erase…'; Expect = '=Erase this for good?', 'Silence (', '=Cancel'; Absent = 'Sankalpas (' }
    @{ Name = 'Erase it'; Do = 'tap'; Arg = 'Erase'; Expect = '=Erased.', '=0 silences'; Unchecked = 'Silence' }
    @{ Name = 'No sittings'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Silence insights' }; Expect = 'after your first saved session' }
    @{ Name = 'The counts are still there'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Japa' }; Expect = '=Test Deleted', '=Test Family' }

    @{ Name = 'Tick everything'; Do = 'run'; Arg = { Open-Cleanup; Invoke-Taps 'Everything' }; Checked = 'Everything', 'Counts and groups' }
    @{ Name = 'Erase it all'; Do = 'run'; Arg = { Invoke-TapBelow 'Erase…'; Invoke-Taps 'Erase' }; Expect = '=Erased.' }
    @{ Name = 'Home has the first shortcuts'; Do = 'run'; Arg = { Restart-App }; Expect = '=Last count', '=Silence insights', '=Reminders'; Absent = '=Test Hanuman', '=Test Weekly' }
    @{ Name = 'No counts or groups'; Do = 'tap'; Arg = 'Japa'; Expect = 'No counts yet'; Absent = '=Test Family' }
    @{ Name = 'No japa in the insights'; Do = 'tap'; Arg = 'Japa insights'; Absent = '=878', 'Deleted counts (' }
)

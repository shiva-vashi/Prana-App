# Part Backups: the backup files in smoke/backups. One has test data of every kind, the other clears it all again.

$backups = @(
    $start
    @{ Name = 'Restore the test data'; Do = 'run'; Arg = { Restore-TrackedBackup 'test-data' }; Expect = '=Backup restored.' }
    @{ Name = 'Its shortcuts are on Home'; Do = 'run'; Arg = { Restart-App }; Expect = '=Test Hanuman', '=Test Weekly', '=Silence insights' }
    @{ Name = 'Its group'; Do = 'tap'; Arg = 'Japa'; Expect = '=Test Family', '270 / 1,000 japa', '=Completed (1)' }
    @{ Name = "The group's counts"; Do = 'tap'; Arg = 'Test Family'; Expect = '=Test Gayatri', '=Test Hanuman' }
    @{ Name = 'Its sankalpas'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'Sankalpas' }; Expect = '=Test Weekly', '=Test Verses' }
    @{ Name = 'Its past sankalpa'; Do = 'tap'; Arg = 'History'; Expect = '=Test Kept' }
    @{ Name = 'Its sitting'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Silence insights'; $null = Find-ShortcutBelow 'restored sitting' { Find-Node @(Get-Nodes) 'Test sitting' } }; Expect = '=Test sitting' }
    @{ Name = 'Its breathing'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Breathe' }; Checked = 'Box breath', '5 min' }

    @{ Name = 'Restore the empty file'; Do = 'run'; Arg = { Restore-TrackedBackup 'empty' }; Expect = '=Backup restored.' }
    @{ Name = 'Home has the first shortcuts'; Do = 'run'; Arg = { Restart-App }; Expect = '=Last count', '=Silence insights', '=Reminders'; Absent = '=Test Hanuman', '=Test Weekly' }
    @{ Name = 'No counts or groups'; Do = 'tap'; Arg = 'Japa'; Expect = 'No counts yet'; Absent = '=Test Family', 'Completed (' }
    @{ Name = 'No sankalpas'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa' }; Expect = 'A sankalpa is a vow'; Absent = '=History' }
    @{ Name = 'No sittings'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Silence insights' }; Expect = 'after your first saved session' }
    @{ Name = 'The first breathing'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Breathe' }; Checked = 'Even breath', '3 min' }
)

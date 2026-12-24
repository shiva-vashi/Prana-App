# Part Settings: the Settings page.

$settingsPage = @(
    $start
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Settings', '=Reminders' }
    @{ Name = 'Settings page'; Do = 'tap'; Arg = 'Settings'; Expect = '=View', '=Haptics', '=Theme', '=Reminders', '=Back up and restore'; Absent = '=Save' }
    @{ Name = 'Click sound off'; Do = 'switch'; Arg = 'Click sound', $false; Unchecked = 'Click sound' }
    @{ Name = 'Night theme'; Do = 'tap'; Arg = 'Night'; Checked = 'Night'; Unchecked = 'Phone setting' }
    @{ Name = 'Start the app again'; Do = 'run'; Arg = { Restart-App }; Expect = '=Japa' }
    @{ Name = 'Open Japa'; Do = 'tap'; Arg = 'Japa'; Expect = '=Add' }
    @{ Name = 'Its settings show the same'; Do = 'tap'; Arg = 'Settings'; Expect = '=Save'; Checked = 'Night'; Unchecked = 'Click sound', 'Phone setting' }
    @{ Name = 'Cancel'; Do = 'tap'; Arg = 'Cancel'; Expect = '=Add'; Absent = '=Theme' }
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Settings' }
    @{ Name = 'Settings page again'; Do = 'tap'; Arg = 'Settings'; Checked = 'Night'; Unchecked = 'Click sound' }
    @{ Name = 'Click sound on'; Do = 'switch'; Arg = 'Click sound', $true; Checked = 'Click sound' }
    @{ Name = 'Theme of the phone'; Do = 'tap'; Arg = 'Phone setting'; Checked = 'Phone setting'; Unchecked = 'Night' }
    @{ Name = 'Link to Reminders'; Do = 'tap'; Arg = 'Reminders'; Expect = 'a little late' }
    @{ Name = 'Back to Settings'; Do = 'back'; Expect = '=Click sound' }
    @{ Name = 'Link to the backup'; Do = 'tap'; Arg = 'Back up and restore'; Expect = '=Back up to a file' }
    @{ Name = 'Back to Settings'; Do = 'back'; Expect = '=Click sound' }
)

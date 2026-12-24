# Part Links: a group from a shared link, and what it shows once its target is reached.

$linked = 'SmokeLink'
$links = @(
    $start
    @{ Name = 'A count'; Do = 'run'; Arg = { Invoke-Taps 'Japa'; New-Count $count }; Expect = "=$count" }
    @{ Name = 'A link asks first'; Do = 'run'; Arg = { Open-ClosedAppByLink "prana://group?n=$linked&t=100&d=2099-12-31" }; Expect = "=Add group $lq$linked$rq`?", '=Target: 100 japa', '=Add' ; Timeout = 60 }
    @{ Name = 'Cancel it'; Do = 'tap'; Arg = 'Cancel'; Expect = "=$count"; Absent = "=$linked" }
    @{ Name = 'Reopen the app from Recents'; Do = 'run'; Arg = { Open-FromRecents }; Expect = '=Calm breathing and Om'; Timeout = 60 }
    @{ Name = "It doesn't ask again"; Do = 'tap'; Arg = 'Japa'; Expect = "=$count"; Absent = 'Add group' }
    @{ Name = 'The link once more, with a full stop'; Do = 'run'; Arg = { Open-ClosedAppByLink "prana://group?n=$linked&t=100&d=2099-12-31." }; Expect = '=Target: 100 japa'; Timeout = 60 }
    @{ Name = 'Add the group'; Do = 'tap'; Arg = 'Add'; Expect = "=$linked", '0 / 100 japa', 'days left' }
    @{ Name = '53 japa'; Do = 'run'; Arg = { Set-Japa $count 53 }; Expect = '53 · Started' }
    @{ Name = 'Put the count in the group'; Do = 'run'; Arg = { Invoke-Action @{ Do = 'menuFor'; Arg = $count, 'More options' }; Invoke-Taps 'Groups…'; $null = Wait-Node "Groups for $lq$count$rq"; Invoke-Taps $linked, 'Save' }; Expect = '=53 / 100 japa' }
    @{ Name = 'Insights say 53%'; Do = 'run'; Arg = { Invoke-Action @{ Do = 'menuFor'; Arg = $linked, 'Group options' }; Invoke-Taps 'Insights' }; Expect = '53% done · 47 to go' }
    @{ Name = 'Reach the target'; Do = 'run'; Arg = { Invoke-Path '<', $linked; Set-Japa $count 100 -From 53; Invoke-Path '<' }; Expect = '=Completed (1)' }
    @{ Name = "It doesn't say how early"; Do = 'tap'; Arg = 'Completed (1)'; Expect = "=$linked", "=$([char]0x2713) Goal completed" }
    @{ Name = 'A goal for the count'; Do = 'run'; Arg = { Invoke-Taps $linked; Invoke-Action @{ Do = 'menuFor'; Arg = $count, 'More options' }; Invoke-Taps 'Settings'; Invoke-Action @{ Do = 'type'; Arg = 'Goal (empty = none)', '101' }; Invoke-Taps 'Save' }; Expect = '100 / 101' }
    @{ Name = 'Reach it from the group'; Do = 'run'; Arg = { Invoke-Taps $count, 'Add one' }; Expect = '=101', 'Goal reached'; Absent = 'this count is locked' }
    @{ Name = "Back on the group's page it is completed"; Do = 'back'; Expect = '=Active (0)', '=Completed (1)' }
    @{ Name = 'It is locked'; Do = 'run'; Arg = { Invoke-Taps 'Completed (1)', $count }; Expect = 'this count is locked' }
)

# What the steps of more than one part use.

$count = 'Smoke Count'
$count2 = 'Smoke Two'
$group = 'Smoke Group'
# Controls have drawn icons, so that screen readers say only their names and never one of these characters.
$signs = '←', '📊', '↺', '=⚙', '=≡', '⋮', '✕', '📿', '🌸', '⇅', '▸', '▾', '⏰', '💾'
$lq = [char]0x201C; $rq = [char]0x201D   # the snackbar's curly quotes

# Every part starts with an empty app, whatever the one before it left.
$start = @{ Name = 'Start on Home'; Do = 'run'; Arg = { Clear-AppData; Restart-App }; Expect = '=Japa', '=Sankalpa', '=Breathe', '=Lotus', '=More'; Absent = $signs }
$allow = @{ Name = 'Allow notifications'; Do = 'run'; Arg = { Adb shell pm grant $pkg $notifications } }

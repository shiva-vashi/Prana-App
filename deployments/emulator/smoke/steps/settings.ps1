# Part Settings: the Settings page.

# The screen reader gives no colours, so this looks for one ('#0040DD') in a screenshot. A tap's ripple can still cover it.
function Test-ColorOnScreen([string]$color) {
    Add-Type -AssemblyName System.Drawing
    $wanted = [System.Drawing.ColorTranslator]::FromHtml($color).ToArgb()
    $file = Join-Path $outDir 'color.png'
    New-Item -ItemType Directory -Force $outDir | Out-Null
    $null = Wait-For "the colour $color" {
        Adb shell screencap -p /sdcard/prana-smoke.png
        Adb pull /sdcard/prana-smoke.png $file *> $null
        $shot = [System.Drawing.Bitmap]::new($file)
        try {
            for ($y = 0; $y -lt $shot.Height; $y += 4) {
                for ($x = 0; $x -lt $shot.Width; $x += 4) { if ($shot.GetPixel($x, $y).ToArgb() -eq $wanted) { return $true } }
            }
        } finally { $shot.Dispose() }
        $false
    }
}

$settingsPage = @(
    $start
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Settings', '=Reminders' }
    @{ Name = 'Settings page'; Do = 'tap'; Arg = 'Settings'; Expect = '=View', '=Haptics', '=Theme', '=Reminders', '=Back up and restore'; Absent = '=Save' }
    @{ Name = 'Click sound off'; Do = 'switch'; Arg = 'Click sound', $false; Unchecked = 'Click sound' }
    @{ Name = 'Light theme'; Do = 'tap'; Arg = 'Light'; Checked = 'Light'; Unchecked = 'Phone setting', 'Night' }
    @{ Name = 'Grey page, white cards, green switches'; Do = 'run'; Arg = { '#F2F2F7', '#FFFFFF', '#34C759' | ForEach-Object { Test-ColorOnScreen $_ } } }
    @{ Name = 'Night theme'; Do = 'tap'; Arg = 'Night'; Checked = 'Night'; Unchecked = 'Phone setting' }
    @{ Name = 'Black page, dark cards'; Do = 'run'; Arg = { '#000000', '#1C1C1E', '#34C759' | ForEach-Object { Test-ColorOnScreen $_ } } }
    @{ Name = 'Start the app again'; Do = 'run'; Arg = { Restart-App }; Expect = '=Japa' }
    @{ Name = 'Open Japa'; Do = 'tap'; Arg = 'Japa'; Expect = '=Add' }
    @{ Name = 'Its settings show the same'; Do = 'tap'; Arg = 'Settings'; Expect = '=Save'; Checked = 'Night'; Unchecked = 'Click sound', 'Phone setting' }
    @{ Name = 'Cancel'; Do = 'tap'; Arg = 'Cancel'; Expect = '=Add'; Absent = '=Theme' }
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Settings' }
    @{ Name = 'Settings page again'; Do = 'tap'; Arg = 'Settings'; Checked = 'Night'; Unchecked = 'Click sound' }
    @{ Name = 'Click sound on'; Do = 'switch'; Arg = 'Click sound', $true; Checked = 'Click sound' }
    @{ Name = 'Theme of the phone'; Do = 'tap'; Arg = 'Phone setting'; Checked = 'Phone setting'; Unchecked = 'Night' }
    @{ Name = 'Link to Reminders'; Do = 'tap'; Arg = 'Reminders'; Expect = 'Get a gentle reminder' }
    @{ Name = 'Back to Settings'; Do = 'back'; Expect = '=Click sound' }
    @{ Name = 'Link to the backup'; Do = 'tap'; Arg = 'Back up and restore'; Expect = '=Back up to a file' }
    @{ Name = 'Back to Settings'; Do = 'back'; Expect = '=Click sound' }
)

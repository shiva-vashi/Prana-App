# Part Lotus: the pond.

function Get-PondJapa {
    $node = Wait-For "the pond's total" {
        Get-Nodes | Where-Object { $_.Text -match '^[\d,]+ japa$' } | Select-Object -First 1
    }
    [long]($node.Text -replace '\D')
}

# Earlier steps can have grown the pond, so compare with what there was before.
function Test-PondJapa([long]$expected) {
    $null = Wait-For "$expected japa in the pond" { (Get-PondJapa) -eq $expected }
}

# From the summary and back to it.
function Set-PondJapa([long]$total) {
    Invoke-Taps 'Edit total'
    Invoke-Action @{ Do = 'type'; Arg = 'Japa in the pond', "$total" }
    Invoke-Taps 'Save'
    Test-PondJapa $total
}

$lotus = @(
    $start
    @{ Name = 'A count'; Do = 'run'; Arg = { Invoke-Taps 'Japa'; New-Count $count }; Expect = "=$count" }
    @{ Name = 'Lotus pond'; Do = 'run'; Arg = { Invoke-Path '<', 'Lotus'; $script:pond = Get-PondJapa }; Expect = '=Lotus pond', 'A pond with lotuses in four colours', 'Next red flower: ', '=Touch the water, or tap a colour to see only its flowers.' }
    @{ Name = 'Only the red ones'; Do = 'tap'; Arg = '^Red, flowers'; Expect = '=All flowers', '=Red', 'japa to go', '1 flower = 108 japa', 'Next flower: '; Absent = 'Next red flower: ' }
    @{ Name = 'All of them again'; Do = 'tap'; Arg = 'All flowers'; Expect = 'Next red flower: '; Absent = '=All flowers' }
    @{ Name = 'The whole pond'; Do = 'tap'; Arg = 'Whole pond'; Expect = 'Next red flower: '; Absent = '=Whole pond' }
    @{ Name = 'A whole mala'; Do = 'run'; Arg = { Invoke-Path '<', 'Japa'; Set-Japa $count 108 }; Expect = '108 · Started' }
    @{ Name = 'Grows the pond'; Do = 'run'; Arg = { $script:pond += 108; Invoke-Path '<', 'Lotus'; Test-PondJapa $script:pond } }
    @{ Name = 'A correction to 0'; Do = 'run'; Arg = { Invoke-Path '<', 'Japa'; Set-Japa $count 0 -From 108 }; Expect = '0 · Started' }
    @{ Name = 'Takes it out of the pond'; Do = 'run'; Arg = { Invoke-Path '<', 'Lotus'; Test-PondJapa ($script:pond - 108) } }
    @{ Name = 'The mala again'; Do = 'run'; Arg = { Invoke-Path '<', 'Japa'; Set-Japa $count 108 }; Expect = '108 · Started' }
    @{ Name = 'Is back in the pond'; Do = 'run'; Arg = { Invoke-Path '<', 'Lotus'; Test-PondJapa $script:pond } }

    # The summary and its editable total
    @{ Name = 'Summary'; Do = 'tap'; Arg = '^Next red flower: '; Expect = '=Edit total', '=Violet', '=Blue', '=Yellow'; Absent = 'by you', 'Sahasrara', 'Consciousness' }
    @{ Name = '99 red flowers'; Do = 'run'; Arg = { Set-PondJapa 10692 }; Expect = '=10,692 japa', 'by you' }
    @{ Name = 'In the pond'; Do = 'back'; Expect = '=Red, flowers in bloom: 99', '=Yellow, flowers in bloom: 0', '=Next red flower: 108 japa to go' }
    @{ Name = 'The hundredth'; Do = 'run'; Arg = { Invoke-Taps '^Next red flower: '; Set-PondJapa 10800 }; Expect = '=1 in bloom (10,800 japa)' }
    @{ Name = 'A hundred become one'; Do = 'back'; Expect = '=Red cleared: its 100 flowers became a new one in Yellow.', '=Red, flowers in bloom: 0', '=Yellow, flowers in bloom: 1' }
    @{ Name = 'Told only once'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Lotus' }; Expect = '=10,800 japa'; Absent = 'Red cleared' }
    @{ Name = 'From the summary to a colour'; Do = 'run'; Arg = { Invoke-Taps '^Next red flower: ', 'Yellow' }; Expect = '=Lotus pond', '=All flowers', '=Yellow', '=Next flower: 10,800 japa to go', '=1 flower = 10,800 japa' }
    @{ Name = 'Back to the recorded japa'; Do = 'run'; Arg = { Invoke-Taps '^Next flower: ', 'Edit total', 'Use my recorded japa'; Test-PondJapa $script:pond }; Absent = 'by you' }
    @{ Name = 'Delete the count'; Do = 'run'; Arg = { Invoke-Path '<', '<', 'Japa'; Remove-Count $count }; Expect = "Deleted $lq$count$rq" }
    @{ Name = 'Its japa stays'; Do = 'run'; Arg = { Invoke-Path '<', 'Lotus'; Test-PondJapa $script:pond } }

    # The summary from its shortcut, without the pond behind it
    @{ Name = 'Its summary on Home'; Do = 'run'; Arg = { Invoke-Path '<'; Invoke-LongPress 'Reminders'; Add-Shortcut 'Lotus pond' 'Lotus summary'; Invoke-Path '<' }; Expect = '=Lotus summary', '=Calm breathing and Om' }
    @{ Name = 'The shortcut opens it'; Do = 'tap'; Arg = 'Lotus summary'; Expect = '=Edit total', '=Red' }
    @{ Name = 'A colour opens the pond'; Do = 'tap'; Arg = 'Red'; Expect = '=Lotus pond', '=All flowers', '=Red' }
    @{ Name = 'Back leads to Home'; Do = 'back'; Expect = '=Calm breathing and Om' }
)

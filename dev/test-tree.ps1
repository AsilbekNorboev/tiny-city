# Shakes the tree: when nobody is hungry, during a hunger event, and in ways that must not count (about a minute).
param([string]$Shot='tree')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); function Clear-Storm {}; function Clear-Hunger {}
$sw=[Diagnostics.Stopwatch]::StartNew(); adb -s emulator-5554 shell setprop log.tag.TinyCityHunger DEBUG; Restart-City; adb -s emulator-5554 shell setprop log.tag.TinyCityHunger INFO
$p=Get-Point -0.278 0.075 -0.055; function Show($name,$l,$want){ "$(if($l -like $want){'OK  '}else{'FAIL'}) ${name}: $l" }
Show 'pull one way' (Invoke-CityDrag eye_hand $p[0] $p[1] ($p[0]+200) $p[1]) 'Keep pinching and shake*'
Show 'shake, nobody hungry' (Invoke-CityShake controller $p[0] $p[1]) 'Nobody is hungry*'
Show 'small shake' (Invoke-CityShake eye_hand $p[0] $p[1] 30 6) 'Nobody is hungry*'
Add-Building HOUSE 0 0; Send-People 0 4 'lives in this house now*'; $log; Start-Sleep 1; Save-CityShot "$Shot-hungry"
$j=Start-Job { . ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); . ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\emu.ps1 -Raw))); Invoke-CityShake eye_hand $args[0] $args[1] 60 2 250 } -ArgumentList $p[0],$p[1]
Start-Sleep -Milliseconds 4300; Save-CityShot "$Shot-mid"; Show 'two turns, hungry' (Receive-Job $j -Wait -AutoRemoveJob) 'Fruit for*'; Save-CityShot "$Shot-some"
Show 'shake by controller' (Invoke-CityShake controller $p[0] $p[1]) 'Fruit for*'; Start-Sleep 2; Save-CityShot "$Shot-fed"
"crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines), $([int]$sw.Elapsed.TotalSeconds)s"

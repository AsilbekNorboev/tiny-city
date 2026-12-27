# Quick check (about 40 s): the tray can be pinched behind a storm, and a flick throws it.
param([string]$Shot='quick')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw)))
adb -s emulator-5554 shell setprop log.tag.TinyCityStorms DEBUG; Restart-City; adb -s emulator-5554 shell setprop log.tag.TinyCityStorms INFO
Add-Building HOUSE 0 1; Start-Sleep 6; Save-CityShot "$Shot-storm"
$m=Get-Point 0.32 0 0.32
foreach($i in 1,2,3){ $w=($i-2)*0.30; $p=Get-Point ([math]::Sin($w)*0.37) 0.055 (-[math]::Cos($w)*0.37); $l=Invoke-CityDrag eye_hand $p[0] $p[1] $m[0] $m[1]; "$(if($l -like 'Back to the tray*'){'OK  '}else{'FAIL'}) tray: $l" }
$c=Get-Point 0 0.29 0; $l=Invoke-CityDrag eye_hand $c[0] $c[1] ($c[0]+290) $c[1] 15 60; Save-CityShot "$Shot-cheer"
"$(if($l -like 'You threw*'){'OK  '}else{'FAIL'}) flick: $l"; "crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines)"

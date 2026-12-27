# Throws the storm again and again, coming from another person each time. Every third try is a slow move that must not count.
# -Slow makes every frame slow while the cloud is held, as when the device is busy.
param([int]$Seconds=60,[switch]$Slow)
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); function Clear-Storm {}; function Clear-Hunger {}
if($Slow){ adb -s emulator-5554 shell setprop log.tag.TinyCitySlow DEBUG }; adb -s emulator-5554 shell setprop log.tag.TinyCityStorms DEBUG; Restart-City
adb -s emulator-5554 shell setprop log.tag.TinyCitySlow INFO; adb -s emulator-5554 shell setprop log.tag.TinyCityStorms INFO
Add-Building HOUSE 0 1; Start-Sleep 6; $sw=[Diagnostics.Stopwatch]::StartNew(); $c=Get-Point 0 0.29 0; $n=0; $bad=0
while($sw.Elapsed.TotalSeconds -lt $Seconds){ $n++; $src=if($n%2){'eye_hand'}else{'controller'}; $a=Get-Person ($(if($n%2){0}else{9})); $null=Invoke-CityDrag $src $a[0] $a[1] ($a[0]+60) ($a[1]-60) 30 60
 $lazy=$n%3 -eq 0; if($lazy){ $l=Invoke-CityDrag $src $c[0] $c[1] ($c[0]+150) $c[1] 80 200; $want='The storm is still here*' } else { $l=Invoke-CityDrag $src $c[0] $c[1] ($c[0]+290) $c[1] 15 60; $want='You threw*' }
 $ok=$l -like $want; if(-not $ok){$bad++}; "$(if($ok){'OK  '}else{'FAIL'}) $src $(if($lazy){'slow move'}else{'throw'}): $l"; Start-Sleep -Milliseconds $(if($l -like 'You threw*'){4000}else{800}) }
"$n tries, $bad failed, crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines)"
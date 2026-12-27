. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw)))
# The property makes storms come every few seconds, for testing only. It is read when the app starts.
adb -s emulator-5554 shell setprop log.tag.TinyCityStorms DEBUG
$sw=[Diagnostics.Stopwatch]::StartNew(); Restart-City; adb -s emulator-5554 shell setprop log.tag.TinyCityStorms INFO
Add-Building HOUSE 0 1; $c=Get-Point 0 0.29 0; Start-Sleep 7; Save-CityShot 'r5-storm'
$stay='The storm is still here*'; $gone='You threw the storm away*'
$cases=@('slow right',150,0,80,200,$stay),@('stop first',290,0,15,500,$stay),@('fast right',290,0,15,60,$gone),@('fast left',-290,0,15,60,$gone),@('fast up',0,-250,15,60,$gone)
foreach($i in 1,2,3){ $w=($i-2)*0.30; $p=Get-Point ([math]::Sin($w)*0.37) 0.055 (-[math]::Cos($w)*0.37); $m=Get-Point 0.32 0 0.32; foreach($src in 'eye_hand','controller'){ $l=Invoke-CityDrag $src $p[0] $p[1] $m[0] $m[1]; "$(if($l -like 'Back to the tray*'){'OK  '}else{'FAIL'}) $src tray behind storm: $l" } }
foreach($src in 'eye_hand','controller'){ foreach($k in $cases){ $l=Invoke-CityDrag $src $c[0] $c[1] ($c[0]+$k[1]) ($c[1]+$k[2]) $k[3] $k[4]
 "$(if($l -like $k[5]){'OK  '}else{'FAIL'}) $src $($k[0]): $l"; if($l -like $gone){ if($k[0] -eq 'fast right' -and $src -eq 'eye_hand'){Save-CityShot 'r5-thrown'}; Start-Sleep 7 } else { Start-Sleep -Milliseconds 700 } } }
"crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines), $([int]$sw.Elapsed.TotalSeconds)s"

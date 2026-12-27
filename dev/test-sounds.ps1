# Checks that each action plays its own sound (about a minute). It proves playback, not how it sounds.
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw)))
$sw=[Diagnostics.Stopwatch]::StartNew(); adb -s emulator-5554 shell setprop log.tag.TinyCitySound DEBUG; adb -s emulator-5554 shell setprop log.tag.TinyCityStorms DEBUG
adb -s emulator-5554 logcat -c; Restart-City; adb -s emulator-5554 shell setprop log.tag.TinyCityStorms INFO
$j=Start-Job { . ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); adb -s emulator-5554 logcat -v time -T 1 -s TinyCitySound }
function Clear-Storm {}
$miss=Get-Point 0.32 0 0.32; $p=Get-Point 0 0.055 -0.37; Invoke-CityDrag eye_hand $p[0] $p[1] $miss[0] $miss[1]
Add-Building HOUSE 0 1; Start-Sleep 14; Invoke-CityDrag eye_hand $p[0] $p[1] $miss[0] $miss[1]; $c=Get-Point 0 0.29 0; Invoke-CityDrag eye_hand $c[0] $c[1] ($c[0]+290) $c[1] 15 60
$f=$p; & $Pico emulator input tap --source controller --hand right --x ([math]::Round($f[0]/1932,4)) --y ([math]::Round($f[1]/1930,4)) | Out-Null; Add-Building FARM -2 0; Send-People 0 4 'lives in this house now*'; Send-People 1 5 'works at the farm now*'; Start-Sleep 5
$o=@(Receive-Job $j); Stop-Job $j; Remove-Job $j -Force; $o | Where-Object { $_ -match 'TinyCitySound' } | ForEach-Object { $_ -replace '.*\): ','' }
foreach($cue in 'PICK','BACK','PLACE','STORM','THROWN','MOVE_IN','HIRED','DELIVERY'){ $h=@($o -match "$cue playing=true"); "$(if($h.Count){'OK  '}else{'FAIL'}) $cue heard $($h.Count) times" }
$i=0; $long=$false; foreach($line in $o){ if($line -match 'BACK playing'){ $i++; if($i -eq 2 -and $line -match 'rain=true'){$long=$true} } }; "$(if($long){'OK  '}else{'FAIL'}) rain still falling after more than 8 seconds"
adb -s emulator-5554 logcat -d -s TinyCityPlace | Where-Object { $_ -match 'took' } | ForEach-Object { $_ -replace '.*: ','' }
"crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines), $([int]$sw.Elapsed.TotalSeconds)s"; $log

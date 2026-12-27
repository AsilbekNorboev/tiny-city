# Win a full game, photograph the win, then start over with the star and fill a house on the new island.
$w=Start-Job { . ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); . ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\emu.ps1 -Raw)))
 adb -s emulator-5554 logcat -T 1 -s TinyCityStatus | ForEach-Object { if($_ -match 'did it'){ Start-Sleep -Milliseconds 300; Save-CityShot 'r10-confetti'; break } } }
$o=powershell -NoProfile -ExecutionPolicy Bypass -File C:\SpaceProgram\dev\play-game.ps1; $o | Out-File C:\SpaceProgram\evidence\tinycity\r9-full-game.txt -Encoding utf8
"ok: $(@($o -match '^OK').Count)"; $o | Where-Object { $_ -match '^FAIL|storm at|played|STOPPED|crash' }; $o | Where-Object { $_ -match 'did it' } | Select-Object -First 1
Stop-Job $w; Remove-Job $w -Force
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); function Clear-Storm {}
$sw=[Diagnostics.Stopwatch]::StartNew(); $p=Get-Point 0.37 0.09 0.02; "star: $(Invoke-CityDrag eye_hand $p[0] $p[1] $p[0] ($p[1]-260))"; Start-Sleep 2; Save-CityShot 'r10-second'
Add-Building HOUSE 0 0; Send-People 0 3,4 'lives in this house now*'; Add-Building FARM -2 0; Send-People 1 3 'works at the farm now*'; Save-CityShot 'r10-second-2'
$log; "crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines), second island $([int]$sw.Elapsed.TotalSeconds)s"

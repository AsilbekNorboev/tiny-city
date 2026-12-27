# Full game with the sound log kept from start to end, then one roof lift.
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw)))
adb -s emulator-5554 shell setprop log.tag.TinyCitySound DEBUG
$s=Start-Job { . ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); adb -s emulator-5554 logcat -v time -T 1 -s TinyCitySound TinyCityPlace }
$o=powershell -NoProfile -ExecutionPolicy Bypass -File C:\SpaceProgram\dev\play-game.ps1; $o | Out-File C:\SpaceProgram\evidence\tinycity\r8-full-game-2.txt -Encoding utf8
"ok: $(@($o -match '^OK').Count)"; $o | Where-Object { $_ -match '^FAIL|storm at|played|STOPPED|crash' }; $o | Where-Object { $_ -match 'did it' } | Select-Object -First 1
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); Start-Sleep 3
$p=Get-Point 0.128 0.065 0.02; $l=Invoke-CityDrag eye_hand $p[0] $p[1] $p[0] ($p[1]-200); "lift: $l"; Start-Sleep 10
$h=@(Receive-Job $s); Stop-Job $s; Remove-Job $s -Force; $h | Out-File C:\SpaceProgram\evidence\tinycity\r8-game-sounds.txt -Encoding utf8
foreach($c in 'WIN','ROOF_UP','ROOF_DOWN','THROWN','DELIVERY'){ "$(if(@($h -match "$c playing=true").Count){'OK  '}else{'FAIL'}) $c $(@($h -match "$c started=true").Count) times" }
"replayed while still playing: $(@($h -match 'again=true').Count), failed to start: $(@($h -match 'started=false').Count), not loaded: $(@($h -match 'did not load').Count)"
$h | Where-Object { $_ -match ' took ' } | ForEach-Object { $_ -replace '.*\): ','' }
adb -s emulator-5554 shell setprop log.tag.TinyCitySound INFO

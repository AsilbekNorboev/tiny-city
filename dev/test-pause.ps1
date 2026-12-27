# Leaves the game for another app just before a storm is due, comes back, and prints what happened when.
param([string]$Shot='pause')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); function Clear-Storm {}; function Clear-Hunger {}
$sw=[Diagnostics.Stopwatch]::StartNew(); adb -s emulator-5554 shell setprop log.tag.TinyCityStorms DEBUG; Restart-City; adb -s emulator-5554 shell setprop log.tag.TinyCityStorms INFO
$id="$(adb -s emulator-5554 shell pidof com.example.tinycity)"
Add-Building HOUSE 0 0; $log | Select-Object -Last 1
"left   $(adb -s emulator-5554 shell date +%T)"; adb -s emulator-5554 shell am start -n com.example.spaceprogramhello/.platform.LaunchActivity | Out-Null; Start-Sleep 4
"state  $((adb -s emulator-5554 shell dumpsys activity activities | Select-String 'tinycity.*(RESUMED|PAUSED|STOPPED)|state=\w+' | Select-Object -First 4 | ForEach-Object { $_.Line.Trim() }) -join ' | ')"
Save-CityShot "$Shot-away"; Start-Sleep 6
"back   $(adb -s emulator-5554 shell date +%T)"; adb -s emulator-5554 shell am force-stop com.example.spaceprogramhello; adb -s emulator-5554 shell am start -n com.example.tinycity/.platform.LaunchActivity | Out-Null; Start-Sleep 8
"same process: $($id -eq "$(adb -s emulator-5554 shell pidof com.example.tinycity)")"; Save-CityShot "$Shot-back"
adb -s emulator-5554 logcat -d | Where-Object { $_ -match 'TinyCity[A-Za-z]*\s*: ' } | Select-Object -Last 14 | ForEach-Object { $_.Substring(6,[math]::Min(170,$_.Length-6)) }; "$([int]$sw.Elapsed.TotalSeconds)s"

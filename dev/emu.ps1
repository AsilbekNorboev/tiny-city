# Emulator test helpers. Screen points are pixels in the 1932 x 1930 screenshot view.
$script:Pico='C:\SpaceProgram\npm-prefix\pico-cli.cmd'; $script:Ev='C:\SpaceProgram\evidence\tinycity'
# The game rarely fails to start (see PROGRESS.md). Keep the evidence, say so, and try once more.
function Restart-City { adb -s emulator-5554 install -r $(if($env:CITY_APK){$env:CITY_APK}else{'C:\SpaceProgram\projects\TinyCity\app\build\outputs\apk\debug\app-debug.apk'}) | Select-Object -Last 1
 foreach($try in 1,2){ adb -s emulator-5554 shell am force-stop com.example.tinycity; adb -s emulator-5554 logcat -c; $up=[Diagnostics.Stopwatch]::StartNew(); $seen=$false
  adb -s emulator-5554 shell am start -n com.example.tinycity/.platform.LaunchActivity | Out-Null
  while($up.Elapsed.TotalSeconds -lt 12){ if(adb -s emulator-5554 logcat -d -s TinyCityPlace | Where-Object { $_ -match 'island' }){$seen=$true;break}; Start-Sleep -Milliseconds 400 }
  if($seen){ Start-Sleep -Milliseconds ([math]::Max(800,7000-$up.ElapsedMilliseconds)); return }
  $f="$Ev\start-fail-$(Get-Date -Format MMdd-HHmmss).txt"; adb -s emulator-5554 logcat -d | Out-File $f -Encoding utf8; "START FAILED (try $try), log in $f" } }
# Taps the start first, so the simulated pointer has settled before the drag, as real eyes would.
function Invoke-CityDrag([string]$Source,[double]$X0,[double]$Y0,[double]$X1,[double]$Y1,[int]$StepMs=50,[int]$HoldAfter=200){
 $f="$Ev\m.json"; $x=[math]::Round($X0/1932,4); $y=[math]::Round($Y0/1930,4)
 & $Pico emulator input tap --source $Source --hand right --x $x --y $y --format json 2>$null | Out-Null
 $pts=foreach($n in 0..10){@{x=[math]::Round(($X0+($X1-$X0)*$n/10)/1932,4);y=[math]::Round(($Y0+($Y1-$Y0)*$n/10)/1930,4);atMs=$n*$StepMs}}
 [IO.File]::WriteAllText($f,($pts|ConvertTo-Json -Compress)); adb -s emulator-5554 logcat -c
 & $Pico emulator input drag $f --source $Source --hand right --hold-before-ms 200 --hold-after-ms $HoldAfter --format json 2>$null | Out-Null; Start-Sleep -Milliseconds 300
 (adb -s emulator-5554 logcat -d -s TinyCity | Where-Object { $_ -match 'TinyCity\s*:' } | ForEach-Object { $_ -replace '.*TinyCity\s*: ','' } | Select-Object -Last 1) }
# Shakes from side to side around one point. Returns what the game said on letting go.
function Invoke-CityShake([string]$Source,[double]$X,[double]$Y,[double]$Wide=60,[int]$Turns=5,[int]$StepMs=60){
 $f="$Ev\m.json"; & $Pico emulator input tap --source $Source --hand right --x ([math]::Round($X/1932,4)) --y ([math]::Round($Y/1930,4)) --format json 2>$null | Out-Null
 $xs=@(0); foreach($t in 0..$Turns){ $s=if($t%2){-1}else{1}; $xs+=0; $xs+=($s*$Wide) }; $n=0
 $pts=foreach($d in $xs){ @{x=[math]::Round(($X+$d)/1932,4);y=[math]::Round($Y/1930,4);atMs=($n++)*$StepMs} }
 [IO.File]::WriteAllText($f,($pts|ConvertTo-Json -Compress)); adb -s emulator-5554 logcat -c
 & $Pico emulator input drag $f --source $Source --hand right --hold-before-ms 200 --hold-after-ms 200 --format json 2>$null | Out-Null; Start-Sleep -Milliseconds 300
 (adb -s emulator-5554 logcat -d -s TinyCity | Where-Object { $_ -match 'TinyCity\s*:' } | ForEach-Object { $_ -replace '.*TinyCity\s*: ','' } | Select-Object -Last 1) }
function Save-CityShot([string]$Name){ Remove-Item "$Ev\$Name.png" -ErrorAction SilentlyContinue; & $Pico capture screenshot --device emulator-5554 --out "$Ev\$Name.png" 2>$null | Out-Null }

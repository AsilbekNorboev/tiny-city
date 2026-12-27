# Reinstalls and starts the game and PICO's own starter app in turn. A start is good only if PICO's client library finishes loading ("SpatialClient: Create").
param([int]$Times=60)
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); $d='C:\SpaceProgram\evidence\tinycity'; $sw=[Diagnostics.Stopwatch]::StartNew()
$apps=[ordered]@{ game=@('com.example.tinycity','C:\SpaceProgram\dev\apk\TinyCity-release-testkey.apk'); starter=@('com.example.spaceprogramhello','C:\SpaceProgram\projects\SpaceProgramHello\app\build\outputs\apk\debug\app-debug.apk') }
$bad=@{game=0;starter=0}; $n=@{game=0;starter=0}
foreach($i in 1..$Times){ foreach($a in $apps.Keys){ $pkg=$apps[$a][0]
 foreach($x in $apps.Values){ adb -s emulator-5554 shell am force-stop $x[0] }
 $r="$(adb -s emulator-5554 install -r $apps[$a][1])"; if($r -notmatch 'Success'){ "$i $a INSTALL FAILED $r"; continue }
 adb -s emulator-5554 logcat -c; $one=[Diagnostics.Stopwatch]::StartNew(); $n[$a]++; $ok=$false
 adb -s emulator-5554 shell am start -n "$pkg/.platform.LaunchActivity" | Out-Null
 while($one.Elapsed.TotalSeconds -lt 12){ if(adb -s emulator-5554 logcat -d -s SpatialClient | Where-Object { $_ -match 'SpatialClient: Create' }){$ok=$true;break}; Start-Sleep -Milliseconds 300 }
 if(-not $ok -and (adb -s emulator-5554 logcat -d | Where-Object { $_ -match 'SpatialClient: Create' })){ $ok=$true }
 if($ok){ Start-Sleep -Milliseconds 700 } else { $bad[$a]++; $id="$(adb -s emulator-5554 shell pidof $pkg)".Trim(); $rss=if($id){ "$(adb -s emulator-5554 shell cat /proc/$id/status | Select-String 'VmRSS')" }else{'not running'}
  $f="$d\start-fail-$a-$(Get-Date -Format HHmmss).txt"; adb -s emulator-5554 logcat -d | Out-File $f -Encoding utf8; "$i $a FAILED, $rss, $f" } }
 if($i%15 -eq 0){ "after $i rounds: game $($bad.game) of $($n.game), starter $($bad.starter) of $($n.starter), $([int]$sw.Elapsed.TotalSeconds)s" } }
foreach($x in $apps.Values){ adb -s emulator-5554 shell am force-stop $x[0] }
"DONE failed starts: game $($bad.game) of $($n.game), PICO starter app $($bad.starter) of $($n.starter), $([int]$sw.Elapsed.TotalSeconds)s"

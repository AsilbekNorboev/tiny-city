# Installs and starts the game again and again, and keeps the log of any start that fails. -Tag sets a test switch on every second start.
param([int]$Times=10,[string]$Tag='',[string]$Apk='C:\SpaceProgram\projects\TinyCity\app\build\outputs\apk\debug\app-debug.apk',[switch]$NoInstall)
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); $d='C:\SpaceProgram\evidence\tinycity'; $bad=0; $sw=[Diagnostics.Stopwatch]::StartNew()
foreach($i in 1..$Times){ $on=$Tag -and ($i%2 -eq 0); if($Tag){ adb -s emulator-5554 shell setprop log.tag.$Tag $(if($on){'DEBUG'}else{'INFO'}) }
 if($NoInstall){ adb -s emulator-5554 shell am force-stop com.example.tinycity }else{ adb -s emulator-5554 install -r $Apk | Out-Null; adb -s emulator-5554 shell am force-stop com.example.tinycity }
 adb -s emulator-5554 logcat -c; $one=[Diagnostics.Stopwatch]::StartNew(); adb -s emulator-5554 shell am start -n com.example.tinycity/.platform.LaunchActivity | Out-Null; $ok=$false
 while($one.Elapsed.TotalSeconds -lt 11){ if(adb -s emulator-5554 logcat -d -s TinyCityPlace | Where-Object { $_ -match 'island' }){$ok=$true;break}; Start-Sleep -Milliseconds 300 }
 if(-not $ok){ $bad++; $f="$d\start-fail-$(Get-Date -Format HHmmss).txt"; adb -s emulator-5554 logcat -d | Out-File $f -Encoding utf8; $rss=adb -s emulator-5554 shell "cat /proc/`$(pidof com.example.tinycity)/status 2>/dev/null | grep VmRSS"; adb -s emulator-5554 shell am force-stop com.example.tinycity }
 "$i switch=$([bool]$on) $(if($ok){'ok'}else{"FAILED $rss -> $f"}) $([math]::Round($one.Elapsed.TotalSeconds,1))s" }
if($Tag){ adb -s emulator-5554 shell setprop log.tag.$Tag INFO }; "failed $bad of $Times, $([int]$sw.Elapsed.TotalSeconds)s"

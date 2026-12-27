# Starts a new island in the middle of the night. The new one must be in daylight before anything is built on it.
param([string]$Shot='nightstar')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); function Clear-Storm {}; function Clear-Hunger {}
$flags='TinyCityStar','TinyCityNight'; foreach($f in $flags){ adb -s emulator-5554 shell setprop log.tag.$f DEBUG }; Restart-City; foreach($f in $flags){ adb -s emulator-5554 shell setprop log.tag.$f INFO }
$p=Get-Point 0.37 0.09 0.02; Add-Building HOUSE 0 0; Send-People 0 4,6 'live*in this house now*'
$left=24-$first.Elapsed.TotalSeconds; if($left -gt 0){ Start-Sleep -Milliseconds ($left*1000) }; Save-CityShot "$Shot-1"
"star: $(Invoke-CityDrag 'eye_hand' $p[0] $p[1] $p[0] ($p[1]-260))"; Start-Sleep 2; Save-CityShot "$Shot-2"; $log
adb -s emulator-5554 logcat -d -s TinyCityLesson | Where-Object { $_ -match 'day=' } | ForEach-Object { $_.Substring(6) }; "crash $(@(adb -s emulator-5554 logcat -d -b crash | Where-Object { $_ -match 'FATAL|Fatal' }).Count)"
Add-Type -AssemblyName System.Drawing; $all=New-Object Drawing.Bitmap 1600,620; $gr=[Drawing.Graphics]::FromImage($all); foreach($k in 0,1){ $i=[Drawing.Image]::FromFile("C:\SpaceProgram\evidence\tinycity\$Shot-$($k+1).png"); $w=$i.Width; $gr.DrawImage($i,(New-Object Drawing.Rectangle (800*$k),0,800,620),(New-Object Drawing.Rectangle ([int]($w*0.05)),0,([int]($w*0.9)),([int]($w*0.6975))),'Pixel'); $i.Dispose() }; $gr.Dispose(); $all.Save("C:\SpaceProgram\evidence\tinycity\$Shot-sheet.png")

# Plays into the first night: homes without electricity stay dark, then the power station lights the windows. Ends at sunrise.
param([string]$Shot='night')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); function Clear-Storm {}; function Clear-Hunger {}
$sw=[Diagnostics.Stopwatch]::StartNew(); adb -s emulator-5554 shell setprop log.tag.TinyCityNight DEBUG; Restart-City; adb -s emulator-5554 shell setprop log.tag.TinyCityNight INFO
Add-Building HOUSE 0 0; Save-CityShot "$Shot-dusk"; "dusk shot at $($first.Elapsed.TotalSeconds)s"; Send-People 0 4,6 'live*in this house now*'; Save-CityShot "$Shot-dark"; "dark shot at $($first.Elapsed.TotalSeconds)s"
Add-Building POWER 2 -1; Send-People 1 0 'work* at the power station now*'; Start-Sleep 2; Save-CityShot "$Shot-lit"; "lit shot at $($first.Elapsed.TotalSeconds)s"
$log; $left=47-$first.Elapsed.TotalSeconds; if($left -gt 0){ Start-Sleep -Milliseconds ($left*1000) }; Save-CityShot "$Shot-morning"
adb -s emulator-5554 logcat -d -s TinyCityLesson | Where-Object { $_ -match "day=" } | ForEach-Object { $_.Substring(6) }; "crash $(@(adb -s emulator-5554 logcat -d -b crash | Where-Object { $_ -match 'FATAL|Fatal' }).Count), $([int]$sw.Elapsed.TotalSeconds)s"
Add-Type -AssemblyName System.Drawing; $all=New-Object Drawing.Bitmap 1600,1240; $gr=[Drawing.Graphics]::FromImage($all); $k=0
foreach($n in 'dusk','dark','lit','morning'){ $p="C:\SpaceProgram\evidence\tinycity\$Shot-$n.png"; if(Test-Path $p){ $i=[Drawing.Image]::FromFile($p); $w=$i.Width; $gr.DrawImage($i,(New-Object Drawing.Rectangle (800*($k%2)),(620*[math]::Floor($k/2)),800,620),(New-Object Drawing.Rectangle ([int]($w*0.05)),0,([int]($w*0.9)),([int]($w*0.6975))),'Pixel'); $i.Dispose() }; $k++ }
$gr.Dispose(); $all.Save("C:\SpaceProgram\evidence\tinycity\$Shot-sheet.png")

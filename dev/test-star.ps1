# Starts over three times, with a full house and a storm around (about a minute). No win needed.
param([string]$Shot='star')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw)))
function Clear-Storm {}
$sw=[Diagnostics.Stopwatch]::StartNew(); $flags='TinyCityStar','TinyCityStorms'; foreach($f in $flags){ adb -s emulator-5554 shell setprop log.tag.$f DEBUG }; Restart-City; foreach($f in $flags){ adb -s emulator-5554 shell setprop log.tag.$f INFO }
$p=Get-Point 0.37 0.09 0.02; $live='lives in this house now*'
function Test-Lift($name,$up,$want){ $l=Invoke-CityDrag $(if($up -gt 100){'eye_hand'}else{'controller'}) $p[0] $p[1] $p[0] ($p[1]-$up); "$(if($l -like $want){'OK  '}else{'FAIL'}) ${name}: $l" }
Add-Building HOUSE 0 0; Send-People 0 3,4 $live; Save-CityShot "$Shot-1"
Test-Lift 'small lift' 60 'Lift the star higher*'; Start-Sleep 1
foreach($i in 1,2,3){ Test-Lift "new island $i" 260 'A new island!*'; Start-Sleep 1; adb -s emulator-5554 logcat -d -s TinyCityPlace | Where-Object { $_ -match 'took' } | ForEach-Object { $_ -replace '^.*: ','' }
 if($i -eq 1){ Save-CityShot "$Shot-2" }; $built=@(); $at=@{}; $homes=@{}; Add-Building HOUSE 0 0; if($i -lt 3){ Send-People 0 4 $live } }
Send-People 0 3,4 $live; Save-CityShot "$Shot-3"; $log | Where-Object { $_ -like 'FAIL*' }; "drags ok $(@($log | Where-Object { $_ -like 'OK*' }).Count)"
"crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines), alive $([bool](adb -s emulator-5554 shell pidof com.example.tinycity)), $([int]$sw.Elapsed.TotalSeconds)s"

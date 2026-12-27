# Follows submission\TESTING.md in order and says when each moment was seen. Uses $env:CITY_APK when set.
param([string]$Shot='judge')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw)))
Restart-City; $sw=[Diagnostics.Stopwatch]::StartNew(); $live='lives in this house now*'; $all='Cleo, Dov, Esme and Finn say hello!'
$g=Start-Job { . ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); adb -s emulator-5554 logcat -v time -T 1 -s TinyCityStatus }
function Seen($what){ "{0,4}s  {1}" -f [int]$sw.Elapsed.TotalSeconds,$what }
Add-Building HOUSE 0 0; Seen 'step 1: first house'
Send-People 0 2,4 $live; Seen 'step 2: house full'
Start-Sleep 5; $roof=Get-Point -0.012 0.065 0.02; $l=Invoke-CityDrag eye_hand $roof[0] $roof[1] $roof[0] ($roof[1]-200); Seen "step 3: $(if($l -eq $all){'OK'}else{'FAIL'}) roof: $l"
Add-Building FARM -2 0; Send-People 1 @(0) 'works at the farm now*'; Seen 'step 4: farm staffed'
Add-Building HOUSE 2 0; Send-People 2 6,8 $live; Add-Building HOUSE 0 -2; Send-People 3 @(0) $live
Add-Building SHOP 2 -2; Send-People 4 @(6) 'works at the shop now*'; Add-Building POWER -2 -2; Send-People 5 @(2) 'works at the power station now*'; Seen 'step 6: all built and staffed'
$won=$false; $lit=$false
while($sw.Elapsed.TotalSeconds -lt 240){ $last="$(@(Receive-Job $g -Keep | Where-Object { $_ -match 'Happiness' })[-1])"
 if($last -match 'You did it'){ $won=$true; break }; Clear-Storm; Clear-Hunger; Start-Sleep -Milliseconds 700 }
Seen "step 8: won=$won"; Start-Sleep -Milliseconds 1500; Save-CityShot "$Shot-confetti"; $log | Where-Object { $_ -match 'storm at|shake at' }
$night=39; while($night+6 -lt $first.Elapsed.TotalSeconds){ $night+=70 }; $wait=$night+8-$first.Elapsed.TotalSeconds; if($wait -gt 0){ Start-Sleep -Milliseconds ([int]($wait*1000)) }
Save-CityShot "$Shot-night"; Seen 'step 9: picture of the night'
$s=Get-Point 0.37 0.09 0.02; $l=Invoke-CityDrag eye_hand $s[0] $s[1] $s[0] ($s[1]-250); Seen "step 10: $(if($l -like 'A new island!*'){'OK'}else{'FAIL'}) star: $l"
"moves $($log.Count), failed $(@($log|?{$_ -like 'FAIL*'}).Count)"; $log | Where-Object { $_ -like 'FAIL*' }; Stop-Job $g; Remove-Job $g -Force
"crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines)"
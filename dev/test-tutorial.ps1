# Plays the first minute as a newcomer who only follows the arrow. Where to pinch and drop comes from the arrow itself.
param([string]$Shot='tut')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw)))
function Read-Arrow { $l=@(adb -s emulator-5554 logcat -d -s TinyCityLesson | Where-Object { $_ -match 'TinyCityLesson\s*: ' })[-1] -replace '.*TinyCityLesson\s*: ',''; $w=$l -split ' '; [pscustomobject]@{text=$l;lesson=$w[0];kind=$w[1];x=$w[2];y=$w[3];z=$w[4]} }
$sw=[Diagnostics.Stopwatch]::StartNew(); adb -s emulator-5554 logcat -c; Restart-City; Save-CityShot "$Shot-1"
# Where the arrow points once the thing is held, checked against the log of each drag.
$drop=@{BUILD_HOUSE=@(0,0.025,0);MOVE_IN=@(0,0.05,0);BUILD_FARM=@(-0.14,0.025,0);HIRE=@(-0.14,0.05,0)}; $i=1; $first=$true
foreach($want in 'BUILD_HOUSE','MOVE_IN','BUILD_FARM','HIRE'){
 $a=Read-Arrow; "$(if($a.lesson -eq $want -and $a.kind -eq 'Grab'){'OK  '}else{'FAIL'}) arrow: $($a.text)"; if($a.kind -ne 'Grab'){break}
 $below=if($want -like 'BUILD*'){0.095}else{0.035}; $from=Get-Point $a.x ([double]$a.y-$below) $a.z; $from[1]=[math]::Min($from[1],1875); $d=$drop[$want]; $to=Get-Point $d[0] $d[1] $d[2]
 if($i -eq 1){ $j=Start-Job { . ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); . ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\emu.ps1 -Raw))); $q=$args; Invoke-CityDrag eye_hand $q[0] $q[1] $q[2] $q[3] 250 2000 } -ArgumentList $from[0],$from[1],$to[0],$to[1]
  foreach($w in 1..20){ if((Read-Arrow).kind -eq 'Place'){break}; Start-Sleep -Milliseconds 300 }; Start-Sleep -Milliseconds 1200; Save-CityShot "$Shot-held"; $l=Receive-Job $j -Wait -AutoRemoveJob }
 else { $l=Invoke-CityDrag $(if($i%2){'eye_hand'}else{'controller'}) $from[0] $from[1] $to[0] $to[1] 50 700 }
 $held=@(adb -s emulator-5554 logcat -d -s TinyCityLesson | Where-Object { $_ -match "$want (Place|DropOn)" })[0] -replace '.*: ',''
 "$(if($held){'OK  '}else{'FAIL'}) while held: $held"; "     game said: $l"; $i++; Start-Sleep 1; Save-CityShot "$Shot-$i" }
$a=Read-Arrow; "$(if($a.lesson -eq 'GOAL' -and $a.kind -eq 'null'){'OK  '}else{'FAIL'}) basics done: $($a.text), $([int]$sw.Elapsed.TotalSeconds)s"
foreach($w in 1..25){ $a=Read-Arrow; if($a.lesson -eq 'STORM'){break}; Start-Sleep 1 }; Start-Sleep 4; Save-CityShot "$Shot-storm"
"$(if($a.kind -eq 'Cloud'){'OK  '}else{'FAIL'}) storm: $($a.text)"
$c=Get-Point 0 0.29 0; $l=Invoke-CityDrag eye_hand $c[0] $c[1] ($c[0]+290) $c[1] 15 60; $a=Read-Arrow
"$(if($l -like 'You threw*' -and $a.kind -eq 'null'){'OK  '}else{'FAIL'}) thrown: $l / $($a.text)"
"crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines), $([int]$sw.Elapsed.TotalSeconds)s"

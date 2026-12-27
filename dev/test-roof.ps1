# Checks the lift-off roof: open, reach in, close, pull people out by their markers, move the house.
param([string]$Shot='roof')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw)))
$sw=[Diagnostics.Stopwatch]::StartNew(); Restart-City
Add-Building HOUSE 0 0; Send-People 0 2,3,4,5 'lives in this house now*'; Save-CityShot "$Shot-pop"; Start-Sleep 5; Save-CityShot "$Shot-closed"
function Try-Drag($name,$src,$from,$to,$want){ $l=Invoke-CityDrag $src $from[0] $from[1] $to[0] $to[1]; "$(if($l -like $want){'OK  '}else{'FAIL'}) $src ${name}: $l" }
$roof=Get-Point -0.012 0.065 0.02; $miss=Get-Point 0.2 0 0.12; $all='Cleo, Dov, Esme and Finn say hello!'
Try-Drag 'small lift' 'eye_hand' $roof @($roof[0],($roof[1]-35)) 'Lift the roof higher*'; Start-Sleep 1
Try-Drag 'lift' 'eye_hand' $roof @($roof[0],($roof[1]-200)) $all; Save-CityShot "$Shot-open"
Try-Drag 'reach in for Dov' 'eye_hand' (Get-Point 0.014 0.03 0.014) $miss 'Dov went back*'
# Esme stands behind Cleo on a step, so the face can be seen.
Try-Drag 'reach in for Esme' 'controller' (Get-Point -0.014 0.049 -0.014) $miss 'Esme went back*'
$l=Invoke-CityDrag eye_hand $roof[0] ($roof[1]-130) $roof[0] ($roof[1]-150); "$(if($l -eq $all){'OK  '}else{'FAIL'}) eye_hand pinch the raised front wall: $l"
 Start-Sleep 9; Try-Drag 'lift' 'controller' $roof @($roof[0],($roof[1]-200)) $all; Start-Sleep 10
$i=0; foreach($c in @('Cleo',-0.017,0.094,0.014),@('Dov',0.017,0.094,0.014),@('Esme',-0.017,0.118,-0.014),@('Finn',0.017,0.118,-0.014)){ $i++; Try-Drag 'marker' $(if($i%2){'eye_hand'}else{'controller'}) (Get-Point $c[1] $c[2] $c[3]) $miss "$($c[0]) went back*" }
Try-Drag 'move the house' 'eye_hand' (Get-Point 0.02 0.02 0.03) (Get-Point 0.16 0.0 0.1) 'The house has a new spot'; Start-Sleep 1; Save-CityShot "$Shot-moved"
"crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines), $([int]$sw.Elapsed.TotalSeconds)s"

# Every building up close, with someone on the power station, and pinches on the new roof pieces and over the park.
param([string]$Shot='shapes')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); function Clear-Storm {}; function Clear-Hunger {}
$sw=[Diagnostics.Stopwatch]::StartNew(); Restart-City
Add-Building HOUSE 0 -1; Add-Building PARK 0 0; Add-Building POWER 2 0; Send-People 2 @(0) 'works at the power station now*'
function Try-Drag($name,$from,$to,$want){ $l=Invoke-CityDrag 'eye_hand' $from[0] $from[1] $to[0] $to[1]; "$(if($l -like $want){'OK  '}else{'FAIL'}) ${name}: $l" }
Save-CityShot "$Shot-1"
Try-Drag 'bulb moves the power station' (Get-Point 0.160 0.063 -0.017) (Get-Point 0.160 0.063 0.123) 'The power station has a new spot*'
Try-Drag 'house wall seen over the trees' (Get-Point -0.02 0.038 -0.04) (Get-Point -0.14 0.025 0) 'The house has a new spot*'
Try-Drag 'pond moves the park' (Get-Point 0.013 0.009 0.012) (Get-Point 0.013 0.009 0.082) 'The park has a new spot*'
Start-Sleep 1; Save-CityShot "$Shot-2"
"crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines), $([int]$sw.Elapsed.TotalSeconds)s"
# With the roof off, pinch the back two residents at several heights, by look-and-pinch and by controller.
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); function Clear-Storm {}; function Clear-Hunger {}
$sw=[Diagnostics.Stopwatch]::StartNew(); Restart-City
Add-Building HOUSE 0 0; Send-People 0 2,4 'lives in this house now*'; $miss=Get-Point 0.2 0 0.12
$roof=Get-Point -0.012 0.065 0.02
foreach($src in 'eye_hand','controller'){ Start-Sleep 9; $null=Invoke-CityDrag eye_hand $roof[0] $roof[1] $roof[0] ($roof[1]-200)
 Save-CityShot "r15-open-$src"; foreach($y in 0.044,0.049,0.054){ $q=Get-Point -0.014 $y -0.014; $l=Invoke-CityDrag $src $q[0] $q[1] $miss[0] $miss[1]; "$src Esme at height ${y} ($([int]$q[0]),$([int]$q[1])): $l" } }
"$([int]$sw.Elapsed.TotalSeconds)s"
param([string]$Shot='r10-hop')
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\city-lib.ps1 -Raw))); function Clear-Storm {}
Restart-City; Add-Building HOUSE 0 0; Add-Building FARM -2 0; $a=Get-Person 4; $b=Get-Wall $built[0]
$j=Start-Job { . ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); . ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\emu.ps1 -Raw))); $q=$args; Invoke-CityDrag eye_hand $q[0] $q[1] $q[2] $q[3] 100 2000 } -ArgumentList $a[0],$a[1],$b[0],$b[1]
Start-Sleep -Milliseconds 4200; Save-CityShot "$Shot-1"; Save-CityShot "$Shot-2"; "couple: $(Receive-Job $j -Wait -AutoRemoveJob)"; Save-CityShot "$Shot-3"; $log

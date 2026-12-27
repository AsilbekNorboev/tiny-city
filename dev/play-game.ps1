. ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); . ([scriptblock]::Create((Get-Content C:\SpaceProgram\dev\emu.ps1 -Raw)))
# Projection fitted to the emulator's camera as left by the user: eye above and behind the island, looking 38.7 degrees down.
function Get-Point([double]$x,[double]$y,[double]$z){ $s=[math]::Sin(0.6754);$c=[math]::Cos(0.6754); $dx=$x+0.0345;$dy=$y-0.42;$dz=$z-0.6
 $d=-$dy*$s-$dz*$c; $u=$dy*$c-$dz*$s; ,@(((1080+1370*$dx/$d)/1.118),((1079-1370*$u/$d)/1.118)) }
$names='Ada','Ben','Cleo','Dov','Esme','Finn','Gus','Hana','Ivo','Juno'; $kinds='HOUSE','FARM','SHOP','PARK','POWER'
$label=@{HOUSE='house';FARM='farm';SHOP='shop';PARK='park';POWER='power station'}
$built=@(); $at=@{}; $homes=@{}; $log=@(); $script:n=0
function Get-Person($i){ $b=$at[$i]; if($null -eq $b){ $a=($i-4.5)*0.23; $q=Get-Point ([math]::Sin($a)*0.275) 0.025 ([math]::Cos($a)*0.275); return ,@($q[0],[math]::Min($q[1],1875)) }
 $p=[array]::IndexOf(@(0..9|?{$at[$_] -eq $b}),$i); $dx=if($p%2){0.014}else{-0.014}; $dz=if($p -lt 2){0.014}else{-0.014}
 if($homes[$b] -ge 4){ return Get-Point ($built[$b].c*0.07+$dx+[math]::Sign($dx)*0.003) (0.094+$(if($p -lt 2){0}else{0.024})) ($built[$b].r*0.07+$dz) }
 Get-Point ($built[$b].c*0.07+$dx) (0.088+$(if($p -lt 2){0}else{0.02})) ($built[$b].r*0.07+$dz) }
function Get-Wall($b){ Get-Point ($b.c*0.07) 0.05 ($b.r*0.07) }
function Clear-Storm { $last=@(Receive-Job $g -Keep | Where-Object { $_ -match "Happiness" })[-1]; if($last -notmatch "A storm!"){return}
 $c=Get-Point 0 0.29 0; $script:n++; $src=if($script:n%2){"eye_hand"}else{"controller"}; $l=Invoke-CityDrag $src $c[0] $c[1] ($c[0]+290) $c[1] 15 60
 $script:log+="$(if($l -like "You threw*"){"OK  "}else{"FAIL"}) $src storm at $([int]$sw.Elapsed.TotalSeconds)s got '$l'" }
# The food runs out once, soon after the countdown starts.
function Clear-Hunger { if(@(Receive-Job $g -Keep | Where-Object { $_ -match 'Happiness' })[-1] -notmatch 'ate all the food'){return}
 $t=Get-Point -0.278 0.075 -0.055; $script:n++; $src=if($script:n%2){'eye_hand'}else{'controller'}; $l=Invoke-CityShake $src $t[0] $t[1]
 $script:log+="$(if($l -like 'Fruit for*'){'OK  '}else{'FAIL'}) $src shake at $([int]$sw.Elapsed.TotalSeconds)s got '$l'"; Start-Sleep 1 }
function Step($from,$to,$want){ foreach($try in 1..2){ Clear-Storm; Clear-Hunger; $script:n++; $src=if($script:n%2){'eye_hand'}else{'controller'}; $l=Invoke-CityDrag $src $from[0] $from[1] $to[0] $to[1]; $ok=$l -like $want
  $script:log+="$(if($ok){'OK  '}else{'FAIL'}) $src want '$want' got '$l'"; if($ok){return $true}; Start-Sleep -Milliseconds 800 }; $false }
function Add-Building([string]$kind,[int]$c,[int]$r){ if($built.Count -eq 0){ $script:first=[Diagnostics.Stopwatch]::StartNew() }
 $wait=12*($built.Count-2)+1.5-$first.Elapsed.TotalSeconds; if($built.Count -ge 3 -and $wait -gt 0){ Start-Sleep -Milliseconds ([int](1000*$wait)) }
 $k=[array]::IndexOf($kinds,$kind); $a=($k-2)*0.30; $from=Get-Point ([math]::Sin($a)*0.37) 0.055 (-[math]::Cos($a)*0.37)
 $to=Get-Point ($c*0.07) 0.025 ($r*0.07); foreach($w in 1..6){ if(Step $from $to "A new $($label[$kind])!*"){ $script:built+=,@{kind=$kind;c=$c;r=$r}; return }; Start-Sleep 3 }; Stop-Game }
function Send-People($b,[int[]]$who,$want){ foreach($i in $who){ if($at[$i] -eq $b){continue}; $j=$i -bxor 1
 if(Step (Get-Person $i) (Get-Wall $built[$b]) ("$($names[$i]) *"+($want -replace '^lives','live*' -replace '^works','work*'))){ $came=@($i); if($log[-1] -match "got '$($names[$i]) and $($names[$j]) "){ $came+=$j }
  foreach($p in $came){ $at[$p]=$b; if($want -like "lives*"){$homes[$b]++} } } else { Stop-Game } } }
function Stop-Game { $script:log; "STOPPED after $([int]$sw.Elapsed.TotalSeconds)s"; Save-CityShot "r11-stopped"; exit 1 }
Restart-City; Save-CityShot 'r11-placed'; $sw=[Diagnostics.Stopwatch]::StartNew(); $live='lives in this house now*'
$g=Start-Job { param() . ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); adb -s emulator-5554 logcat -v time -T 1 -s TinyCityStatus }
Add-Building HOUSE 0 0; Add-Building HOUSE 2 0; Add-Building FARM -2 0
Send-People 0 3,4,5,2 $live; Send-People 1 6,7,8,9 $live; Add-Building PARK 1 -1; Add-Building HOUSE 0 -2; Send-People 4 0,1 $live
Send-People 2 2,3 'works at the farm now*'; Add-Building SHOP 2 -2; Send-People 5 6,7 'works at the shop now*'
Add-Building POWER -2 -2; Send-People 6 0 'works at the power station now*'; Add-Building SHOP 0 2; Send-People 7 4,5 'works at the shop now*'
Save-CityShot 'r11-mid'
while($sw.Elapsed.TotalSeconds -lt 300){ $s=(adb -s emulator-5554 logcat -d -s TinyCityStatus | Select-Object -Last 1); $st=@(Receive-Job $g -Keep); if("$s $($st[-1])" -match 'You did it'){break}; Clear-Storm; Clear-Hunger; Start-Sleep 2 }
"played $([int]$sw.Elapsed.TotalSeconds)s, drags $script:n, failed $(@($log|?{$_ -like 'FAIL*'}).Count)"
Save-CityShot 'r11-win'; $log; '--- status'; Receive-Job $g | Where-Object { $_ -match 'Status' } | ForEach-Object { ($_ -replace '^\S+ (\S+) .*?\): ','$1 ') } | Where-Object { $_ -match '[05] of|Keep|did it' } ; Stop-Job $g; Remove-Job $g -Force
"crash $((adb -s emulator-5554 logcat -d -b crash | Measure-Object -Line).Lines)"

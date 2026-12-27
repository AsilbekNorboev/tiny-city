$ErrorActionPreference='Stop'
# Draws the two layers of the Tiny City app icon (sky; floating island with a house) and a preview, with plain shapes.
Add-Type -AssemblyName System.Drawing; $o='C:\SpaceProgram\art\icon'
function New-Layer { $b=New-Object Drawing.Bitmap 1024,1024,([Drawing.Imaging.PixelFormat]::Format32bppArgb); $g=[Drawing.Graphics]::FromImage($b); $g.SmoothingMode='AntiAlias'; $g.PixelOffsetMode='HighQuality'; $b; $g }
function Brush([string]$hex){ New-Object Drawing.SolidBrush ([Drawing.ColorTranslator]::FromHtml($hex)) }
function Oval($g,$hex,[float]$x,[float]$y,[float]$rx,[float]$ry){ $g.FillEllipse((Brush $hex),$x-$rx,$y-$ry,2*$rx,2*$ry) }
function Poly($g,$hex,[int[]]$p){ $q=New-Object 'Drawing.PointF[]' ($p.Count/2); for($i=0;$i -lt $q.Length;$i++){ $q[$i]=New-Object Drawing.PointF $p[2*$i],$p[2*$i+1] }; $g.FillPolygon((Brush $hex),$q) }
$sky,$g=New-Layer; $r=New-Object Drawing.Rectangle 0,0,1024,1024
$g.FillRectangle((New-Object Drawing.Drawing2D.LinearGradientBrush $r,([Drawing.ColorTranslator]::FromHtml('#4FB3F2')),([Drawing.ColorTranslator]::FromHtml('#CDEEFF')),90.0),$r)
Oval $g '#FFE9A0' 775 230 112 112; Oval $g '#FFD34D' 775 230 86 86
foreach($c in @(@(215,400),@(830,690),@(170,770))){ $x=$c[0];$y=$c[1]; Oval $g '#F6FCFF' $x $y 85 34; Oval $g '#F6FCFF' ($x-28) ($y-24) 42 36; Oval $g '#F6FCFF' ($x+26) ($y-34) 50 46 }
$g.Dispose(); $sky.Save("$o\layer0-sky.png")
$isl,$g=New-Layer
Poly $g '#8A5E3C' @(222,630,802,630,700,760,610,800,540,880,455,812,340,765); Poly $g '#A8764D' @(222,630,560,630,540,880,455,812,340,765)
Oval $g '#4E9E3E' 512 632 300 98; Oval $g '#7CCB5A' 512 610 300 98
Poly $g '#E9CFA0' @(478,640,566,640,604,706,470,706)
Poly $g '#FFF3DC' @(362,420,620,420,620,640,362,640); Poly $g '#E4503F' @(320,430,491,262,662,430); Poly $g '#C93F31' @(320,430,662,430,650,452,332,452)
$g.FillRectangle((Brush '#8A5231'),482,530,78,110); Oval $g '#FFD34D' 546 588 7 7
$g.FillRectangle((Brush '#6EC3F0'),396,500,60,60); $g.FillRectangle((Brush '#FFFFFF'),423,500,6,60); $g.FillRectangle((Brush '#FFFFFF'),396,527,60,6)
$g.FillRectangle((Brush '#8A5231'),706,520,26,110); Oval $g '#3F9440' 719 470 82 88; Oval $g '#58B054' 704 446 60 58
foreach($a in @(@(680,492),@(742,440),@(758,506),@(716,520))){ Oval $g '#E4503F' $a[0] $a[1] 14 14 }
$g.Dispose(); $isl.Save("$o\layer1-island.png")
$pre,$g=New-Layer; $path=New-Object Drawing.Drawing2D.GraphicsPath; $path.AddEllipse(0,0,1024,1024); $g.SetClip($path); $g.DrawImage($sky,$r); $g.DrawImage($isl,$r); $g.Dispose(); $pre.Save("$o\preview.png")

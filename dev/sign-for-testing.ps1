# Signs the release build with Android's standard debug key, for testing only. The real key is the user's.
. ([scriptblock]::Create((Get-Content C:\SpaceProgram\env.ps1 -Raw))); $bt="$env:ANDROID_HOME\build-tools\35.0.0"; $o='C:\SpaceProgram\dev\apk'
& "$bt\zipalign.exe" -f -P 16 4 C:\SpaceProgram\projects\TinyCity\app\build\outputs\apk\release\app-release-unsigned.apk "$o\aligned.apk"
& "$bt\apksigner.bat" sign --ks "$env:USERPROFILE\.android\debug.keystore" --ks-pass pass:android --key-pass pass:android --ks-key-alias androiddebugkey --out "$o\TinyCity-release-testkey.apk" "$o\aligned.apk" 2>$null; Remove-Item "$o\aligned.apk"
(Get-Item "$o\TinyCity-release-testkey.apk").LastWriteTime

param([string]$sdk,[string]$api,[string]$key)
$ErrorActionPreference='Stop'
$bt="$sdk/build-tools/37.0.0"
$jar="$sdk/platforms/android-35/android.jar"
function Assert-Success {if($LASTEXITCODE){throw "build failed $LASTEXITCODE"}}
New-Item -ItemType Directory bin,dex -Force | Out-Null
javac --release 8 -encoding UTF-8 -cp "$jar;$api" -d bin src/Entry.java src/Journal.java src/MusicResume.java src/PlayPolicy.java
Assert-Success
$files=(Get-ChildItem bin -Recurse -Filter *.class).FullName
java -cp "$bt/lib/d8.jar" com.android.tools.r8.D8 --lib $jar --classpath $api --min-api 30 --output dex $files
Assert-Success
& "$bt/aapt.exe" package -f -M src/AndroidManifest.xml -A src/assets -I $jar -F raw.apk dex
Assert-Success
& "$bt/zipalign.exe" -f 4 raw.apk aligned.apk
Assert-Success
& "$bt/apksigner.bat" sign --ks $key --ks-pass env:BAND_PASS --out BandAiProbe.apk aligned.apk
Assert-Success
& "$bt/apksigner.bat" verify BandAiProbe.apk
Assert-Success





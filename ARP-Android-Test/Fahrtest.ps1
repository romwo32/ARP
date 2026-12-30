param([switch]$Automatisch)
$ErrorActionPreference = 'Stop'
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
if ($env:ANDROID_HOME) { $adb = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe' }
if (!(Test-Path -LiteralPath $adb)) { throw 'Android SDK Platform Tools fehlen.' }

$original = Join-Path $PSScriptRoot '..\ARP-Final\BALLVERFOLGUNG-FINAL\app\build\outputs\apk\debug\app-debug.apk'
if (!(Test-Path -LiteralPath $original)) {
    $original = Join-Path $PSScriptRoot '..\BALLVERFOLGUNG-FINAL\app\build\outputs\apk\debug\app-debug.apk'
}
$test = Join-Path $PSScriptRoot 'build\original\outputs\apk\androidTest\debug\original-debug-androidTest.apk'
if (!(Test-Path -LiteralPath $test)) { throw 'Die Test-APK fehlt. Zuerst gradlew.bat :original:assembleDebugAndroidTest ausfuehren.' }
if (!(Test-Path -LiteralPath $original)) { throw 'Die fertige app-debug.apk fehlt. Zuerst BALLVERFOLGUNG-FINAL bauen.' }

$geraete = @(& $adb devices | Where-Object { $_ -match '^\S+\s+device$' })
if ($geraete.Count -ne 1) {
    throw 'Bitte genau ein Handy mit USB- oder WLAN-Debugging verbinden. Entsperren und die Debugging-Anfrage auf dem Handy erlauben.'
}
$seriennummer = ($geraete[0] -split '\s+')[0]
if ($seriennummer -like 'emulator-*') { throw 'Bitte ein echtes Handy verbinden.' }

function Invoke-FahrtestAdb {
    $ausgabe = & $adb -s $seriennummer @args
    if ($LASTEXITCODE -ne 0) { throw "ADB hat den Vorgang abgebrochen. $ausgabe" }
    return $ausgabe
}

$paket = 'com.hbrs.arp.ballverfolgung'
$runner = 'com.hbrs.arp.ballverfolgung.fahrtest/androidx.test.runner.AndroidJUnitRunner'
$installiert = Invoke-FahrtestAdb shell pm list packages $paket
if ($installiert -notcontains "package:$paket") {
    Write-Host 'Installiere die fertige Original-APK auf dem Handy.'
    Invoke-FahrtestAdb install -t $original
}

# Vorhandene Installationen nie ersetzen. Nur genau die lokale APK starten.
$pfad = @(Invoke-FahrtestAdb shell pm path $paket)
if ($pfad.Count -ne 1 -or $pfad[0] -notmatch '^package:(/data/app/[a-zA-Z0-9._~=/+-]+/base\.apk)$') {
    throw 'Die installierte APK konnte nicht eindeutig geprueft werden. Es wurde keine App ersetzt.'
}
$hashHandy = (Invoke-FahrtestAdb shell sha256sum $Matches[1]) -split '\s+'
$hashPC = (Get-FileHash -LiteralPath $original -Algorithm SHA256).Hash
if ($hashHandy[0] -ne $hashPC) {
    throw 'Auf dem Handy ist eine andere Version installiert. Sie bleibt erhalten. Nutze alternativ die eigenstaendige ARP-Fahrtest-APK.'
}

Write-Host "Original-APK stimmt mit der lokalen Datei ueberein. SHA256 $hashPC"
Invoke-FahrtestAdb install -r -t $test
$fall = 'ausprobieren'
if ($Automatisch) { $fall = 'automatisch' }
Write-Host 'Das Handy entsperrt lassen. Die Zurueck-Taste beendet den interaktiven Versuch.'
$ergebnis = Invoke-FahrtestAdb shell am instrument -w -e class "com.hbrs.OriginalAppTest#$fall" $runner
$ergebnis | Out-Host
if (($ergebnis -join ' ') -notmatch 'OK \(1 test\)') { throw 'Der Android-Test wurde nicht erfolgreich beendet.' }

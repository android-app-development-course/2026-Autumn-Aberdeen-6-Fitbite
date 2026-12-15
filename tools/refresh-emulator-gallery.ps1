param(
    [string]$Device = ""
)

$ErrorActionPreference = "Stop"

function Find-Adb {
    $candidates = @()
    if ($env:ANDROID_HOME) {
        $candidates += (Join-Path $env:ANDROID_HOME "platform-tools\adb.exe")
    }
    if ($env:ANDROID_SDK_ROOT) {
        $candidates += (Join-Path $env:ANDROID_SDK_ROOT "platform-tools\adb.exe")
    }
    if ($env:LOCALAPPDATA) {
        $candidates += (Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe")
    }
    foreach ($candidate in $candidates) {
        if ($candidate -and (Test-Path $candidate)) {
            return $candidate
        }
    }
    $command = Get-Command adb -ErrorAction SilentlyContinue
    if ($command) {
        return $command.Source
    }
    return $null
}

$adb = Find-Adb
if (-not $adb) {
    Write-Host "adb was not found. Install Android SDK platform-tools and try again." -ForegroundColor Red
    exit 1
}

$deviceLines = & $adb devices
$devices = @(
    $deviceLines |
        Select-Object -Skip 1 |
        Where-Object { $_ -match '^\S+\s+device\b' } |
        ForEach-Object { ($_ -split '\s+')[0] }
)

if (-not $Device) {
    if ($devices.Count -eq 0) {
        Write-Host "No online Android device or emulator was found." -ForegroundColor Red
        Write-Host "Start the emulator first, then run this script again."
        exit 1
    }
    if ($devices.Count -gt 1) {
        Write-Host "More than one device is online:" -ForegroundColor Yellow
        $devices | ForEach-Object { Write-Host "  $_" }
        Write-Host "Run again with -Device <serial>, for example:"
        Write-Host "  .\tools\refresh-emulator-gallery.ps1 -Device emulator-5554"
        exit 1
    }
    $Device = $devices[0]
}

$state = (& $adb -s $Device get-state 2>$null)
if ($LASTEXITCODE -ne 0 -or "$state".Trim() -ne "device") {
    Write-Host "Device '$Device' is not online. Check the emulator and USB debugging." -ForegroundColor Red
    exit 1
}

Write-Host "Refreshing the gallery on $Device ..."

$scanCommand = 'if [ -d /sdcard/Pictures/FitBite ]; then n=0; for f in /sdcard/Pictures/FitBite/*; do [ -f "$f" ] || continue; am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "file://$f" >/dev/null 2>&1; n=$((n+1)); done; echo SCANNED=$n; else echo MISSING_FOLDER; fi'
$scanOutput = & $adb -s $Device shell $scanCommand 2>&1
$scanText = ($scanOutput | Out-String).Trim()
if ($scanText -match "MISSING_FOLDER") {
    Write-Host "The folder /sdcard/Pictures/FitBite does not exist on the device." -ForegroundColor Red
    exit 1
}

Start-Sleep -Seconds 2

$rows = & $adb -s $Device shell content query --uri content://media/external/images/media --projection _display_name:relative_path:width:height 2>$null
$fitBiteRows = @(
    $rows |
        Where-Object { $_ -match "relative_path=Pictures/FitBite/" }
)

if ($scanText -match "SCANNED=(\d+)") {
    Write-Host ("Scan requests sent: {0}" -f $Matches[1])
}
Write-Host "MediaStore entries in Pictures/FitBite:"
if ($fitBiteRows.Count -eq 0) {
    Write-Host "  (none yet)"
} else {
    foreach ($row in $fitBiteRows) {
        if ($row -match "_display_name=(.*?), relative_path=Pictures/FitBite/, width=(.*?), height=(.*)$") {
            $name = $Matches[1]
            $width = $Matches[2]
            $height = $Matches[3]
            if ($width -eq "NULL" -or $height -eq "NULL") {
                Write-Host ("  {0}  [not readable yet - check the image file]" -f $name) -ForegroundColor Yellow
            } else {
                Write-Host ("  {0}  ({1} x {2})" -f $name, $width, $height)
            }
        } else {
            Write-Host ("  {0}" -f $row)
        }
    }
}
Write-Host ""
Write-Host "Open FitBite, then choose 'Photo recognition' -> 'Select from gallery'. The new items should be at the top of Recent."
Write-Host "A reboot is not required."

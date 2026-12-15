#Requires -Version 5.1
<#
.SYNOPSIS
    Checks every tool needed to build the installer and prints the fix for anything missing.
.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\check-env.ps1
#>
[CmdletBinding()]
param([string]$Config = 'installer.config.psd1')

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$script:missing = 0

function Status([string]$Label, [bool]$Ok, [string]$Detail, [string]$Fix, [switch]$Optional) {
    if ($Ok) { Write-Host ("  [OK]      {0,-22} {1}" -f $Label, $Detail) -ForegroundColor Green; return }
    if ($Optional) { Write-Host ("  [OPTIONAL]{0,-22} {1}" -f $Label, $Detail) -ForegroundColor Yellow }
    else { Write-Host ("  [MISSING] {0,-22} {1}" -f $Label, $Detail) -ForegroundColor Red; $script:missing++ }
    if ($Fix) { Write-Host "            fix: $Fix" -ForegroundColor DarkGray }
}
function Cmd([string]$n) { $c = Get-Command $n -ErrorAction SilentlyContinue; if ($c) { $c.Source } else { $null } }
function FirstLine([string]$exe, [string[]]$a) {
    try { (& $exe @a 2>&1 | Out-String -Stream | Where-Object { $_.Trim() } | Select-Object -First 1).Trim() } catch { $null }
}

$minJdk = 23
$cfgPath = Join-Path $root $Config
if (Test-Path $cfgPath) { $minJdk = [int](Import-PowerShellDataFile $cfgPath).MinJdk }

Write-Host "`nInstaller build environment check" -ForegroundColor Cyan
Write-Host ('=' * 62)

Write-Host "`nProject" -ForegroundColor Cyan
Status 'pom.xml' (Test-Path (Join-Path $root 'pom.xml')) 'found in project root' 'Put these scripts next to pom.xml.'
Status 'installer.config.psd1' (Test-Path $cfgPath) 'found' 'Copy installer.config.psd1 next to this script.'

Write-Host "`nJava (full JDK, includes jpackage)" -ForegroundColor Cyan
$javac = Cmd 'javac'; $java = Cmd 'java'; $jp = Cmd 'jpackage'
Status 'javac' ([bool]$javac) ($(if ($javac) { FirstLine $javac @('-version') } else { 'not on PATH' })) "winget install -e --id EclipseAdoptium.Temurin.25.JDK   (check the exact id with: winget search temurin)"
if ($java) {
    $v = FirstLine $java @('-version')
    $ok = $false
    if ($v -match '"(\d+)') { $ok = ([int]$Matches[1] -ge $minJdk) }
    Status "java (needs $minJdk+)" $ok $v "Install JDK $minJdk or newer, then open a NEW terminal."
} else { Status 'java' $false 'not on PATH' 'Install a JDK and open a NEW terminal.' }
Status 'jpackage' ([bool]$jp) ($(if ($jp) { $jp } else { 'not on PATH' })) 'Use a full JDK (not a JRE) and add its bin folder to PATH.'

Write-Host "`nBuild tools" -ForegroundColor Cyan
$mvn = Cmd 'mvn'
Status 'Maven' ([bool]$mvn) ($(if ($mvn) { FirstLine $mvn @('-v') } else { 'not on PATH' })) 'choco install maven -y   (or download from maven.apache.org and add bin to PATH)'

Write-Host "`nWiX (needed by jpackage to make .exe)" -ForegroundColor Cyan
$candle = Cmd 'candle.exe'; $wix = Cmd 'wix'
if ($candle) { Status 'WiX 3.x' $true $candle }
elseif ($wix) {
    $wv = FirstLine $wix @('--version')
    Status 'WiX 4+' $true $wv
    if ($wv -match '^7\.') {
        $ext = (& $wix extension list --global 2>&1 | Out-String)
        Status 'WiX Util ext' ($ext -match 'WixToolset\.Util\.wixext\s+7\.') '' 'wix extension add --global WixToolset.Util.wixext/7.0.1'
        Status 'WiX UI ext'   ($ext -match 'WixToolset\.UI\.wixext\s+7\.')   '' 'wix extension add --global WixToolset.UI.wixext/7.0.1'
        Status 'WiX 7 EULA' (Test-Path (Join-Path $env:USERPROFILE '.wix\wix7-osmf-eula.txt')) '' 'wix eula accept wix7'
    }
}
else { Status 'WiX' $false 'not found' 'choco install wixtoolset -y   (WiX 3.14 is the safest with jpackage)' }

Write-Host "`nNetwork (first build downloads JavaFX from Maven Central)" -ForegroundColor Cyan
try { $r = Invoke-WebRequest 'https://repo.maven.apache.org/maven2/' -UseBasicParsing -TimeoutSec 8; Status 'Maven Central' $true "HTTP $($r.StatusCode)" }
catch { Status 'Maven Central' $false 'cannot reach repo.maven.apache.org' 'Connect to the internet (needed once, then Maven caches it in %USERPROFILE%\.m2).' }

Write-Host ("`n" + ('=' * 62))
if ($script:missing -eq 0) { Write-Host "RESULT: ready. Run .\build-installer.ps1" -ForegroundColor Green; exit 0 }
Write-Host "RESULT: $($script:missing) required item(s) missing. See the fix lines above." -ForegroundColor Red
exit 1

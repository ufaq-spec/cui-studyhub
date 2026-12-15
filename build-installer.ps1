#Requires -Version 5.1
<#
.SYNOPSIS
    Generic Windows .exe installer builder for a Maven + JavaFX project (uses jpackage).
.DESCRIPTION
    Reads installer.config.psd1 and pom.xml, builds the jar, collects its dependencies
    (JavaFX comes from Maven), and runs jpackage. Output: dist\<SetupFileName>.
    Put this file, check-env.ps1 and installer.config.psd1 in the project root (next to pom.xml).
.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\build-installer.ps1
#>
[CmdletBinding()]
param(
    [string]$Config = 'installer.config.psd1',
    [switch]$VerboseOutput
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

function Fail([string]$Message) {
    Write-Host ""
    Write-Host "ERROR: $Message" -ForegroundColor Red
    Write-Host "Tip: run .\check-env.ps1 to see what is missing." -ForegroundColor Yellow
    exit 1
}
function Require-Command([string]$Name, [string]$Hint) {
    $c = Get-Command $Name -ErrorAction SilentlyContinue
    if ($null -eq $c) { Fail "$Name was not found. $Hint" }
    return $c.Source
}
# Runs a native .exe without letting its stderr output abort the script.
# PowerShell 5.1 turns native stderr into errors, and $ErrorActionPreference='Stop'
# would kill the build on harmless output such as "java -version" or a Maven [WARNING].
function Invoke-Native([string]$Exe, [string[]]$Arguments) {
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try { & $Exe @Arguments } finally { $ErrorActionPreference = $previous }
}

Push-Location $root
try {
    $cfgPath = Join-Path $root $Config
    if (-not (Test-Path $cfgPath)) { Fail "Config file not found: $cfgPath" }
    $cfg = Import-PowerShellDataFile $cfgPath
    if (-not (Test-Path (Join-Path $root 'pom.xml'))) { Fail "pom.xml not found in $root. Put this script in the project root." }

    # ---- read project info from pom.xml -------------------------------------
    [xml]$pom = Get-Content (Join-Path $root 'pom.xml') -Raw
    $artifactId = $pom.project.artifactId
    $pomVersion = $pom.project.version
    if ([string]::IsNullOrWhiteSpace($pomVersion)) { Fail "pom.xml has no <version> directly under <project>." }
    $jarName = "$artifactId-$pomVersion.jar"
    $appVersion = $cfg.AppVersion
    if ([string]::IsNullOrWhiteSpace($appVersion)) { $appVersion = ($pomVersion -replace '-.*$', '') }

    Write-Host "$($cfg.AppName) installer build" -ForegroundColor Cyan
    Write-Host "Project: $artifactId  version: $appVersion"

    # ---- tools ---------------------------------------------------------------
    $java     = Require-Command 'java'     'Install a full JDK (see check-env.ps1).'
    $null     = Require-Command 'javac'    'Install a full JDK, not just a JRE.'
    $jpackage = Require-Command 'jpackage' 'Use a full JDK 14+ and add its bin folder to PATH.'
    $mvn      = Require-Command 'mvn'      'Install Maven 3.9+ and add it to PATH.'

    $wix3 = Get-Command 'candle.exe' -ErrorAction SilentlyContinue
    $wix4 = Get-Command 'wix' -ErrorAction SilentlyContinue
    if ($null -eq $wix3 -and $null -eq $wix4) {
        Fail "WiX Toolset not found (jpackage needs it for .exe). Install WiX 3.14 and re-open the terminal."
    }
    if ($wix4) {
        $wixVersion = (Invoke-Native $wix4.Source @('--version') | Out-String).Trim()
        Write-Host "WiX: $wixVersion"
        if ($wixVersion -match '^7\.') {
            if (-not (Test-Path (Join-Path $env:USERPROFILE '.wix\wix7-osmf-eula.txt'))) { Fail "Run once: wix eula accept wix7" }
            $ext = (Invoke-Native $wix4.Source @('extension', 'list', '--global') | Out-String)
            if ($ext -notmatch 'WixToolset\.Util\.wixext\s+7\.') { Fail "Run once: wix extension add --global WixToolset.Util.wixext/7.0.1" }
            if ($ext -notmatch 'WixToolset\.UI\.wixext\s+7\.')   { Fail "Run once: wix extension add --global WixToolset.UI.wixext/7.0.1" }
        }
    } else { Write-Host "WiX: 3.x (candle/light)" }

    $jdkLine = (Invoke-Native $java @('-version') | Out-String)
    if ($jdkLine -match 'version "(\d+)') {
        if ([int]$Matches[1] -lt [int]$cfg.MinJdk) { Fail "JDK $($Matches[1]) found, but this project needs JDK $($cfg.MinJdk) or newer." }
    }

    # ---- Maven build + dependency jars ---------------------------------------
    # ---- start from a clean target -------------------------------------------
    # jpackage marks its .exe read-only, and Maven's clean goal then cannot delete it.
    $targetDir = Join-Path $root 'target'
    if (Test-Path $targetDir) {
        Get-ChildItem $targetDir -Recurse -File -Force -ErrorAction SilentlyContinue |
            Where-Object { $_.IsReadOnly } | ForEach-Object { $_.IsReadOnly = $false }
        Remove-Item $targetDir -Recurse -Force -ErrorAction SilentlyContinue
        if (Test-Path $targetDir) { Write-Host "Warning: could not fully remove target, Maven will try again." -ForegroundColor Yellow }
    }

    Write-Host "`nRunning Maven package..." -ForegroundColor Cyan
    Invoke-Native $mvn @('-B', 'clean', 'package')
    if ($LASTEXITCODE -ne 0) { Fail "Maven build failed (exit $LASTEXITCODE)." }

    $jarPath = Join-Path $root "target\$jarName"
    if (-not (Test-Path $jarPath)) { Fail "Expected jar not produced: $jarPath" }

    $inputDir = Join-Path $root 'target\installer-input'
    New-Item -ItemType Directory -Path $inputDir -Force | Out-Null
    Copy-Item $jarPath $inputDir

    Write-Host "Collecting dependency jars (JavaFX etc.)..." -ForegroundColor Cyan
    Invoke-Native $mvn @('-B', '-q', 'org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies',
        "-DoutputDirectory=$inputDir", '-DincludeScope=runtime')
    if ($LASTEXITCODE -ne 0) { Fail "Could not copy dependencies (exit $LASTEXITCODE)." }

    # ---- runtime modules: keep only the ones this JDK actually has -----------
    $available = @(Invoke-Native $java @('--list-modules') | ForEach-Object { ($_ -split '@')[0] })
    $modules = @($cfg.Modules | Where-Object { $available -contains $_ })
    $modules = @('java.base') + $modules | Select-Object -Unique

    # ---- jpackage -------------------------------------------------------------
    # jpackage on Windows splits its command line at spaces, and this project folder
    # ("CUIWahStudyHub - With Images and Theme") contains spaces. The 8.3 short path
    # (e.g. C:\Users\HP\DOWNLO~1\CUIWAH~4) has none, so jpackage can open it.
    $shortRoot = $root
    try {
        $fso = New-Object -ComObject Scripting.FileSystemObject
        $shortRoot = $fso.GetFolder($root).ShortPath
    } catch { Write-Host "Could not read the short path, using the full path." -ForegroundColor Yellow }
    $inputShort = Join-Path $shortRoot 'target\installer-input'
    $destShort  = Join-Path $shortRoot 'target\installer'

    $installerDir = Join-Path $root 'target\installer'
    if (Test-Path $installerDir) { Remove-Item -Recurse -Force $installerDir }
    New-Item -ItemType Directory -Path $installerDir | Out-Null

    $jpArgs = @(
        '--type', 'exe',
        '--name', $cfg.AppName,
        '--app-version', $appVersion,
        '--vendor', $cfg.Vendor,
        '--description', $cfg.Description,
        '--input', $inputShort,
        '--main-jar', $jarName,
        '--main-class', $cfg.MainClass,
        '--dest', $destShort,
        '--win-menu', '--win-shortcut', '--win-dir-chooser',
        '--win-menu-group', $cfg.AppName,
        '--win-upgrade-uuid', $cfg.UpgradeUuid,
        '--jlink-options', '--strip-debug --no-man-pages --no-header-files',
        '--add-modules', ($modules -join ',')
    )
    if ($cfg.PerUserInstall) { $jpArgs += '--win-per-user-install' }
    foreach ($o in $cfg.JavaOptions) { $jpArgs += @('--java-options', $o) }

    $icon = Join-Path $shortRoot $cfg.Icon
    if ($cfg.Icon -and (Test-Path $icon)) { $jpArgs += @('--icon', $icon) }
    else { Write-Host "No icon found at '$($cfg.Icon)', using the default Java icon." -ForegroundColor Yellow }

    foreach ($f in $cfg.ExtraFolders) {
        $p = Join-Path $shortRoot $f
        if (Test-Path $p) { $jpArgs += @('--app-content', $p) }
        else { Write-Host "Extra folder '$f' not found, skipping." -ForegroundColor Yellow }
    }
    if ($VerboseOutput) { $jpArgs += '--verbose' }

    Write-Host "`nRunning jpackage..." -ForegroundColor Cyan
    Invoke-Native $jpackage $jpArgs
    if ($LASTEXITCODE -ne 0) { Fail "jpackage failed (exit $LASTEXITCODE)." }

    $built = Get-ChildItem $installerDir -Filter '*.exe' -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($null -eq $built) { Fail "jpackage did not produce an .exe in $installerDir." }

    $distDir = Join-Path $root 'dist'
    New-Item -ItemType Directory -Force -Path $distDir | Out-Null
    $final = Join-Path $distDir $cfg.SetupFileName
    Copy-Item $built.FullName $final -Force

    Write-Host "`nInstaller built successfully." -ForegroundColor Green
    Write-Host "  File:   $final"
    Write-Host "  Size:   $([math]::Round((Get-Item $final).Length / 1MB, 2)) MB"
    Write-Host "  SHA256: $((Get-FileHash $final -Algorithm SHA256).Hash)"
}
finally { Pop-Location }

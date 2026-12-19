#requires -Version 7.0
<#
.SYNOPSIS
    Offline javac build for a NeoForge 1.21.1 mod (no Gradle, no network).

.DESCRIPTION
    Compiles every .java under <ProjectDir>/src/main/java against the locally installed
    Factory Age instance (NeoForge 21.1.262 + Minecraft 1.21.1), copies
    <ProjectDir>/src/main/resources on top of the classes and packages
    <ProjectDir>/build/libs/Mekanism_Powah-NeoForge-1.21.1-<version>.jar
    (for this project's modId "mekanism_powah"; -ArtifactName can override it).

    Classpath is auto-discovered from the local installation:
      1. neoforge-<ver>-client.jar, neoforge-<ver>-universal.jar,
         client-<mc>-<neoform>-srg.jar   (patched NeoForge/Minecraft classes; order matters)
      2. the exact libraries listed in <GameDir>/versions/<instance>/<instance>.json
         (117 existing jars for Factory Age). This is important: the shared libraries
         folder also contains 1.12.2/1.19.2/1.20.1 leftovers (guava 20 vs 32 etc.), so
         blindly adding every jar can resolve old APIs. If the version JSON is absent
         the script falls back to all library jars with old version families filtered.
      3. every reference mod *.jar from <GameDir>/versions/<instance>/mods (or -ReferenceMods)
      4. <GameDir>/versions/<instance>/<instance>.jar (vanilla obfuscated jar, last; optional)

    Source paths are de-duplicated; javac is driven through @argfiles so Windows'
    command-line length limit is never hit. Warnings are visible; -WarningsAsErrors
    turns them into a failed build.

    Copy this file to scripts/build.ps1 in the repository root (defaults then resolve
    the project root to the parent of the script directory), or keep it in the probe
    project where ProjectDir defaults to the script directory itself.

.PARAMETER ProjectDir
    Folder containing src/main/java and src/main/resources. Auto-detected if omitted.

.PARAMETER GameDir
    Root of the local Factory Age installation (contains libraries\ and versions\).

.PARAMETER VersionDirName
    Name of the version folder under <GameDir>\versions (default: Factory Age).

.PARAMETER ReferenceMods
    Optional wildcard patterns (e.g. 'Mekanism-*.jar','Powah-*.jar') resolved inside
    the mods folder. Default: every *.jar in the mods folder. Ignored with -NoMods.

.PARAMETER NoMods
    Compile against NeoForge + libraries only (no reference mods on the classpath).

.PARAMETER WarningsAsErrors
    Pass -Werror to javac.

.EXAMPLE
    pwsh -NoProfile -File scripts/build.ps1

.EXAMPLE
    pwsh -NoProfile -File .tools/buildprobe/build_template.ps1 -WarningsAsErrors

.NOTES
    Exit code 0 = success, 1 = any failure (missing paths, javac errors, jar errors).
#>
[CmdletBinding()]
param(
    [string]$ProjectDir,
    [string]$GameDir = 'D:\存放',
    [string]$VersionDirName = 'Factory Age',
    [string]$NeoForgeVersion = '21.1.262',
    [string]$MinecraftVersion = '1.21.1',
    [string]$NeoFormVersion = '20240808.144430',
    [string]$FmlVersion = '4.0.45',
    [string]$JavaHome = 'C:\Users\murasame\AppData\Roaming\.minecraft\runtime\java-runtime-delta',
    [string]$LibrariesDir,
    [string]$ModsDir,
    [string]$VersionJar,
    [string[]]$ReferenceMods,
    [string[]]$ExcludeMods = @(),
    [switch]$NoMods,
    [switch]$NoClean,
    [switch]$WarningsAsErrors,
    [string]$ArtifactName
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$utf8NoBom = [System.Text.UTF8Encoding]::new($false)
try { [Console]::OutputEncoding = $utf8NoBom } catch { }

function Write-Step([string]$msg) { Write-Host "==> $msg" -ForegroundColor Cyan }
function Write-Ok([string]$msg) { Write-Host "    $msg" }

function ConvertTo-ArgPath([string]$Path) {
    # Forward slashes keep javac @argfile parsing unambiguous on Windows.
    return ($Path -replace '\\', '/')
}

function Quote-Arg([string]$Value) {
    return '"' + ($Value -replace '"', '\"') + '"'
}

try {
    # ---------------------------------------------------------------- paths
    if (-not $ProjectDir) {
        $candidates = @($PSScriptRoot, (Split-Path -Parent $PSScriptRoot), (Get-Location).Path)
        foreach ($c in $candidates) {
            if ($c -and (Test-Path -LiteralPath (Join-Path $c 'src\main\java') -PathType Container)) { $ProjectDir = $c; break }
        }
        if (-not $ProjectDir) { $ProjectDir = (Get-Location).Path }
    }
    $ProjectDir = (Resolve-Path -LiteralPath $ProjectDir).Path
    $srcJavaDir = Join-Path $ProjectDir 'src\main\java'
    $srcResDir = Join-Path $ProjectDir 'src\main\resources'
    $buildDir = Join-Path $ProjectDir 'build'
    $classesDir = Join-Path $buildDir 'classes'
    $libsOutDir = Join-Path $buildDir 'libs'
    $logDir = Join-Path $buildDir 'logs'

    if (-not (Test-Path -LiteralPath $srcJavaDir -PathType Container)) {
        throw "Source directory not found: $srcJavaDir (use -ProjectDir)."
    }
    if (-not $LibrariesDir) { $LibrariesDir = Join-Path $GameDir 'libraries' }
    if (-not $ModsDir) { $ModsDir = Join-Path $GameDir "versions\$VersionDirName\mods" }
    if (-not $VersionJar) { $VersionJar = Join-Path $GameDir "versions\$VersionDirName\$VersionDirName.jar" }

    $javaExe = Join-Path $JavaHome 'bin\java.exe'
    $javacExe = Join-Path $JavaHome 'bin\javac.exe'
    $jarExe = Join-Path $JavaHome 'bin\jar.exe'
    foreach ($tool in @($javaExe, $javacExe, $jarExe)) {
        if (-not (Test-Path -LiteralPath $tool)) { throw "JDK tool not found: $tool (use -JavaHome)." }
    }
    if (-not (Test-Path -LiteralPath $LibrariesDir -PathType Container)) { throw "Libraries directory not found: $LibrariesDir" }
    $versionJsonPath = Join-Path $GameDir "versions\$VersionDirName\$VersionDirName.json"
    if (-not (Test-Path -LiteralPath $VersionJar)) { Write-Warning "Version jar not found (optional on compile classpath): $VersionJar" }

    # ------------------------------------------------------------- metadata
    $tomlPath = Join-Path $srcResDir 'META-INF\neoforge.mods.toml'
    $modId = $null
    $modVersion = $null
    if (Test-Path -LiteralPath $tomlPath) {
        $toml = Get-Content -LiteralPath $tomlPath -Raw -Encoding UTF8
        $idx = $toml.IndexOf('[[mods]]')
        $scope = if ($idx -ge 0) { $toml.Substring($idx) } else { $toml }
        if ($scope -match '(?m)^\s*modId\s*=\s*"([^"]+)"') { $modId = $Matches[1] }
        if ($scope -match '(?m)^\s*version\s*=\s*"([^"]+)"') { $modVersion = $Matches[1] }
    }
    if (-not $ArtifactName) {
        if ($modId -eq 'mekanism_powah' -and $modVersion) {
            # Release jar naming for this mod: <DisplayName_With_Underscores>-NeoForge-<MC>-<version>.jar
            $ArtifactName = "Mekanism_Powah-NeoForge-1.21.1-$modVersion"
        }
        elseif ($modId -and $modVersion) { $ArtifactName = "$modId-$modVersion" }
        elseif ($modId) { $ArtifactName = $modId }
        else { $ArtifactName = Split-Path -Leaf $ProjectDir }
    }
    $artifactJar = "$ArtifactName.jar"

    Write-Host ''
    Write-Host "Build: $ProjectDir" -ForegroundColor White
    Write-Host "  modId/version : $(if ($modId) { $modId } else { '?' }) / $(if ($modVersion) { $modVersion } else { '?' })"
    Write-Host "  artifact      : build/libs/$artifactJar"
    Write-Host "  game dir      : $GameDir"
    $javacVersion = (& $javacExe -version 2>&1 | Out-String).Trim()
    Write-Ok "javac         : $javacVersion"

    # ---------------------------------------------------------------- clean
    if (-not $NoClean) {
        foreach ($d in @($classesDir, $libsOutDir)) {
            if (Test-Path -LiteralPath $d) { Remove-Item -LiteralPath $d -Recurse -Force }
        }
    }
    foreach ($d in @($buildDir, $classesDir, $libsOutDir, $logDir)) {
        New-Item -ItemType Directory -Force -Path $d | Out-Null
    }

    # ------------------------------------------------------------- sources
    Write-Step 'Collecting sources'
    $seen = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::OrdinalIgnoreCase)
    $sources = [System.Collections.Generic.List[string]]::new()
    $skipped = 0
    foreach ($f in (Get-ChildItem -LiteralPath $srcJavaDir -Recurse -Filter *.java -File | Sort-Object FullName)) {
        $full = $f.FullName
        if ($seen.Add($full)) { $sources.Add($full) } else { $skipped++ }
    }
    if ($sources.Count -eq 0) { throw "No .java files found under $srcJavaDir" }
    # Duplicate *relative* source paths can only come from overlapping source roots; guard anyway.
    $relSeen = @{}
    foreach ($s in $sources) {
        $rel = $s.Substring($srcJavaDir.Length).TrimStart('\', '/').ToLowerInvariant()
        if ($relSeen.ContainsKey($rel)) { Write-Warning "Duplicate source path ignored: $s" }
        $relSeen[$rel] = $true
    }
    Write-Ok "$($sources.Count) source file(s) (duplicates skipped: $skipped)"

    # ----------------------------------------------------------- classpath
    Write-Step 'Discovering classpath'
    $missing = [System.Collections.Generic.List[string]]::new()
    $nfClient = Join-Path $LibrariesDir "net\neoforged\neoforge\$NeoForgeVersion\neoforge-$NeoForgeVersion-client.jar"
    $nfUniversal = Join-Path $LibrariesDir "net\neoforged\neoforge\$NeoForgeVersion\neoforge-$NeoForgeVersion-universal.jar"
    $mcSrg = Join-Path $LibrariesDir "net\minecraft\client\$MinecraftVersion-$NeoFormVersion\client-$MinecraftVersion-$NeoFormVersion-srg.jar"
    foreach ($p in @($nfClient, $nfUniversal, $mcSrg)) {
        if (-not (Test-Path -LiteralPath $p)) { $missing.Add($p) }
    }
    if ($missing.Count -gt 0) {
        throw ("Required NeoForge/Minecraft jars missing:`n  " + ($missing -join "`n  "))
    }

    $cp = [System.Collections.Generic.List[string]]::new()
    $cpSeen = [System.Collections.Generic.HashSet[string]]::new([System.StringComparer]::OrdinalIgnoreCase)
    function Add-Cp([string]$Path) {
        if ($cpSeen.Add($Path)) { $script:cp.Add($Path) }
    }

    # 1) Patched classes first: NeoForge client jar overlays vanilla srg classes.
    Add-Cp (Resolve-Path -LiteralPath $nfClient).Path
    Add-Cp (Resolve-Path -LiteralPath $nfUniversal).Path
    Add-Cp (Resolve-Path -LiteralPath $mcSrg).Path

    # 2) Libraries: prefer the exact list in the instance version JSON (117 jars for
    #    Factory Age). Only fall back to scanning the whole shared libraries folder if
    #    the JSON is unavailable; the shared folder also holds 1.12.2/1.19.2/1.20.1
    #    leftovers whose old guava/gson/log4j/asm jars must not shadow the 1.21.1 set.
    $libCount = 0
    if (Test-Path -LiteralPath $versionJsonPath) {
        try {
            $versionJson = Get-Content -LiteralPath $versionJsonPath -Raw -Encoding UTF8 | ConvertFrom-Json
            $jsonMissing = 0
            foreach ($lib in $versionJson.libraries) {
                $rel = $lib.downloads.artifact.path
                if (-not $rel) { continue }
                $p = Join-Path $LibrariesDir ($rel -replace '/', '\')
                if (Test-Path -LiteralPath $p) {
                    $before = $cp.Count
                    Add-Cp (Resolve-Path -LiteralPath $p).Path
                    if ($cp.Count -gt $before) { $libCount++ }
                }
                else { $jsonMissing++ }
            }
            Write-Ok "libraries jars: $libCount from version JSON $(Split-Path -Leaf $versionJsonPath) (entries not present locally: $jsonMissing; anchors: 3)"
            if ($libCount -eq 0) { throw "Version JSON listed no existing libraries: $versionJsonPath" }
        }
        catch {
            throw "Failed to read libraries from version JSON ${versionJsonPath}: $($_.Exception.Message)"
        }
    }
    else {
        Write-Warning "Version JSON not found, scanning the whole libraries folder (old-version jars may cause conflicts): $versionJsonPath"
        $libPrefix = (Resolve-Path -LiteralPath $LibrariesDir).Path.TrimEnd('\') + '\'
        $skipRe = @(
            ('^net/neoforged/neoforge/(?!' + [regex]::Escape($NeoForgeVersion) + '/)'),
            ('^net/neoforged/fancymodloader/[^/]+/(?!' + [regex]::Escape($FmlVersion) + '/)'),
            ('^net/minecraft/client/(?!' + [regex]::Escape("$MinecraftVersion-$NeoFormVersion") + '/)'),
            ('^net/minecraftforge/'),
            ('^net/fabricmc/')
        ) -join '|'
        foreach ($j in (Get-ChildItem -LiteralPath $LibrariesDir -Recurse -Filter *.jar -File | Sort-Object FullName)) {
            $rel = ($j.FullName.Substring($libPrefix.Length) -replace '\\', '/')
            if ($rel -match $skipRe) { continue }
            if ($rel -match '^net/minecraft/client/.*-(extra|slim)\.jar$') { continue }
            Add-Cp $j.FullName
            $libCount++
        }
        Write-Ok "libraries jars (fallback scan): $libCount"
    }

    # 3) Reference mods.
    $modJars = @()
    if (-not $NoMods) {
        if (-not (Test-Path -LiteralPath $ModsDir -PathType Container)) {
            if ($ReferenceMods) { throw "Mods directory not found: $ModsDir" }
            Write-Warning "Mods directory not found, compiling without reference mods: $ModsDir"
        }
        else {
            $allMods = @(Get-ChildItem -LiteralPath $ModsDir -Filter *.jar -File | Sort-Object Name)
            if ($ReferenceMods -and $ReferenceMods.Count -gt 0) {
                foreach ($pat in $ReferenceMods) {
                    $matched = @($allMods | Where-Object { $_.Name -like $pat })
                    if ($matched.Count -eq 0) { throw "ReferenceMods pattern matched no jar in ${ModsDir}: $pat" }
                    $modJars += $matched
                }
            }
            else {
                $modJars = $allMods
            }
            if ($ExcludeMods -and $ExcludeMods.Count -gt 0) {
                $modJars = @($modJars | Where-Object {
                    $n = $_.Name
                    -not ($ExcludeMods | Where-Object { $n -like $_ })
                })
            }
        }
    }
    $modJars = @($modJars | Sort-Object FullName -Unique)
    foreach ($m in $modJars) { Add-Cp $m.FullName }
    Write-Ok "reference mod jars: $($modJars.Count)$(if ($NoMods) { ' (-NoMods)' } else { '' })"

    # 4) Version jar last (vanilla obfuscated jar, harmless; not needed by javac).
    if (Test-Path -LiteralPath $VersionJar) { Add-Cp (Resolve-Path -LiteralPath $VersionJar).Path }

    $cpText = ($cp | ForEach-Object { ConvertTo-ArgPath $_ }) -join ';'
    Write-Ok "classpath entries: $($cp.Count), length: $($cpText.Length) chars (passed via @argfile)"

    # ------------------------------------------------------------- argfiles
    $javacArgsFile = Join-Path $buildDir 'javac.args'
    $sourcesArgsFile = Join-Path $buildDir 'sources.args'
    [System.IO.File]::WriteAllLines((Join-Path $buildDir 'classpath.txt'), [string[]]$cp, $utf8NoBom)

    $javacArgLines = @(
        '# Generated by build_template.ps1 - do not edit.',
        '--release', '21',
        '-encoding', 'UTF-8',
        '-parameters',
        '-Xlint:all,-classfile,-processing,-path',
        '-proc:none',
        '-g',
        '-d', (Quote-Arg (ConvertTo-ArgPath $classesDir)),
        '-cp', (Quote-Arg $cpText)
    )
    if ($WarningsAsErrors) { $javacArgLines += '-Werror' }
    [System.IO.File]::WriteAllLines($javacArgsFile, [string[]]$javacArgLines, $utf8NoBom)
    $srcLines = @($sources | ForEach-Object { Quote-Arg (ConvertTo-ArgPath $_) })
    [System.IO.File]::WriteAllLines($sourcesArgsFile, [string[]]$srcLines, $utf8NoBom)

    # --------------------------------------------------------------- compile
    Write-Step 'Compiling with javac'
    $ErrorActionPreference = 'Continue'
    $javacOut = @(& $javacExe '-J-Dstdout.encoding=UTF-8' '-J-Dstderr.encoding=UTF-8' '-J-Duser.language=en' '-J-Duser.country=US' "@$javacArgsFile" "@$sourcesArgsFile" 2>&1 | ForEach-Object { "$_" })
    $javacCode = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    $javacLog = Join-Path $logDir 'javac.log'
    [System.IO.File]::WriteAllLines($javacLog, [string[]]$javacOut, $utf8NoBom)
    foreach ($line in $javacOut) { Write-Host "    $line" }
    if ($javacCode -ne 0) {
        throw "javac failed with exit code $javacCode. See $javacLog"
    }
    $classFiles = @(Get-ChildItem -LiteralPath $classesDir -Recurse -Filter *.class -File)
    if ($classFiles.Count -eq 0) { throw "javac reported success but no .class files were produced in $classesDir" }
    Write-Ok "compiled $($classFiles.Count) class file(s)"

    # ------------------------------------------------------------- resources
    Write-Step 'Copying resources'
    if (Test-Path -LiteralPath $srcResDir -PathType Container) {
        Copy-Item -Path (Join-Path $srcResDir '*') -Destination $classesDir -Recurse -Force
        $resCount = @(Get-ChildItem -LiteralPath $srcResDir -Recurse -File).Count
        Write-Ok "copied $resCount resource file(s) from src/main/resources"
    }
    else {
        Write-Warning "Resource directory not found: $srcResDir"
    }
    $stagedToml = Join-Path $classesDir 'META-INF\neoforge.mods.toml'
    if (-not (Test-Path -LiteralPath $stagedToml)) {
        throw "META-INF/neoforge.mods.toml is missing from src/main/resources; NeoForge will not recognise the jar."
    }

    # ------------------------------------------------------------------ jar
    Write-Step 'Packaging jar'
    $manifestPath = Join-Path $buildDir 'MANIFEST.MF'
    $manifestLines = @(
        'Manifest-Version: 1.0',
        "Implementation-Title: $modId",
        "Implementation-Version: $modVersion",
        ''
    )
    [System.IO.File]::WriteAllLines($manifestPath, [string[]]$manifestLines, $utf8NoBom)
    $outJar = Join-Path $libsOutDir $artifactJar
    if (Test-Path -LiteralPath $outJar) { Remove-Item -LiteralPath $outJar -Force }
    $ErrorActionPreference = 'Continue'
    $jarOut = @(& $jarExe --create --file $outJar --manifest $manifestPath -C $classesDir '.' 2>&1 | ForEach-Object { "$_" })
    $jarCode = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    [System.IO.File]::WriteAllLines((Join-Path $logDir 'jar.log'), [string[]]$jarOut, $utf8NoBom)
    foreach ($line in $jarOut) { if ($line -notmatch '^$') { Write-Host "    $line" } }
    if ($jarCode -ne 0) { throw "jar failed with exit code $jarCode." }
    if (-not (Test-Path -LiteralPath $outJar)) { throw "Expected jar was not created: $outJar" }

    $jarEntries = @(& $jarExe --list --file $outJar 2>&1 | ForEach-Object { "$_" })
    $jarClasses = @($jarEntries | Where-Object { $_ -like '*.class' }).Count
    if ($jarEntries -notcontains 'META-INF/neoforge.mods.toml') {
        throw "Packaged jar is missing META-INF/neoforge.mods.toml: $outJar"
    }
    if ($jarClasses -eq 0) { throw "Packaged jar contains no .class files: $outJar" }

    $hash = (Get-FileHash -LiteralPath $outJar -Algorithm SHA256).Hash
    $sizeKb = [math]::Round((Get-Item -LiteralPath $outJar).Length / 1KB, 1)
    Write-Host ''
    Write-Host 'BUILD SUCCESS' -ForegroundColor Green
    Write-Host "  jar     : $outJar"
    Write-Host "  size    : $sizeKb KB, $jarClasses class entries, mods.toml present"
    Write-Host "  sha256  : $hash"
    Write-Host "  logs    : $logDir"
    Write-Host "  args    : $javacArgsFile"
    exit 0
}
catch {
    Write-Host ''
    Write-Host "BUILD FAILED: $($_.Exception.Message)" -ForegroundColor Red
    if ($_.ScriptStackTrace) { Write-Host $_.ScriptStackTrace -ForegroundColor DarkGray }
    exit 1
}

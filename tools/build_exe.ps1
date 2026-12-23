<#
.SYNOPSIS
    Construit le dossier autonome target/dist/JumpQuest contenant JumpQuest.exe (JDK 25 + jpackage).
.DESCRIPTION
    Usage depuis la racine du depot :
        powershell -ExecutionPolicy Bypass -File tools/build_exe.ps1
#>
Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$Root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$TargetDir = Join-Path $Root "target"
$ClassesDir = Join-Path $TargetDir "jpackage-classes"
$InputDir = Join-Path $TargetDir "jpackage-input"
$DistDir = Join-Path $TargetDir "dist"
$AppDir = Join-Path $DistDir "JumpQuest"
$IconPath = Join-Path $TargetDir "jumpquest.ico"

# 1. Trouver les outils du JDK 25 (javac, jar, jpackage)
$JdkBin = $null
if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\jpackage.exe"))) {
    $JdkBin = Join-Path $env:JAVA_HOME "bin"
} else {
    $Found = Get-Command jpackage.exe -ErrorAction SilentlyContinue
    if ($Found) {
        $JdkBin = Split-Path $Found.Source -Parent
    } else {
        $Adoptium = Get-ChildItem "C:\Program Files\Eclipse Adoptium\jdk-25*" -Directory -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending | Select-Object -First 1
        if ($Adoptium) { $JdkBin = Join-Path $Adoptium.FullName "bin" }
    }
}
if (-not $JdkBin -or -not (Test-Path (Join-Path $JdkBin "jpackage.exe"))) {
    throw "jpackage.exe introuvable. Installe JDK 25 ou definis JAVA_HOME."
}

$Javac = Join-Path $JdkBin "javac.exe"
$JarTool = Join-Path $JdkBin "jar.exe"
$JPackage = Join-Path $JdkBin "jpackage.exe"
Write-Host "JDK utilise : $JdkBin"

# 2. Verifier les JARs JavaFX Windows et SQLite dans le cache Maven local
$M2 = Join-Path $env:USERPROFILE ".m2\repository"
$DepJars = @(
    (Join-Path $M2 "org\openjfx\javafx-base\25.0.2\javafx-base-25.0.2-win.jar"),
    (Join-Path $M2 "org\openjfx\javafx-graphics\25.0.2\javafx-graphics-25.0.2-win.jar"),
    (Join-Path $M2 "org\openjfx\javafx-controls\25.0.2\javafx-controls-25.0.2-win.jar"),
    (Join-Path $M2 "org\openjfx\javafx-fxml\25.0.2\javafx-fxml-25.0.2-win.jar"),
    (Join-Path $M2 "org\openjfx\javafx-media\25.0.2\javafx-media-25.0.2-win.jar"),
    (Join-Path $M2 "org\xerial\sqlite-jdbc\3.51.3.0\sqlite-jdbc-3.51.3.0.jar")
)
foreach ($jar in $DepJars) {
    if (-not (Test-Path $jar)) {
        throw "Dependance Maven absente : $jar (lance d'abord 'mvn verify' pour la telecharger)."
    }
}

# 3. Nettoyer et preparer les dossiers de travail dans target/
foreach ($dir in @($ClassesDir, $InputDir, $AppDir)) {
    if (Test-Path $dir) { Remove-Item $dir -Recurse -Force }
}
New-Item -ItemType Directory -Force -Path $ClassesDir, $InputDir, $DistDir | Out-Null

# 4. Compiler les sources Java 25 et copier les ressources
$JavaSources = Get-ChildItem (Join-Path $Root "src\main\java") -Recurse -Filter *.java | ForEach-Object { $_.FullName }
$CompileCp = ($DepJars -join ";")
& $Javac --release 25 -encoding UTF-8 -cp $CompileCp -d $ClassesDir @JavaSources
if ($LASTEXITCODE -ne 0) { throw "Echec de compilation javac." }

Copy-Item (Join-Path $Root "src\main\resources\*") $ClassesDir -Recurse -Force

# 5. Copier les JARs de dependances dans target/jpackage-input/
$JarNames = @()
foreach ($jar in $DepJars) {
    Copy-Item $jar $InputDir -Force
    $JarNames += (Split-Path $jar -Leaf)
}

# 6. Construire platformer.jar avec MANIFEST.MF conforme (lignes <= 72 octets)
$ManifestFile = Join-Path $TargetDir "jpackage-manifest.mf"
$CpLine = "Class-Path: " + ($JarNames -join "`r`n ")
$ManifestText = @(
    "Manifest-Version: 1.0",
    "Main-Class: io.github.raherinjaka.platformer.Launcher",
    $CpLine,
    ""
) -join "`r`n"
[System.IO.File]::WriteAllText($ManifestFile, $ManifestText, [System.Text.UTF8Encoding]::new($false))

$MainJar = Join-Path $InputDir "platformer.jar"
& $JarTool --create --file $MainJar --manifest $ManifestFile -C $ClassesDir .
if ($LASTEXITCODE -ne 0) { throw "Echec creation platformer.jar." }

# 7. Generer jumpquest.ico depuis le heros (si Python + Pillow disponibles)
$Python = Get-Command python -ErrorAction SilentlyContinue
$HasIcon = $false
if ($Python) {
    $IconScript = @"
from PIL import Image
im = Image.open(r'$Root\src\main\resources\sprites\player.png').convert('RGBA').crop((0, 0, 16, 16))
px = im.load()
for y in range(16):
    for x in range(16):
        r, g, b, a = px[x, y]
        if (r, g, b) == (255, 0, 255):
            px[x, y] = (0, 0, 0, 0)
im.resize((256, 256), Image.NEAREST).save(
    r'$IconPath',
    format='ICO',
    sizes=[(16, 16), (32, 32), (48, 48), (64, 64), (256, 256)]
)
"@
    $TmpPy = Join-Path $TargetDir "make_ico.py"
    [System.IO.File]::WriteAllText($TmpPy, $IconScript, [System.Text.UTF8Encoding]::new($false))
    try {
        & python $TmpPy
        if ($LASTEXITCODE -eq 0 -and (Test-Path $IconPath)) { $HasIcon = $true }
    } catch { }
    Remove-Item $TmpPy -Force -ErrorAction SilentlyContinue
}

# 8. Lancer jpackage en type app-image (dossier autonome sans WiX)
$JPackageArgs = @(
    "--type", "app-image",
    "--name", "JumpQuest",
    "--app-version", "1.0.0",
    "--vendor", "RAHERINJAKA Toky Tambiniaina",
    "--description", "Jump-Quest - Platformer 2D (JavaFX + SQLite)",
    "--input", $InputDir,
    "--main-jar", "platformer.jar",
    "--main-class", "io.github.raherinjaka.platformer.Launcher",
    "--java-options", "--enable-native-access=ALL-UNNAMED",
    "--add-modules", "java.base,java.desktop,java.logging,java.naming,java.scripting,java.sql,java.xml,jdk.jfr,jdk.unsupported",
    "--dest", $DistDir
)
if ($HasIcon) {
    $JPackageArgs += @("--icon", $IconPath)
}

Write-Host "Creation de $AppDir\JumpQuest.exe ..."
& $JPackage @JPackageArgs
if ($LASTEXITCODE -ne 0) { throw "Echec jpackage." }

Write-Host "OK : $AppDir\JumpQuest.exe pret."

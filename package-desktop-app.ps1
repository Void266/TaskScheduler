$ErrorActionPreference = "Stop"

$projectDirectory = Split-Path -Parent $MyInvocation.MyCommand.Path
$targetDirectory = Join-Path $projectDirectory "target"
$inputDirectory = Join-Path $targetDirectory "desktop-app-input"
$dependencyDirectory = Join-Path $inputDirectory "lib"
$builtDependencies = Join-Path $targetDirectory "dependency"
$outputRoot = Join-Path $projectDirectory "dist"
$appImageDirectory = Join-Path $outputRoot "TaskScheduler"
$mainJar = "task-scheduler-1.0.0.jar"
$logoIcon = Join-Path $projectDirectory "src\main\resources\com\mycompany\taskscheduler\logo\Logo.ico"

$mavenCommand = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if ($null -eq $mavenCommand) { $mavenCommand = Get-Command mvn -ErrorAction SilentlyContinue }
if ($null -ne $mavenCommand) {
    $mavenPath = $mavenCommand.Source
} else {
    $bundledMaven = Join-Path $env:USERPROFILE "Desktop\All files\netbeans\java\maven\bin\mvn.cmd"
    if (-not (Test-Path -LiteralPath $bundledMaven)) { throw "Maven was not found. Run this script from a machine with Maven installed." }
    $mavenPath = $bundledMaven
}

$jdkDirectory = $env:JAVA_HOME
if ([string]::IsNullOrWhiteSpace($jdkDirectory) -or -not (Test-Path -LiteralPath (Join-Path $jdkDirectory "bin\jpackage.exe"))) {
    $jdkDirectory = Join-Path $env:ProgramFiles "Java\jdk-25.0.4.1"
}
$jpackage = Join-Path $jdkDirectory "bin\jpackage.exe"
if (-not (Test-Path -LiteralPath $jpackage)) { throw "jpackage.exe was not found. Install JDK 25 or set JAVA_HOME to a JDK that includes jpackage." }
if (-not (Test-Path -LiteralPath $logoIcon)) { throw "The Windows logo icon is missing: $logoIcon" }

$previousJavaHome = $env:JAVA_HOME
try {
    $env:JAVA_HOME = $jdkDirectory
    $copyDependencies = "-DoutputDirectory=$builtDependencies"
    & $mavenPath --no-transfer-progress clean package dependency:copy-dependencies -DincludeScope=runtime $copyDependencies
    if ($LASTEXITCODE -ne 0) { throw "Maven failed. Fix the build in NetBeans, then run this script again." }

    $appJar = Join-Path $targetDirectory $mainJar
    if (-not (Test-Path -LiteralPath $appJar)) { throw "The packaged application JAR was not created: $appJar" }
    $targetFullPath = [System.IO.Path]::GetFullPath($targetDirectory).TrimEnd([System.IO.Path]::DirectorySeparatorChar) + [System.IO.Path]::DirectorySeparatorChar
    foreach ($generatedPath in @($inputDirectory)) {
        $generatedFullPath = [System.IO.Path]::GetFullPath($generatedPath)
        if (-not $generatedFullPath.StartsWith($targetFullPath,[System.StringComparison]::OrdinalIgnoreCase)) { throw "Refusing to remove a path outside the project target directory: $generatedFullPath" }
    }
    if (Test-Path -LiteralPath $inputDirectory) { Remove-Item -LiteralPath $inputDirectory -Recurse -Force }
    New-Item -ItemType Directory -Path $dependencyDirectory -Force | Out-Null
    Copy-Item -LiteralPath $appJar -Destination (Join-Path $inputDirectory $mainJar)
    if (Test-Path -LiteralPath $builtDependencies) { Copy-Item -Path (Join-Path $builtDependencies "*.jar") -Destination $dependencyDirectory -Force }

    $expectedImage = [System.IO.Path]::GetFullPath((Join-Path $projectDirectory "dist\TaskScheduler"))
    if ([System.IO.Path]::GetFullPath($appImageDirectory) -ne $expectedImage) { throw "Unexpected app image path." }
    if (Test-Path -LiteralPath $appImageDirectory) {
        Get-ChildItem -LiteralPath $appImageDirectory -Recurse -Force -File | Where-Object { $_.IsReadOnly } | ForEach-Object { $_.IsReadOnly = $false }
        try { Remove-Item -LiteralPath $appImageDirectory -Recurse -Force }
        catch { throw "Close the TaskScheduler desktop app before replacing its package. $($_.Exception.Message)" }
    }
    New-Item -ItemType Directory -Path $outputRoot -Force | Out-Null
    if (-not (Get-ChildItem -LiteralPath $dependencyDirectory -Filter "*.jar")) { throw "No runtime dependency JARs were copied into $dependencyDirectory" }
    & $jpackage --type app-image --name TaskScheduler --app-version 1.0.0 --input $inputDirectory --main-jar $mainJar --main-class com.mycompany.taskscheduler.main.TaskSchedulerApplication --icon $logoIcon --dest $outputRoot
    if ($LASTEXITCODE -ne 0) { throw "jpackage could not create the Windows app image." }
    Get-ChildItem -LiteralPath $outputRoot -Recurse -Force -File | Where-Object { $_.IsReadOnly } | ForEach-Object { $_.IsReadOnly = $false }
} finally {
    $env:JAVA_HOME = $previousJavaHome
}

$appExecutable = Join-Path $appImageDirectory "TaskScheduler.exe"
if (-not (Test-Path -LiteralPath $appExecutable)) { throw "The packaged app launcher was not found: $appExecutable" }
$desktopDirectory = [Environment]::GetFolderPath("Desktop")
$shortcutPath = Join-Path $desktopDirectory "Task Scheduler.lnk"
$shell = New-Object -ComObject WScript.Shell
$shortcut = $shell.CreateShortcut($shortcutPath)
$shortcut.TargetPath = $appExecutable
$shortcut.WorkingDirectory = $appImageDirectory
$shortcut.IconLocation = "$appExecutable,0"
$shortcut.Description = "Task Scheduler"
$shortcut.Save()

Write-Host "Created the packaged app at: $appImageDirectory"
Write-Host "Created the desktop shortcut at: $shortcutPath"

$mavenVersion = "3.9.6"
$mavenDir = "$env:USERPROFILE\.m2\wrapper\dists\apache-maven-$mavenVersion-bin"
$mavenHome = "$mavenDir\apache-maven-$mavenVersion"
$zipPath = "$mavenDir\maven.zip"
$url = "https://archive.apache.org/dist/maven/maven-3/$mavenVersion/binaries/apache-maven-$mavenVersion-bin.zip"

New-Item -ItemType Directory -Force -Path $mavenDir | Out-Null

if (-not (Test-Path "$mavenHome\bin\mvn.cmd")) {
    Write-Host "Downloading Apache Maven $mavenVersion from $url ..."
    Invoke-WebRequest -Uri $url -OutFile $zipPath -UseBasicParsing
    Write-Host "Extracting Maven..."
    Expand-Archive -Path $zipPath -DestinationPath $mavenDir -Force
    Write-Host "Maven installed at: $mavenHome"
} else {
    Write-Host "Maven already present at: $mavenHome"
}

Write-Host ""
Write-Host "Verifying Maven installation:"
& "$mavenHome\bin\mvn.cmd" --version

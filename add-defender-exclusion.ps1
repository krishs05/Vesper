# Run this script as Administrator to add the project to Windows Defender exclusions
# This will prevent Windows Defender from locking Gradle build files

$projectPath = "D:\Projects\AI-app"

Write-Host "Adding Windows Defender exclusion for: $projectPath" -ForegroundColor Yellow

try {
    Add-MpPreference -ExclusionPath $projectPath
    Write-Host "✓ Successfully added exclusion!" -ForegroundColor Green
    Write-Host "`nYou can now build the project without file locking issues." -ForegroundColor Green
    Write-Host "Run: .\gradlew.bat assembleDebug" -ForegroundColor Cyan
} catch {
    Write-Host "✗ Failed to add exclusion. Make sure you're running as Administrator!" -ForegroundColor Red
    Write-Host "Error: $_" -ForegroundColor Red
}

Write-Host "`nPress any key to exit..."
$null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")



function Show-DesignInfo($path, $label) {
    Write-Output "=== $label ==="
    $raw = Get-Content $path -Raw | ConvertFrom-Json
    $text = $raw.result.content[0].text | ConvertFrom-Json
    if ($text.designTheme) {
        $text.designTheme | ConvertTo-Json -Depth 5
    }
    if ($text.title) { Write-Output ("Title: " + $text.title) }
    if ($text.htmlCode) {
        Write-Output ("HTML length: " + $text.htmlCode.downloadUrl)
    }
    if ($text.screenshot) {
        Write-Output ("Screenshot: " + $text.screenshot.downloadUrl)
    }
    if ($text.screenMetadata) {
        $text.screenMetadata | ConvertTo-Json -Depth 3
    }
    Write-Output ""
}

Show-DesignInfo 'D:\AsanQuran\scripts\stitch_project.json' 'PROJECT'
Show-DesignInfo 'D:\AsanQuran\scripts\stitch_splash.json' 'SPLASH'
Show-DesignInfo 'D:\AsanQuran\scripts\stitch_landing.json' 'LANDING'
Show-DesignInfo 'D:\AsanQuran\scripts\stitch_language.json' 'LANGUAGE'

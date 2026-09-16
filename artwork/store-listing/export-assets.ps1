# Re-export the generated raster artwork at the requested delivery dimensions.
# No application assets are replaced by this script.
Add-Type -AssemblyName System.Drawing
$exports = @(
    @{ Name = 'app-icon'; Source = 'icon'; Width = 512; Height = 512; Limit = 1000000 },
    @{ Name = 'feature-banner'; Source = 'banner'; Width = 1024; Height = 500; Limit = 15000000 },
    @{ Name = 'screenshot-01-routines'; Source = 'screenshot-01-routines'; Width = 1080; Height = 1920; Limit = 15000000 },
    @{ Name = 'screenshot-02-agenda'; Source = 'screenshot-02-agenda'; Width = 1080; Height = 1920; Limit = 15000000 },
    @{ Name = 'screenshot-03-settings'; Source = 'screenshot-03-settings'; Width = 1080; Height = 1920; Limit = 15000000 }
)
foreach ($export in $exports) {
    $sourcePath = Join-Path $PSScriptRoot ('source/generated-' + $export.Source + '.png')
    if (-not (Test-Path -LiteralPath $sourcePath)) { continue }
    $sourceImage = [System.Drawing.Image]::FromFile($sourcePath)
    $outputImage = [System.Drawing.Bitmap]::new($export.Width, $export.Height, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
    $graphics = [System.Drawing.Graphics]::FromImage($outputImage)
    try {
        $graphics.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality
        $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
        $graphics.DrawImage($sourceImage, [System.Drawing.Rectangle]::new(0, 0, $export.Width, $export.Height))
        $destination = Join-Path $PSScriptRoot ($export.Name + '.png')
        $outputImage.Save($destination, [System.Drawing.Imaging.ImageFormat]::Png)
        $file = Get-Item -LiteralPath $destination
        if ($file.Length -ge $export.Limit) { throw "Export exceeds file-size limit: $destination" }
        Write-Output ("{0}: {1} x {2}, {3} bytes" -f $file.Name, $export.Width, $export.Height, $file.Length)
    } finally {
        $graphics.Dispose()
        $outputImage.Dispose()
        $sourceImage.Dispose()
    }
}

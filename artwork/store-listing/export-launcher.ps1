# Package the approved store artwork as Android launcher resources.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$res = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '../../app/src/main/res'))
$source = [Drawing.Bitmap]::new((Join-Path $PSScriptRoot 'app-icon.png'))
function Export-Resized($image, $size, $destination) {
    $bitmap = [Drawing.Bitmap]::new($size, $size)
    $graphics = [Drawing.Graphics]::FromImage($bitmap)
    try {
        $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $graphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::HighQuality
        $graphics.DrawImage($image, [Drawing.Rectangle]::new(0, 0, $size, $size))
        $bitmap.Save($destination, [Drawing.Imaging.ImageFormat]::Png)
    } finally { $graphics.Dispose(); $bitmap.Dispose() }
}
try {
    foreach ($density in @(@('mdpi',48), @('hdpi',72), @('xhdpi',96), @('xxhdpi',144), @('xxxhdpi',192))) {
        $directory = Join-Path $res ('mipmap-' + $density[0])
        foreach ($name in @('ic_launcher', 'ic_launcher_round')) {
            Export-Resized $source $density[1] (Join-Path $directory ($name + '.png'))
            $old = Join-Path $directory ($name + '.webp')
            if (Test-Path -LiteralPath $old) { Remove-Item -LiteralPath $old }
        }
    }
    # Recover the white mark's alpha from the near-zero red channel of the
    # blue background, suppressing background compression noise.
    $mark = [Drawing.Bitmap]::new($source.Width, $source.Height)
    for ($y = 0; $y -lt $source.Height; $y++) {
        for ($x = 0; $x -lt $source.Width; $x++) {
            $alpha = [int][Math]::Min(255, [Math]::Max(0, ($source.GetPixel($x,$y).R - 20) * 255 / 235))
            $mark.SetPixel($x,$y,[Drawing.Color]::FromArgb($alpha,255,255,255))
        }
    }
    # 432 px represents 108 dp at xxxhdpi. The mark is about 53 dp wide,
    # fitting within the 66 dp safe circle used by adaptive launcher masks.
    $layer = [Drawing.Bitmap]::new(432,432)
    $graphics = [Drawing.Graphics]::FromImage($layer)
    try {
        $graphics.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $graphics.PixelOffsetMode = [Drawing.Drawing2D.PixelOffsetMode]::HighQuality
        $graphics.DrawImage($mark,[Drawing.Rectangle]::new(56,56,320,320))
        $directory = Join-Path $res 'drawable-nodpi'
        New-Item -ItemType Directory -Force -Path $directory | Out-Null
        $layer.Save((Join-Path $directory 'ic_launcher_foreground.png'),[Drawing.Imaging.ImageFormat]::Png)
    } finally { $graphics.Dispose(); $layer.Dispose(); $mark.Dispose() }
} finally { $source.Dispose() }

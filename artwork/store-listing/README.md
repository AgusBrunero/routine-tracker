# Routine Tracker — store artwork

Five final PNG assets, generated with the built-in image_gen tool and exported at exact delivery dimensions. The source screenshots and generated originals are retained in `source/`; `PROMPTS.md` contains the complete generation prompts. `export-assets.ps1` reproduces the final dimensions from the generated originals using high-quality raster resampling.

| Final file | Dimensions | Size |
|---|---|---|
| app-icon.png | 512 × 512 | See file properties; verified below 1,000,000 bytes |
| feature-banner.png | 1024 × 500 | Verified below 15,000,000 bytes |
| screenshot-01-routines.png | 1080 × 1920 | Portrait 9:16 |
| screenshot-02-agenda.png | 1080 × 1920 | Portrait 9:16 |
| screenshot-03-settings.png | 1080 × 1920 | Portrait 9:16 |

The icon combines a repeating loop with a checkmark. The campaign uses cobalt blue, white, and dark navy, with angled Android phones based on the supplied screenshots. Marketing copy covers routine management, checkbox/numeric/rating logging, and personalization. The phone mockups are AI-generated representations of the reference screens.

The Android launcher now uses this same loop/checkmark design. Run `export-launcher.ps1` to regenerate density-specific launcher PNGs and the transparent adaptive foreground from `app-icon.png`. The adaptive foreground also supplies the monochrome icon for themed launchers; its mark fits inside the adaptive safe zone. The blue background is defined in `app/src/main/res/drawable/ic_launcher_background.xml`. Both manifest icon entries use these resources.

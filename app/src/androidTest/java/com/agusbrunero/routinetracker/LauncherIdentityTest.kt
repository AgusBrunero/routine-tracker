package com.agusbrunero.routinetracker

import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LauncherIdentityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun launcherUsesStoreNameAndAdaptiveArtworkInBothLanguages() {
        val manager = context.packageManager
        val launcher = requireNotNull(manager.getLaunchIntentForPackage(context.packageName))
        assertEquals(ComponentName(context, MainActivity::class.java), launcher.component)
        val activity = manager.getActivityInfo(requireNotNull(launcher.component), 0)
        assertEquals("Routine Tracker", activity.loadLabel(manager).toString())
        for (language in listOf("en", "es")) {
            val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(language)) }
            assertEquals("Routine Tracker", context.createConfigurationContext(config).getString(R.string.app_name))
        }

        val installed = activity.loadIcon(manager)
        assertTrue(installed is AdaptiveIconDrawable)
        val expected = requireNotNull(context.getDrawable(R.mipmap.ic_launcher))
        val round = requireNotNull(context.getDrawable(R.mipmap.ic_launcher_round))
        val size = expected.intrinsicWidth
        fun render(icon: android.graphics.drawable.Drawable): Bitmap {
            val image = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            icon.setBounds(0, 0, size, size)
            icon.draw(Canvas(image))
            return image
        }
        val artwork = render(expected)
        assertTrue(artwork.sameAs(render(round)))
        assertTrue(artwork.sameAs(render(installed)))
    }
}

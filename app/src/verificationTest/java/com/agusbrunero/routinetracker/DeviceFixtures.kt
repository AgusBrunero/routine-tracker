package com.agusbrunero.routinetracker

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.EntryPointAccessors
import java.util.Locale

internal val testApp: Context
    get() = ApplicationProvider.getApplicationContext<Context>().also {
        check(it.packageName == "com.agusbrunero.routinetracker.verification") {
            "Device journeys require the disposable installation"
        }
    }

internal val services: DeviceTestEntryPoint
    get() = EntryPointAccessors.fromApplication(testApp, DeviceTestEntryPoint::class.java)

internal fun stringsFor(language: String): Context {
    val config = Configuration(testApp.resources.configuration)
    config.setLocale(Locale.forLanguageTag(language))
    return testApp.createConfigurationContext(config)
}

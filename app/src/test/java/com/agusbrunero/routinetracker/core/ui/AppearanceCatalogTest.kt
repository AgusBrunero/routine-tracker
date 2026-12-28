package com.agusbrunero.routinetracker.core.ui

import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceCatalogTest {
    @Test fun searchMatchesAllWordsIgnoringAccentsCaseAndSpacing() {
        fun icons(query: String) = iconCatalog.values.filter { it.keywords.matchesAll(searchTerms(query)) }.map { it.icon }
        fun banners(query: String) = bannerCatalog.values.filter { it.keywords.matchesAll(searchTerms(query)) }.map { it.banner }

        assertEquals(RoutineIcon.entries, icons("  "))
        assertEquals(RoutineBanner.entries, banners(""))
        assertEquals(listOf(RoutineIcon.MUSIC), icons(" MÚSICA "))
        assertEquals(listOf(RoutineIcon.BIKE), icons("directions_bike"))
        assertEquals(listOf(RoutineBanner.PARK_RIDE), banners("Árboles    BICI"))
        assertEquals(listOf(RoutineBanner.PARK_RIDE), banners("park cycling"))
        assertEquals(listOf(RoutineBanner.INDIGO), banners("indigo"))
        assertEquals(emptyList<RoutineIcon>(), icons("ciclismo piano"))
    }
}

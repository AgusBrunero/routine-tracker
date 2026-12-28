package com.agusbrunero.routinetracker.core.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.ui.theme.BannerColors
import java.text.Normalizer

internal data class IconChoice(
    val icon: RoutineIcon,
    @DrawableRes val drawable: Int,
    @StringRes val label: Int,
    val keywords: String
)

internal data class BannerChoice(
    val banner: RoutineBanner,
    @StringRes val label: Int,
    val keywords: String,
    val color: Color? = null,
    @DrawableRes val artwork: Int? = null
)

internal val iconCatalog = listOf(
    IconChoice(RoutineIcon.BIKE, R.drawable.ic_directions_bike, R.string.icon_bike,
        "bici bicicleta ciclismo pedalear paseo deporte bike bicycle cycling ride sport directions_bike"),
    IconChoice(RoutineIcon.RUN, R.drawable.ic_directions_run, R.string.icon_run,
        "correr trote atletismo deporte running jogging sport directions_run"),
    IconChoice(RoutineIcon.WEIGHTS, R.drawable.ic_fitness_center, R.string.icon_weights,
        "pesas gym gimnasio ejercicio fuerza deporte weights workout fitness sport fitness_center"),
    IconChoice(RoutineIcon.WALK, R.drawable.ic_directions_walk, R.string.icon_walk,
        "caminar paseo viajar pasos walking steps hike directions_walk"),
    IconChoice(RoutineIcon.BOOK, R.drawable.ic_menu_book, R.string.icon_book,
        "lectura libro estudiar leer book reading study menu_book"),
    IconChoice(RoutineIcon.MUSIC, R.drawable.ic_music_note, R.string.icon_music,
        "musica tocar guitarra piano music song listen music_note"),
    IconChoice(RoutineIcon.WATER, R.drawable.ic_water_drop, R.string.icon_water,
        "agua hidratacion beber tomar water hydration drink water_drop"),
    IconChoice(RoutineIcon.BED, R.drawable.ic_bedtime, R.string.icon_bed,
        "dormir luna descanso noche sleep night rest moon bedtime"),
    IconChoice(RoutineIcon.HEART, R.drawable.ic_favorite, R.string.icon_heart,
        "salud corazon amor vida health heart love favorite"),
    IconChoice(RoutineIcon.FOOD, R.drawable.ic_restaurant, R.string.icon_food,
        "comida cocinar comer alimentacion food meals cooking eat restaurant"),
    IconChoice(RoutineIcon.BRUSH, R.drawable.ic_palette, R.string.icon_brush,
        "pintar pintura arte dibujo dibujar creatividad painting art drawing palette"),
    IconChoice(RoutineIcon.NATURE, R.drawable.ic_park, R.string.icon_nature,
        "plaza naturaleza parque arbol planta aire libre nature park tree garden")
).associateBy { it.icon }

internal val bannerCatalog = listOf(
    BannerChoice(RoutineBanner.BLUE, R.string.color_blue, "azul fuerte blue rey royal cobalto", BannerColors.Blue),
    BannerChoice(RoutineBanner.SKY, R.string.color_sky, "azul cielo sky blue cyan celeste", BannerColors.Sky),
    BannerChoice(RoutineBanner.TEAL, R.string.color_teal, "mar turquesa teal aqua agua", BannerColors.Teal),
    BannerChoice(RoutineBanner.GREEN, R.string.color_green, "green verde bosque forest esmeralda", BannerColors.Green),
    BannerChoice(RoutineBanner.LIME, R.string.color_lime, "green verde lima lime grass", BannerColors.Lime),
    BannerChoice(RoutineBanner.YELLOW, R.string.color_yellow, "yellow gold sol amarillo dorado", BannerColors.Yellow),
    BannerChoice(RoutineBanner.ORANGE, R.string.color_orange, "naranja mandarina orange peach", BannerColors.Orange),
    BannerChoice(RoutineBanner.CORAL, R.string.color_coral, "red coral rojo salmon", BannerColors.Coral),
    BannerChoice(RoutineBanner.PINK, R.string.color_pink, "rosa pink fucsia magenta", BannerColors.Pink),
    BannerChoice(RoutineBanner.PURPLE, R.string.color_purple, "violeta morado purple lila violet", BannerColors.Purple),
    BannerChoice(RoutineBanner.INDIGO, R.string.color_indigo, "azul oscuro blue indigo navy", BannerColors.Indigo),
    BannerChoice(RoutineBanner.SLATE, R.string.color_slate, "gris gray grey pizarra slate negro black", BannerColors.Slate),
    BannerChoice(RoutineBanner.PARK_RIDE, R.string.appearance_park,
        "en bici por la plaza bicicleta ciclismo pedalear paseo parque arboles deporte aire libre cycling in the park bike bicycle trees outdoors sport",
        artwork = R.drawable.banner_park_ride),
    BannerChoice(RoutineBanner.PHOTO, R.string.appearance_photo,
        "galeria elegir una foto seleccionada fotos imagen imagenes gallery selected photo picture image")
).associateBy { it.banner }

private val accents = Regex("\\p{M}+")
private val spaces = Regex("\\s+")

// Keywords are indexed in lowercase without accents, in both languages.
internal fun searchTerms(query: String): List<String> =
    Normalizer.normalize(query.trim().lowercase(), Normalizer.Form.NFD)
        .replace(accents, "").split(spaces).filter(String::isNotEmpty)

internal fun String.matchesAll(terms: List<String>): Boolean = terms.all { it in this }

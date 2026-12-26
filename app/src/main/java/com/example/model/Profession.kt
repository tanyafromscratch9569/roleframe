package com.example.model

import android.graphics.Bitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.ScubaDiving
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.ui.graphics.vector.ImageVector

data class Profession(
    val id: String,
    val title: String,
    val shortRole: String,
    val settingHint: String,
    val promptScene: String,
    val icon: ImageVector,
)

data class ProfessionPack(
    val id: String,
    val label: String,
    val professionIds: List<String>,
)

object ProfessionCatalog {
    val all: List<Profession> = listOf(
        Profession(
            id = "architect",
            title = "Architect",
            shortRole = "Design Studio",
            settingHint = "Sunlit drafting room & scale models",
            promptScene = "an accomplished architect wearing a refined dark charcoal knit turtleneck beneath a tailored matte blazer, standing inside a warm sunlit architectural studio with architectural wooden scale models and soft paper drawings softly blurred behind them, holding a subtle rolled blueprint naturally at waist level, warm side window light",
            icon = Icons.Rounded.Architecture
        ),
        Profession(
            id = "surgeon",
            title = "Surgeon",
            shortRole = "Medical Center",
            settingHint = "Modern hospital corridor & scrubs",
            promptScene = "a compassionate, experienced surgeon wearing neatly fitted ceil-blue medical scrubs with a classic stethoscope draped naturally around their neck, standing in a calm modern hospital corridor with soft warm daylight and clean glass architecture gently blurred in the background, warm reassuring slight smile",
            icon = Icons.Rounded.MedicalServices
        ),
        Profession(
            id = "chef",
            title = "Executive Chef",
            shortRole = "Artisanal Kitchen",
            settingHint = "Warm copper kitchen & soft flame glow",
            promptScene = "a passionate executive chef wearing a crisp ivory double-breasted chef jacket with rolled sleeves and subtle natural fabric creases, photographed inside an intimate artisanal restaurant kitchen with warm brass cookware, herbs, and soft golden stove light glowing out of focus behind them, authentic relaxed smile",
            icon = Icons.Rounded.Restaurant
        ),
        Profession(
            id = "pilot",
            title = "Airline Pilot",
            shortRole = "Flight Deck",
            settingHint = "Golden-hour cockpit & captain uniform",
            promptScene = "a calm, confident commercial airline captain wearing a tailored dark navy pilot shirt and crisp uniform jacket with subtle gold epaulet stripes and an aviation headset resting lightly around their collar, photographed near the cockpit windows during warm golden-hour sunset with soft runway sky glow in the background",
            icon = Icons.Rounded.Flight
        ),
        Profession(
            id = "artist",
            title = "Fine Artist",
            shortRole = "Loft Atelier",
            settingHint = "Daylight studio, canvas & linen apron",
            promptScene = "a soulful contemporary fine artist wearing a soft textured linen apron over a relaxed natural cotton shirt with faint realistic dabs of muted oil paint, standing inside a sun-drenched loft art studio surrounded by warm wooden easels, stretched canvases, and north-facing tall windows in creamy bokeh",
            icon = Icons.Rounded.Palette
        ),
        Profession(
            id = "astronaut",
            title = "Astronaut",
            shortRole = "Orbital Module",
            settingHint = "Flight suit & Earth horizon window",
            promptScene = "a poised astronaut wearing a realistic tailored cobalt-blue aerospace flight suit with subtle unbranded mission patches and structured collar seams, photographed inside an orbital spacecraft observation module with soft curved blue Earth horizon light gently illuminating their face and natural reflections",
            icon = Icons.Rounded.RocketLaunch
        ),
        Profession(
            id = "marine_biologist",
            title = "Marine Biologist",
            shortRole = "Ocean Research",
            settingHint = "Coastal deck & sunlit turquoise sea",
            promptScene = "a grounded marine biologist wearing a weathered olive field jacket over a breathable navy crew shirt with binoculars loosely strapped across one shoulder, photographed on a wooden ocean research vessel deck during soft late-afternoon coastal light with gentle sea spray and misty horizon bokeh",
            icon = Icons.Rounded.ScubaDiving
        ),
        Profession(
            id = "film_director",
            title = "Film Director",
            shortRole = "Cinema Set",
            settingHint = "Warm backlit soundstage & lens bokeh",
            promptScene = "a thoughtful independent film director wearing a timeless textured suede overshirt over a soft black tee, standing on a cinematic soundstage with warm tungsten key lights, camera matte box silhouettes, and soft atmospheric haze deeply blurred behind them, calm creative gaze",
            icon = Icons.Rounded.Movie
        ),
        Profession(
            id = "cellist",
            title = "Concert Cellist",
            shortRole = "Symphony Hall",
            settingHint = "Warm wooden hall & concert stage",
            promptScene = "an expressive concert cellist in refined timeless black evening concert attire, holding the wooden neck of a warm amber-varnished cello gracefully beside them inside a softly lit wood-paneled symphony hall with distant golden stage lights blurred into creamy circles",
            icon = Icons.Rounded.MusicNote
        ),
        Profession(
            id = "roboticist",
            title = "Robotics Engineer",
            shortRole = "R&D Lab",
            settingHint = "Precision workshop & warm desk glow",
            promptScene = "an inventive robotics engineer wearing a smart slate utility jacket over a clean oxford shirt, photographed in a modern sunlit robotics workshop with precision brushed aluminum components, warm desk lamps, and sleek prototype arms gently blurred behind them",
            icon = Icons.Rounded.PrecisionManufacturing
        ),
        Profession(
            id = "barista",
            title = "Coffee Roaster",
            shortRole = "Specialty Cafe",
            settingHint = "Espresso steam & walnut bar",
            promptScene = "a welcoming master coffee roaster wearing a dark espresso canvas apron over a rolled-sleeve chambray shirt, standing behind a warm walnut specialty coffee bar with softly blurred copper espresso machine steam and sunlit cafe plants, genuine approachable smile",
            icon = Icons.Rounded.Coffee
        ),
        Profession(
            id = "watchmaker",
            title = "Horologist",
            shortRole = "Atelier Bench",
            settingHint = "Brass loupe & warm workbench light",
            promptScene = "a meticulous master watchmaker wearing a crisp tailored neutral cotton work coat over a warm knit vest with a classic brass jeweler's loupe resting neatly on their forehead or beside the desk, photographed at an oak horology workbench under warm intimate tungsten lamp glow",
            icon = Icons.Rounded.Watch
        ),
        Profession(
            id = "botanist",
            title = "Botanist",
            shortRole = "Glasshouse",
            settingHint = "Misty greenhouse & emerald foliage",
            promptScene = "a serene botanist wearing a natural sage utility shirt and light woven apron, standing inside a historic sunlit Victorian glasshouse filled with lush green ferns, terracotta pots, and soft morning condensation diffused through tall glass panes",
            icon = Icons.Rounded.LocalFlorist
        ),
        Profession(
            id = "librarian",
            title = "Archivist",
            shortRole = "Grand Library",
            settingHint = "Tall oak shelves & golden reading light",
            promptScene = "a warm, scholarly rare-book archivist wearing a textured oatmeal tweed cardigan over a soft collared shirt, standing in a quiet historic wooden library illuminated by brass desk lamps and tall sunlit arched windows with richly bound books softly blurred behind",
            icon = Icons.Rounded.MenuBook
        ),
        Profession(
            id = "photographer",
            title = "Photojournalist",
            shortRole = "Golden Street",
            settingHint = "Vintage camera & sunlit city alley",
            promptScene = "an authentic editorial photojournalist wearing a soft weathered khaki field jacket with a classic black rangefinder camera hanging naturally on a woven leather strap across their chest, photographed outdoors during late golden hour along a warmly lit European cobblestone street in natural shallow depth of field",
            icon = Icons.Rounded.AutoAwesome
        ),
    )

    val packs: List<ProfessionPack> = listOf(
        ProfessionPack(
            id = "classic",
            label = "Classic 5",
            professionIds = listOf("architect", "surgeon", "chef", "pilot", "artist")
        ),
        ProfessionPack(
            id = "visionary",
            label = "Visionary 5",
            professionIds = listOf("astronaut", "marine_biologist", "film_director", "cellist", "roboticist")
        ),
        ProfessionPack(
            id = "heritage",
            label = "Craft 5",
            professionIds = listOf("barista", "watchmaker", "botanist", "librarian", "photographer")
        ),
    )

    fun byId(id: String): Profession? = all.firstOrNull { it.id == id }

    fun defaultFive(): List<Profession> =
        packs.first().professionIds.mapNotNull(::byId)

    fun buildRealisticPrompt(profession: Profession): String = """
Create an ultra-realistic, deeply humanized editorial photograph transforming the exact person from the reference photo into ${profession.promptScene}.

STRICT IDENTITY & REALISM RULES:
- Preserve the EXACT same face and identity from the uploaded photo: identical eye shape, nose, mouth, jawline, skin tone, natural eyebrows, approximate age, hair color and texture, and any glasses or facial hair.
- Render truly natural human skin texture with realistic micro-pores, subtle natural expression lines, soft catchlights in the eyes, and authentic imperfections. Avoid any plastic, airbrushed, waxy, CGI, or AI-smooth look.
- Natural candid human expression—warm, grounded, relaxed, and alive, looking naturally toward or slightly off camera.
- Shot on a full-frame 35mm camera with an 85mm f/1.8 lens, gentle natural film grain, true-to-life dynamic range, authentic fabric weaves, and believable ambient lighting matching the environment.
- Centered head-and-shoulders to upper-torso portrait composition with comfortable headroom so the face is framed naturally inside a 1:1 square crop.
- Absolutely no text, no readable name badges, no watermarks, no borders, no split screens, no distorted hands or extra limbs.
""".trimIndent()
}

sealed interface SlotStatus {
    data object Idle : SlotStatus
    data object Generating : SlotStatus
    data class Success(
        val bitmap: Bitmap,
        val isSavedToGallery: Boolean = false,
    ) : SlotStatus
    data class Error(val message: String) : SlotStatus
}

data class PortraitSlot(
    val profession: Profession,
    val status: SlotStatus = SlotStatus.Idle,
)

data class SavedCollection(
    val id: String,
    val createdAtMillis: Long,
    val title: String,
    val professionTitles: List<String>,
    val imagePaths: List<String>,
    val originalPath: String?,
)

enum class AppScreen {
    Studio,
    Results,
    Archive,
}

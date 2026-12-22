package com.shivavashi.prana.feature.lotus

import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.section_blue
import com.shivavashi.prana.feature.lotus.generated.resources.section_blue_meaning
import com.shivavashi.prana.feature.lotus.generated.resources.section_blue_title
import com.shivavashi.prana.feature.lotus.generated.resources.section_red
import com.shivavashi.prana.feature.lotus.generated.resources.section_red_meaning
import com.shivavashi.prana.feature.lotus.generated.resources.section_red_title
import com.shivavashi.prana.feature.lotus.generated.resources.section_violet
import com.shivavashi.prana.feature.lotus.generated.resources.section_violet_meaning
import com.shivavashi.prana.feature.lotus.generated.resources.section_violet_title
import com.shivavashi.prana.feature.lotus.generated.resources.section_yellow
import com.shivavashi.prana.feature.lotus.generated.resources.section_yellow_meaning
import com.shivavashi.prana.feature.lotus.generated.resources.section_yellow_title
import com.shivavashi.prana.model.PondSection
import org.jetbrains.compose.resources.StringResource

/** A section in words: its colour, its colour and chakra, and what the chakra stands for. */
internal class SectionTexts(val name: StringResource, val title: StringResource, val meaning: StringResource)

internal val PondSection.texts: SectionTexts
    get() = when (this) {
        PondSection.RED ->
            SectionTexts(Res.string.section_red, Res.string.section_red_title, Res.string.section_red_meaning)
        PondSection.YELLOW ->
            SectionTexts(Res.string.section_yellow, Res.string.section_yellow_title, Res.string.section_yellow_meaning)
        PondSection.BLUE ->
            SectionTexts(Res.string.section_blue, Res.string.section_blue_title, Res.string.section_blue_meaning)
        PondSection.VIOLET ->
            SectionTexts(Res.string.section_violet, Res.string.section_violet_title, Res.string.section_violet_meaning)
    }

/** Stable tags for UI tests. */
object LotusTags {
    const val POND = "lotus_pond"
    const val SUMMARY = "lotus_summary"
    const val EDIT_FIELD = "lotus_edit_field"
    fun section(section: PondSection) = "lotus_section_${section.name}"
}

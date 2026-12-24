package com.shivavashi.prana.feature.lotus

import com.shivavashi.prana.feature.lotus.generated.resources.Res
import com.shivavashi.prana.feature.lotus.generated.resources.section_blue
import com.shivavashi.prana.feature.lotus.generated.resources.section_red
import com.shivavashi.prana.feature.lotus.generated.resources.section_violet
import com.shivavashi.prana.feature.lotus.generated.resources.section_yellow
import com.shivavashi.prana.model.PondSection
import org.jetbrains.compose.resources.StringResource

/** The section's colour in words. */
internal val PondSection.label: StringResource
    get() = when (this) {
        PondSection.RED -> Res.string.section_red
        PondSection.YELLOW -> Res.string.section_yellow
        PondSection.BLUE -> Res.string.section_blue
        PondSection.VIOLET -> Res.string.section_violet
    }

/** Stable tags for UI tests. */
object LotusTags {
    const val POND = "lotus_pond"
    const val SUMMARY = "lotus_summary"
    const val EDIT_FIELD = "lotus_edit_field"
    fun section(section: PondSection) = "lotus_section_${section.name}"
}

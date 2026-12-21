package com.invoice.oneclick.util

/**
 * Single source of truth for the 10 invoice templates.
 * Used by both the Template Picker screen and the PDF generator, so a template id
 * shown in the picker always maps to the same layout in the generated PDF.
 */
object InvoiceTemplates {

    /** Distinct page structures. Each template uses a different one. */
    enum class Layout {
        BANNER,   // full-width colored banner header, filled table header
        CLASSIC,  // no color fill, double rule, fully boxed table
        MINIMAL,  // airy split header, hairline rows, no fills
        SIDEBAR,  // vertical accent bar on the left, tinted metadata box
        BAND,     // white top with a colored band holding invoice meta, zebra rows
        STRIP,    // thin top strip, pill badges, accent-colored table text
        GRID,     // short banner with full grid lines and full-width total bar
        DARK,     // dark header block, dark table header, monospace amounts
        ROUNDED,  // inset rounded header card and rounded table/total cards
        BOLD      // thick top/bottom bars, oversized INVOICE title, uppercase labels
    }

    data class Template(
        val id: String,
        val name: String,
        val description: String,
        /** ARGB color, e.g. 0xFFA00000. */
        val accent: Long,
        val layout: Layout
    )

    val all: List<Template> = listOf(
        Template("modern", "1. Modern Header", "Full colored top banner header with white typography", 0xFFA00000, Layout.BANNER),
        Template("classic", "2. Classic Boxed", "Traditional formal statement style with boxed outlines", 0xFF212121, Layout.CLASSIC),
        Template("minimal", "3. Minimalist Split", "Airy white space with split dual-column header", 0xFF607D8B, Layout.MINIMAL),
        Template("executive", "4. Executive Sidebar", "Left vertical accent sidebar with structured metadata", 0xFF1A237E, Layout.SIDEBAR),
        Template("emerald", "5. Emerald Corporate", "Fresh green band with zebra rows and boxed totals", 0xFF2E7D32, Layout.BAND),
        Template("sunset", "6. Sunset Creative", "Warm orange top strip and pill badges", 0xFFE65100, Layout.STRIP),
        Template("purple", "7. Royal Premium", "Royal purple banner and clean grid lines", 0xFF4A148C, Layout.GRID),
        Template("slate", "8. Slate Tech", "Dark slate header block, tech and SaaS format", 0xFF37474F, Layout.DARK),
        Template("teal", "9. Teal Ocean", "Rounded teal cards for modern agencies", 0xFF00796B, Layout.ROUNDED),
        Template("charcoal", "10. Charcoal Bold", "Strong charcoal bars and oversized bold title", 0xFF263238, Layout.BOLD)
    )

    const val DEFAULT_ID = "modern"

    /** Older builds saved "navy" for the executive template. */
    private val legacyIds = mapOf("navy" to "executive")

    fun byId(id: String?): Template {
        val key = id?.trim()?.lowercase().orEmpty()
        val resolved = legacyIds[key] ?: key
        return all.firstOrNull { it.id == resolved } ?: all.first { it.id == DEFAULT_ID }
    }

    fun isValid(id: String?): Boolean {
        val key = id?.trim()?.lowercase().orEmpty()
        return all.any { it.id == (legacyIds[key] ?: key) }
    }
}

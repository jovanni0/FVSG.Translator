package processors

/**
 * processes the Markdown content before it goes into the doc splitter.
 *
 * the changes are of type find-replace and aimed at resolving systematic problems in text that do not require complex
 * logic. they are:
 * - ellipses: in regular print, ellipsis are usually formed using periods, so they need to be condensed into the
 *             ellipsis character.
 */
class PreProcessor
{
    fun run(doc: String): String
    {
        return doc
            .ellipsisCondensation()
            .ellipsisSeparation()
            .periodRemoval()
    }


    /**
     * keeps the period for sentence ends only, so it can't split a sentence early:
     * - abbreviations lose their period (S3): `Mr. Smith` -> `Mr Smith`
     * - initials lose their periods (S4): `J. R. R. Tolkien` -> `J R R Tolkien`
     * - digit grouping uses the apostrophe and decimals the comma (S5): `12,345.6` -> `12'345,6`
     */
    private fun String.periodRemoval(): String
    {
        return this
            .replace(Regex("\\b(Mr|Mrs|Ms|Dr|St|Jr|Sr|Prof|Capt|Lt|Sgt|Col|Gen)\\."), "$1")
            .replace(Regex("\\b([A-Z])\\.(?= ?[A-Z])"), "$1")
            .replace(Regex("(?<=\\d),(?=\\d{3}\\b)"), "'")
            .replace(Regex("(?<=\\d)\\.(?=\\d)"), ",")
    }


    /**
     * handles the replacements related to spread ellipsis (aka ellipsis condensation).
     *
     * these are:
     * - type 1 = spread ellipsis at the end of a sentence. in this case all spaces around are collapsed and the ellipsis
     *            is moved at the end of the previous word.
     *     - 1A = the SE have a space at the beginning and the end: `strokes . . . ”`
     *     - 1B = the SE have a space at the start: `strokes . . .”`
     * - type 2 = spread ellipsis at the start of a sentence. because it is a symbolic placeholder for previous words,
     *            it reteins the space after and only the space before is collapsed.
     *     - 2A = the SE have a space at the beginning and the end: `“ . . . we're`
     *     - 2B = the SE have a space at the end: `“. . . we're`
     * - type 3 = generic spread ellipsis in the text. because there is no context about the position in text, it's assumed
     *            they will be collapsed at the end of the previous word. the trainiling space case is ignored.
     *     - 3A-Q = the SE have space at the beggining + end and a question mark: `this . . . ?`
     *     - 3A-E = the SE have space at the beggining + end and a exclamation mark: `this . . . !`
     *     - 3A = the SE have a space at the beginning: `text . . .`
     *     - 3B = the SE are not padded: `text. . .`
     */
    private fun String.ellipsisCondensation(): String
    {
        return this
            .replace(" . . . ”", "…”")  // 1A
            .replace(" . . .”", "…”")   // 1B
            .replace("“ . . .", "“…")   // 2A
            .replace("“. . .", "“…")    // 2B
            .replace(" . . . ?", "…?")     // 3A-Q
            .replace(" . . . !", "…!")     // 3A-E
            .replace(" . . .", "…")     // 3A
            .replace(". . .", "…")      // 3B
    }


    /**
     * handle ellipsis separation. this means adding space after ellipsis character if it is touching the next word after.
     *
     * the types of separations are:
     * - type 1 = the ellipsis is touching the start of speech: `then…“hello`
     * - type 2 = the ellipsis is touching a regular word: `it…begins`
     */
    private fun String.ellipsisSeparation(): String
    {
        return this
            .replace("…“", "… “")
            .replace(Regex("…([a-zA-Z])"), "… $1")
    }
}
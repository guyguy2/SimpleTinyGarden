package com.happypuppy.simpletinygarden.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guard against user-facing text creeping back into Kotlin UI code: all UI strings live in
 * `res/values/strings.xml`. Fails when a Compose `Text("...")`, `text = "..."`,
 * `contentDescription = "..."`, and similar literals with letters appear in `app/src/main/java`.
 *
 * Narrow allow-list ([ALLOWED_LITERALS]): Compose animation debug tooling `label` values that are
 * never displayed to users.
 */
class StringLiteralGuardTest {

    @Test
    fun noUserFacingStringLiteralsInAppMainSources() {
        val root = File("src/main/java")
        assertTrue("Run from the app module directory, missing ${root.absolutePath}", root.isDirectory)

        val violations = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file -> findUserFacingLiterals(file.readText()).map { "${file.path}: $it" } }
            .toList()

        assertEquals(
            "Move these to res/values/strings.xml (or extend the allow-list with a reason):\n" +
                violations.joinToString("\n"),
            emptyList<String>(),
            violations,
        )
    }

    @Test
    fun detectorFlagsTextAndContentDescriptionLiterals() {
        val source = """
            Text("Hello")
            Text(
                "Wrapped"
            )
            Text(text = "Named")
            Icon(Icons.Default.Add, contentDescription = "Add")
            DropdownMenuItem(text = { Text("Item") })
            Modifier.semantics { onClick(label = "Do it") { true } }
            CustomAccessibilityAction("Delete") { true }
            Surface(title = "T")
            Snackbar(actionLabel = "Undo")
            label = "Tooling name"
        """.trimIndent()

        val found = findUserFacingLiterals(source)

        assertEquals(
            listOf("Hello", "Wrapped", "Named", "Add", "Item", "Do it", "Delete", "T", "Undo", "Tooling name"),
            found,
        )
    }

    @Test
    fun detectorFlagsLiteralsInIfElseExpressionsUsedAsText() {
        val source = """
            Text(if (isEmpty) "First" else "Second")
            Text(
                text = if (filtered)
                    "Third"
                else stringResource(R.string.ok)
            )
            Text(text = if (filtered) stringResource(R.string.ok) else "Fourth")
            Text(text = if (filtered) stringResource(R.string.ok) else stringResource(R.string.cancel))
            Text(if (category == KEY) stringResource(R.string.add) else category)
        """.trimIndent()

        assertEquals(listOf("First", "Second", "Third", "Fourth"), findUserFacingLiterals(source))
    }

    @Test
    fun detectorIgnoresResourcesSymbolsAndAllowList() {
        val source = """
            Text(stringResource(R.string.garden_title))
            Text(text = plantName)
            Text("+")
            Text("")
            contentDescription = null
            label = "coinCounter"
            Log.d("Tag", "message with words")
            val key = "CARROT"
        """.trimIndent()

        assertEquals(emptyList<String>(), findUserFacingLiterals(source))
    }

    private companion object {
        /** Compose animation debug tooling labels (never displayed to users). */
        val ALLOWED_LITERALS = setOf(
            "tactilePressScale",
            "soilColor",
            "gardenPlotAmbient_\$plotIndex",
            "breezeSway",
            "readyGlow",
            "shopCoinCounter",
            "plotProgress",
            "coinCounter",
        )

        // A literal counts only if it contains a letter: "+" or "" are symbols, not copy.
        const val LITERAL = "\"([^\"\\n]*[A-Za-z][^\"\\n]*)\""
        const val TEXT_SINK =
            """(?:\bText\(|\b(?:text|title|description|placeholder|message|actionLabel|onClickLabel|contentDescription|label|supportingText|hint)\s*=)"""
        val PATTERNS = listOf(
            Regex("""\bText\(\s*$LITERAL"""),
            Regex("""\b(?:text|title|description|placeholder|message|actionLabel|onClickLabel|contentDescription|label|supportingText|hint)\s*=\s*$LITERAL"""),
            Regex("""\bonClick\(\s*label\s*=\s*$LITERAL"""),
            Regex("""\bCustomAccessibilityAction\(\s*$LITERAL"""),
            Regex("""$TEXT_SINK\s*if\s*\([^"{}]{0,200}\)\s*$LITERAL"""),
            Regex("""$TEXT_SINK\s*if\b[^{}]{0,300}?\belse\s+$LITERAL"""),
        )

        fun findUserFacingLiterals(source: String): List<String> =
            PATTERNS.flatMap { pattern ->
                pattern.findAll(source).map { it.groups[1]!!.range.first to it.groupValues[1] }
            }
                .distinct()
                .sortedBy { it.first }
                .map { it.second }
                .filterNot { it in ALLOWED_LITERALS }
    }
}

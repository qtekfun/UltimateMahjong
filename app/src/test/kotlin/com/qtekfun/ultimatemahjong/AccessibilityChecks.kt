// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertTrue

private const val TOUCH_TARGET_DP = 48

/** Rounding of pixel positions. */
private const val SLACK = 1.5f

private val INTERACTIVE = SemanticsMatcher("can be acted on") { node ->
    listOf(SemanticsActions.OnClick, SemanticsActions.SetText, SemanticsActions.SetProgress)
        .any { node.config.contains(it) }
}

private val TEXT = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)

private val SCROLLS = SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollBy)

private fun ComposeContentTestRule.each(
    matcher: SemanticsMatcher,
    unmerged: Boolean,
    check: SemanticsNodeInteraction.(SemanticsNode) -> Unit
) {
    // By id, since scrolling a lazy list changes which nodes there are.
    onAllNodes(matcher, unmerged).fetchSemanticsNodes().map { it.id }.forEach { id ->
        val same = SemanticsMatcher("is node $id") { it.id == id }
        val found = onAllNodes(same, unmerged).fetchSemanticsNodes()
        if (found.isNotEmpty()) onNode(same, unmerged).check(found.single())
    }
}

/** Scrolls to the node if it can be, and says what then still keeps it from being seen whole. */
private fun SemanticsNodeInteraction.cutOff(): Boolean {
    val scrolls = runCatching { assert(hasAnyAncestor(SCROLLS)) }.isSuccess
    if (scrolls) performScrollTo()
    val node = fetchSemanticsNode()
    val shown = node.boundsInRoot
    return shown.width < node.size.width - SLACK || shown.height < node.size.height - SLACK
}

private fun SemanticsNode.label(): String = listOfNotNull(
    config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(),
    config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text },
    config.getOrNull(SemanticsProperties.EditableText)?.text
).joinToString(" ").trim()

/** Everything that can be acted on says what it is, is large enough to hit and can be brought wholly into view. */
fun ComposeContentTestRule.assertControlsAccessible() {
    val minimum = with(density) { TOUCH_TARGET_DP * this.density } - SLACK
    each(INTERACTIVE, unmerged = false) { node ->
        val name = node.label()
        assertTrue("A control has no name: ${node.config}", name.isNotEmpty())
        assertTrue("'$name' cannot be seen whole", !cutOff())
        val target = fetchSemanticsNode().touchBoundsInRoot
        assertTrue("'$name' is ${target.size} px", target.width >= minimum && target.height >= minimum)
    }
}

/** No text is cut off, ellipsised or broken in the middle of a word. */
fun ComposeContentTestRule.assertTextsWhole() {
    each(TEXT, unmerged = true) { node ->
        val results = mutableListOf<TextLayoutResult>()
        runOnUiThread { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
        val layout = results.firstOrNull() ?: return@each
        val text = layout.layoutInput.text.text
        // A text field scrolls what it holds.
        if (node.config.contains(SemanticsProperties.EditableText)) return@each
        assertTrue("'$text' cannot be seen whole", !cutOff())
        assertTrue("'$text' overflows its height", !layout.didOverflowHeight)
        // `didOverflowWidth` is also set for a text narrower than what it was offered, so the lines are measured.
        val widest = (0 until layout.lineCount).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }
        assertTrue("'$text' is $widest px wide in ${node.size.width}", widest <= node.size.width + SLACK)
        assertTrue("'$text' loses its end", layout.getLineEnd(layout.lineCount - 1) >= text.trimEnd().length)
        assertTrue("'$text' is ellipsised", (0 until layout.lineCount).none(layout::isLineEllipsized))
        (0 until layout.lineCount - 1).forEach { line ->
            val end = layout.getLineEnd(line)
            val inWord = end in 1 until text.length && text[end - 1].isLetter() && text[end].isLetter()
            // A long identifier or address, such as a package name, has to break somewhere.
            val token = text.take(end).substringAfterLast(' ') + text.drop(end).substringBefore(' ')
            val broken = inWord && '.' !in token.trimEnd('.')
            assertTrue("'$text' breaks in a word after '${text.take(end)}'", !broken)
        }
    }
}

// Copyright 2026 Skip
// SPDX-License-Identifier: MPL-2.0
package skip.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keyboard insets follow the animation by default and only the settled keyboard when animation is disabled. */
@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class KeyboardInsetsAnimationTests {
    @get:org.junit.Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val density = Density(1f)

    @Test fun animatedInsetsByDefault() {
        var source: WindowInsets? = null
        var expected: WindowInsets? = null
        rule.setContent {
            source = (windowKeyboardInsets() as WindowKeyboardInsets).source
            expected = WindowInsets.ime
        }
        rule.runOnIdle { assertSame(expected, source) }
    }

    @Test fun settledInsetsWhenAnimationDisabled() {
        var source: WindowInsets? = null
        rule.setContent {
            CompositionLocalProvider(LocalAnimatesKeyboardInsets provides false) {
                source = (windowKeyboardInsets() as WindowKeyboardInsets).source
            }
        }
        rule.runOnIdle { assertTrue(source is SettledKeyboardInsets) }
    }

    @Test fun showingKeyboardKeepsContentInPlaceUntilItLands() {
        val insets = SettledKeyboardInsets(animationSource = WindowInsets(0, 0, 0, 0), animationTarget = WindowInsets(0, 0, 0, 300))
        assertEquals(0, insets.getBottom(density))
    }

    @Test fun hidingKeyboardExpandsContentImmediately() {
        val insets = SettledKeyboardInsets(animationSource = WindowInsets(0, 0, 0, 300), animationTarget = WindowInsets(0, 0, 0, 0))
        assertEquals(0, insets.getBottom(density))
    }

    @Test fun settledKeyboardReportsItsHeight() {
        val insets = SettledKeyboardInsets(animationSource = WindowInsets(8, 0, 12, 300), animationTarget = WindowInsets(8, 0, 12, 300))
        assertEquals(300, insets.getBottom(density))
        assertEquals(8, insets.getLeft(density, LayoutDirection.Ltr))
        assertEquals(12, insets.getRight(density, LayoutDirection.Ltr))
    }

    @Test fun sheetInheritsPresenterKeyboardAnimation() {
        var sheetAnimates: Boolean? = null
        rule.setContent {
            CompositionLocalProvider(LocalAnimatesKeyboardInsets provides false) {
                SheetPresentation(Binding(get = { true }, set = { }), false, ComposeContext(),
                    { ComposeView { sheetAnimates = LocalAnimatesKeyboardInsets.current } }, null)
            }
        }
        rule.waitForIdle()
        assertEquals(false, sheetAnimates)
    }

    @Test fun sheetContentKeepsItsHeightWhileKeyboardAnimates() {
        val (modalHeight, contentHeight) = measureSheetContent(animatedBottom = 120, settledBottom = 0)
        rule.runOnIdle { assertEquals(modalHeight + 120, contentHeight) }
    }

    @Test fun sheetContentFollowsModalOnceKeyboardSettles() {
        val (modalHeight, contentHeight) = measureSheetContent(animatedBottom = 120, settledBottom = 120)
        rule.runOnIdle { assertEquals(modalHeight, contentHeight) }
    }

    private fun measureSheetContent(animatedBottom: Int, settledBottom: Int): Pair<Int, Int> {
        var modalHeight = 0
        var contentHeight = 0
        rule.setContent {
            Box(Modifier.fillMaxWidth().height(200.dp).onSizeChanged { modalHeight = it.height }
                .restoringKeyboardAnimationHeight(animatedInsets = WindowInsets(0, 0, 0, animatedBottom),
                    settledInsets = WindowInsets(0, 0, 0, settledBottom), density = LocalDensity.current)) {
                Box(Modifier.fillMaxSize().onSizeChanged { contentHeight = it.height })
            }
        }
        rule.waitForIdle()
        return Pair(modalHeight, contentHeight)
    }
}

package io.github.tohrutodo.tohru

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.tohrutodo.tohru.ui.WindowLayout

class WindowLayoutTest {
    @Test fun widthAtWideThresholdUsesWideChrome() {
        assertTrue(WindowLayout(width = 600.dp, height = 960.dp).wide)
    }

    @Test fun widthBelowWideThresholdKeepsPhoneChrome() {
        assertFalse(WindowLayout(width = 599.dp, height = 960.dp).wide)
    }

    @Test fun landscapePhoneHeightCountsAsShort() {
        assertTrue(WindowLayout(width = 768.dp, height = 360.dp).short)
    }

    @Test fun heightAtShortThresholdIsNotShort() {
        assertFalse(WindowLayout(width = 800.dp, height = 480.dp).short)
    }
}

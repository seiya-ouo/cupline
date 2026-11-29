package dev.seiya.cupline

import dev.seiya.cupline.core.flavor.FlavorAxis
import dev.seiya.cupline.core.flavor.FlavorRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlavorRulesTest {

    @Test
    fun chili_sauce_is_spicy_salty_umami() {
        val profile = FlavorRules.infer("辣椒酱", "其他")
        assertEquals(4, profile.axes[FlavorAxis.SPICY])
        assertEquals(2, profile.axes[FlavorAxis.SALTY])
        assertEquals(2, profile.axes[FlavorAxis.UMAMI])
        assertEquals("rule", profile.source)
    }

    @Test
    fun lime_is_sour_and_fruity() {
        val profile = FlavorRules.infer("青柠汁", "果汁")
        assertTrue((profile.axes[FlavorAxis.SOUR] ?: 0) >= 3)
        assertTrue((profile.axes[FlavorAxis.FRUITY] ?: 0) >= 3)
    }

    @Test
    fun soda_is_fizzy() {
        val profile = FlavorRules.infer("苏打水", "气泡·苏打")
        assertEquals(4, profile.axes[FlavorAxis.FIZZ])
    }

    @Test
    fun unknown_material_stays_empty() {
        val profile = FlavorRules.infer("神秘液体", "其他")
        assertTrue(profile.axes.isEmpty())
        assertEquals("low", profile.confidence)
    }

    @Test
    fun base_spirit_has_body() {
        val profile = FlavorRules.infer("伏特加", "基酒")
        assertEquals(3, profile.axes[FlavorAxis.BODY])
    }
}

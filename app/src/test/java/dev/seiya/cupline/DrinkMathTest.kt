package dev.seiya.cupline

import dev.seiya.cupline.core.calc.DrinkMath
import dev.seiya.cupline.core.calc.Line
import dev.seiya.cupline.core.calc.Method
import dev.seiya.cupline.core.calc.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrinkMathTest {

    private val negroni = listOf(
        Line("金酒", 30.0, "ml", 40.0, "基酒"),
        Line("金巴利", 30.0, "ml", 25.0, "辅料"),
        Line("甜味美思", 30.0, "ml", 16.0, "辅料"),
    )

    @Test
    fun negroni_single_serving() {
        val r = DrinkMath.compute(negroni, servings = 1.0, method = Method.STIR)
        assertEquals(90.0, r.totalMl, 0.01)
        assertEquals(103.5, r.finalMl, 0.01)
        assertEquals(23.48, r.abvPercent!!, 0.3)
        assertEquals(listOf(30.0, 30.0, 30.0), r.lines.map { it.ml })
    }

    @Test
    fun negroni_double_serving() {
        val r = DrinkMath.compute(negroni, servings = 2.0, method = Method.STIR)
        assertEquals(listOf(60.0, 60.0, 60.0), r.lines.map { it.ml })
        assertEquals(180.0, r.totalMl, 0.01)
    }

    @Test
    fun units_are_convertible() {
        assertEquals(30.0, Units.toMl(1.0, "part"), 0.001)
        assertEquals(1.0146, Units.fromMl(30.0, "oz"), 0.001)
        assertEquals(2.7, Units.toMl(3.0, "dash"), 0.001)
        assertEquals(15.0, Units.toMl(3.0, "tsp"), 0.001)
    }

    @Test
    fun target_volume_scales_proportionally() {
        val r = DrinkMath.compute(negroni, targetTotalMl = 120.0, method = Method.STIR)
        val sum = r.lines.sumOf { it.ml }
        assertEquals(120.0, sum, 0.01)
        assertEquals(40.0, r.lines[0].ml, 0.01)
    }

    @Test
    fun rounding_to_5ml_keeps_total_close() {
        val lines = listOf(
            Line("A", 11.0, "ml", 40.0),
            Line("B", 12.0, "ml", 0.0),
            Line("C", 17.0, "ml", 0.0),
        )
        val computed = DrinkMath.compute(lines, servings = 1.0, method = Method.BUILD)
        val rounded = DrinkMath.roundTo5(computed.lines)
        assertTrue(rounded.all { it.ml % 5.0 == 0.0 })
        assertEquals(computed.totalMl, rounded.sumOf { it.ml }, 2.0)
    }

    @Test
    fun abv_unknown_materials_returns_null_when_dominant() {
        val lines = listOf(
            Line("神秘液体", 100.0, "ml", null),
            Line("金酒", 10.0, "ml", 40.0, "基酒"),
        )
        val r = DrinkMath.compute(lines, servings = 1.0, method = Method.BUILD)
        assertEquals(null, r.abvPercent)
    }
}

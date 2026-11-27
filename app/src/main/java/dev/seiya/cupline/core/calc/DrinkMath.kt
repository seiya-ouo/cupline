package dev.seiya.cupline.core.calc

import kotlin.math.roundToInt

/** 1 份 = 30 ml，固定不随设置变化（见 PRD §4.3.1）。 */
const val PART_ML = 30.0

enum class Method(val dilution: Double, val label: String) {
    SHAKE(0.20, "摇"),
    STIR(0.15, "搅拌"),
    BUILD(0.10, "直调"),
    BLEND(0.20, "搅打"),
    SHAKE_BUILD(0.15, "摇+直调"),
    STIR_BUILD(0.125, "搅+直调"),
    ;

    companion object {
        fun from(value: String?): Method =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BUILD
    }
}

/** 份/毫升/盎司/滴/茶匙的互相换算；内部一律用 ml。 */
object Units {
    const val OZ_ML = 29.5735
    const val DASH_ML = 0.9
    const val TSP_ML = 5.0

    fun toMl(amount: Double, unit: String?): Double = when (unit?.lowercase()) {
        "part" -> amount * PART_ML
        "oz", "ounce" -> amount * OZ_ML
        "dash" -> amount * DASH_ML
        "tsp", "barspoon" -> amount * TSP_ML
        else -> amount
    }

    fun fromMl(ml: Double, unit: String?): Double = when (unit?.lowercase()) {
        "part" -> ml / PART_ML
        "oz", "ounce" -> ml / OZ_ML
        "dash" -> ml / DASH_ML
        "tsp", "barspoon" -> ml / TSP_ML
        else -> ml
    }
}

data class Line(
    val name: String,
    val amount: Double?,
    val unit: String?,
    val abvPercent: Double?,
    val role: String = "辅料",
)

data class ComputedLine(
    val name: String,
    val ml: Double,
    val originalAmount: Double?,
    val unit: String?,
    val role: String,
)

data class ComputedRecipe(
    val lines: List<ComputedLine>,
    val totalMl: Double,
    val finalMl: Double,
    val abvPercent: Double?,
    val method: Method,
)

object DrinkMath {

    /** 按配方基准量整体乘以 factor；装饰/无定量材料保持 0。 */
    fun scale(lines: List<Line>, factor: Double): List<ComputedLine> =
        lines.map { line ->
            if (line.amount == null || line.role == "装饰") {
                ComputedLine(line.name, 0.0, line.amount, line.unit, line.role)
            } else {
                ComputedLine(
                    name = line.name,
                    ml = Units.toMl(line.amount, line.unit) * factor,
                    originalAmount = line.amount,
                    unit = line.unit,
                    role = line.role,
                )
            }
        }

    /** 目标总液量（稀释前）下每种材料的 ml。 */
    fun scaleToTotal(lines: List<Line>, targetTotalMl: Double): List<ComputedLine> {
        val baseTotal = lines
            .filter { it.role != "装饰" && it.amount != null }
            .sumOf { Units.toMl(it.amount!!, it.unit) }
        if (baseTotal <= 0.0) return emptyList()
        return scale(lines, targetTotalMl / baseTotal)
    }

    /** 按份数缩放：1 份 = 配方给定基准量。 */
    fun scaleToServings(lines: List<Line>, servings: Double): List<ComputedLine> =
        scale(lines, servings)

    fun compute(
        lines: List<Line>,
        servings: Double = 1.0,
        method: Method = Method.SHAKE,
        targetTotalMl: Double? = null,
    ): ComputedRecipe {
        val scaled = if (targetTotalMl != null) {
            scaleToTotal(lines, targetTotalMl)
        } else {
            scaleToServings(lines, servings)
        }
        val total = scaled.sumOf { it.ml }
        val final = total * (1 + method.dilution)
        return ComputedRecipe(
            lines = scaled,
            totalMl = total,
            finalMl = final,
            abvPercent = abv(scaled, lines, final),
            method = method,
        )
    }

    /**
     * ABV = Σ(ml × ABV) / 成品体积；材料 ABV 未知时按类别默认。
     * 未知 ABV 的材料体积占比 > 30% 时返回 null（无法估算）。
     */
    fun abv(scaled: List<ComputedLine>, origin: List<Line>, finalMl: Double): Double? {
        if (finalMl <= 0.0) return null
        var alcoholMl = 0.0
        var unknownMl = 0.0
        scaled.forEachIndexed { index, line ->
            if (line.ml <= 0.0) return@forEachIndexed
            val abv = origin.getOrNull(index)?.abvPercent
            if (abv == null) unknownMl += line.ml else alcoholMl += line.ml * abv / 100.0
        }
        if (unknownMl / finalMl > 0.30) return null
        return alcoholMl / finalMl * 100.0
    }

    /** 展示用取整：按 5 ml 粒度，误差由最大用量材料吸收。 */
    fun roundTo5(lines: List<ComputedLine>): List<ComputedLine> {
        if (lines.isEmpty()) return lines
        val rounded = lines.map {
            if (it.ml <= 0.0) it else it.copy(ml = (it.ml / 5.0).roundToInt() * 5.0)
        }.toMutableList()
        val maxIndex = rounded.indices.maxByOrNull { rounded[it].ml } ?: return rounded
        val target = lines.sumOf { it.ml }
        val current = rounded.sumOf { it.ml }
        if (rounded[maxIndex].ml + (target - current) > 0) {
            rounded[maxIndex] = rounded[maxIndex].copy(ml = rounded[maxIndex].ml + (target - current))
        }
        return rounded
    }
}

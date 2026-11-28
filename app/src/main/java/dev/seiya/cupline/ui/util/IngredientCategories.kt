package dev.seiya.cupline.ui.util

object IngredientCategories {
    val order = listOf(
        "基酒",
        "利口酒",
        "葡萄酒·味美思",
        "苦精",
        "果汁",
        "糖浆",
        "气泡·苏打",
        "乳制品·蛋",
        "香料·装饰",
        "其他",
    )

    fun indexOf(category: String): Int = order.indexOf(category).let { if (it < 0) order.size else it }
}

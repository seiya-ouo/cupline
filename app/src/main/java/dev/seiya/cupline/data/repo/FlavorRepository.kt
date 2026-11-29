package dev.seiya.cupline.data.repo

import dev.seiya.cupline.core.flavor.FlavorAxis
import dev.seiya.cupline.core.flavor.FlavorProfile
import dev.seiya.cupline.core.flavor.FlavorRules
import dev.seiya.cupline.data.local.FlavorDao
import dev.seiya.cupline.data.local.IngredientFlavorEntity
import kotlinx.coroutines.flow.Flow

class FlavorRepository(private val dao: FlavorDao) {

    fun observeAll(): Flow<List<IngredientFlavorEntity>> = dao.observeAll()

    suspend fun profile(name: String, category: String): FlavorProfile {
        dao.get(name)?.let { entity ->
            return FlavorProfile(
                axes = entity.toAxes(),
                source = entity.source,
                confidence = entity.confidence,
            )
        }
        return FlavorRules.infer(name, category)
    }

    suspend fun saveUser(name: String, profile: FlavorProfile) {
        dao.upsert(entity(name, profile, source = "user", confidence = "high"))
    }

    suspend fun saveAi(name: String, profile: FlavorProfile) {
        dao.upsert(entity(name, profile, source = "ai", confidence = "medium"))
    }

    suspend fun reset(name: String) {
        dao.delete(name)
    }

    private fun entity(
        name: String,
        profile: FlavorProfile,
        source: String,
        confidence: String,
    ) = IngredientFlavorEntity(
        name = name,
        sweet = profile.axes[FlavorAxis.SWEET],
        sour = profile.axes[FlavorAxis.SOUR],
        bitter = profile.axes[FlavorAxis.BITTER],
        salty = profile.axes[FlavorAxis.SALTY],
        umami = profile.axes[FlavorAxis.UMAMI],
        spicy = profile.axes[FlavorAxis.SPICY],
        fizz = profile.axes[FlavorAxis.FIZZ],
        creamy = profile.axes[FlavorAxis.CREAMY],
        smoky = profile.axes[FlavorAxis.SMOKY],
        herbal = profile.axes[FlavorAxis.HERBAL],
        fruity = profile.axes[FlavorAxis.FRUITY],
        floral = profile.axes[FlavorAxis.FLORAL],
        body = profile.axes[FlavorAxis.BODY],
        source = source,
        confidence = confidence,
        updatedAt = System.currentTimeMillis(),
    )

    private fun IngredientFlavorEntity.toAxes(): Map<FlavorAxis, Int> = buildMap {
        sweet?.let { put(FlavorAxis.SWEET, it) }
        sour?.let { put(FlavorAxis.SOUR, it) }
        bitter?.let { put(FlavorAxis.BITTER, it) }
        salty?.let { put(FlavorAxis.SALTY, it) }
        umami?.let { put(FlavorAxis.UMAMI, it) }
        spicy?.let { put(FlavorAxis.SPICY, it) }
        fizz?.let { put(FlavorAxis.FIZZ, it) }
        creamy?.let { put(FlavorAxis.CREAMY, it) }
        smoky?.let { put(FlavorAxis.SMOKY, it) }
        herbal?.let { put(FlavorAxis.HERBAL, it) }
        fruity?.let { put(FlavorAxis.FRUITY, it) }
        floral?.let { put(FlavorAxis.FLORAL, it) }
        body?.let { put(FlavorAxis.BODY, it) }
    }
}

package dev.seiya.cupline

import android.app.Application
import android.content.Context
import dev.seiya.cupline.data.local.AppDatabase
import dev.seiya.cupline.data.prefs.MaterialSelectionStore
import dev.seiya.cupline.data.prefs.SettingsRepository
import dev.seiya.cupline.data.repo.BarRepository
import dev.seiya.cupline.data.repo.FlavorRepository
import dev.seiya.cupline.data.repo.RecipeRepository
import dev.seiya.cupline.data.seed.SeedImporter

class AppContainer(context: Context) {
    val db: AppDatabase = AppDatabase.build(context)
    val barRepository: BarRepository = BarRepository(db.barDao())
    val recipeRepository: RecipeRepository = RecipeRepository(db.recipeDao())
    val flavorRepository: FlavorRepository = FlavorRepository(db.flavorDao())
    val seedImporter: SeedImporter = SeedImporter(context, db)
    val settingsRepository: SettingsRepository = SettingsRepository(context)
    val materialSelection: MaterialSelectionStore = MaterialSelectionStore()
}

class CuplineApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

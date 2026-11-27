package dev.seiya.cupline.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        IngredientDictEntity::class,
        InventoryItemEntity::class,
        RecipeEntity::class,
        RecipeItemEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun barDao(): BarDao
    abstract fun recipeDao(): RecipeDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "cupline.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}

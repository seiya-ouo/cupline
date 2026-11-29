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
        IngredientFlavorEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun barDao(): BarDao
    abstract fun recipeDao(): RecipeDao
    abstract fun flavorDao(): FlavorDao

    companion object {
        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ingredient_flavor` (" +
                        "`name` TEXT NOT NULL, `sweet` INTEGER, `sour` INTEGER, `bitter` INTEGER, " +
                        "`salty` INTEGER, `umami` INTEGER, `spicy` INTEGER, `fizz` INTEGER, " +
                        "`creamy` INTEGER, `smoky` INTEGER, `herbal` INTEGER, `fruity` INTEGER, " +
                        "`floral` INTEGER, `body` INTEGER, `source` TEXT NOT NULL, " +
                        "`confidence` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`name`))",
                )
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "cupline.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}

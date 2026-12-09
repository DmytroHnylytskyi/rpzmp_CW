package ua.kpi.receptariy.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Локальна реляційна база даних Room застосунку «Рецептарій». */
@Database(
    entities = [
        RecipeEntity::class,
        IngredientEntity::class,
        CookingStepEntity::class,
        ShoppingItemEntity::class,
        RecipeNoteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ReceptariyDatabase : RoomDatabase() {

    abstract fun recipeDao(): RecipeDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun recipeNoteDao(): RecipeNoteDao

    companion object {
        private const val DATABASE_NAME = "receptariy_local.db"

        @Volatile
        private var instance: ReceptariyDatabase? = null

        fun getInstance(context: Context): ReceptariyDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReceptariyDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
    }
}

package io.github.petrf22.vernostnikarta.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [CardEntity::class, UsageEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cardDao(): CardDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "cards.db")
                .addMigrations(MIGRATION_1_2)
                .build()

        /** Adds the view counter; what is known from the remembered places becomes its first value. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE cards ADD COLUMN viewCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE cards ADD COLUMN lastViewedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE cards SET " +
                        "viewCount = (SELECT COUNT(*) FROM card_usage WHERE cardId = cards.id), " +
                        "lastViewedAt = (SELECT COALESCE(MAX(timestamp), 0) FROM card_usage WHERE cardId = cards.id)",
                )
            }
        }
    }
}

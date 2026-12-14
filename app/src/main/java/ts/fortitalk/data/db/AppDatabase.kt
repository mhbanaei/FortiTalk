package ts.fortitalk.data.db

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

@Database(
    entities = [FavoriteServerEntity::class, IdentityEntity::class, ChatMessageEntity::class, TransferEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteServerDao(): FavoriteServerDao
    abstract fun identityDao(): IdentityDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun transferDao(): TransferDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context, AppDatabase::class.java, "fortitalk.db")
                    .fallbackToDestructiveMigration()
                    .build().also { instance = it }
            }
    }
}
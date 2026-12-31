package ir.mizkar.hooshmand

import android.content.Context
import androidx.room.Database
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "archived_documents")
data class ArchivedDocumentEntity(
    @PrimaryKey val uri: String,
    val name: String,
    val addedAt: Long
)

@Dao
interface ArchivedDocumentDao {
    @Query("SELECT * FROM archived_documents ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<ArchivedDocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: ArchivedDocumentEntity)

    @Query("DELETE FROM archived_documents WHERE uri = :uri")
    suspend fun delete(uri: String)
}

@Database(entities = [ArchivedDocumentEntity::class], version = 1, exportSchema = false)
abstract class ArchiveDatabase : RoomDatabase() {
    abstract fun documents(): ArchivedDocumentDao

    companion object {
        @Volatile private var INSTANCE: ArchiveDatabase? = null

        fun get(context: Context): ArchiveDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                ArchiveDatabase::class.java,
                "mizkar_archive.db"
            ).build().also { INSTANCE = it }
        }
    }
}
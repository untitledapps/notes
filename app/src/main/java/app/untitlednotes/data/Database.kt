package app.untitlednotes.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert

/**
 * Local storage: one SQLite table where each row is an item (note, task,
 * store, grocery) stored as JSON. Room gives transactions, WAL and crash
 * safety; JSON rows mean new fields never need a schema migration.
 */
@Entity(tableName = "items", primaryKeys = ["kind", "id"])
data class ItemRow(
    val kind: String,
    val id: Long,
    /** Order in its list (stores and the like). */
    val position: Int,
    val json: String,
)

@Dao
interface ItemDao {
    @Query("SELECT * FROM items WHERE kind = :kind ORDER BY position")
    suspend fun all(kind: String): List<ItemRow>

    @Query("DELETE FROM items WHERE kind = :kind")
    suspend fun clear(kind: String)

    @Upsert
    suspend fun upsert(rows: List<ItemRow>)

    /** Rows past the end of a list that got shorter (ids are positions). */
    @Query("DELETE FROM items WHERE kind = :kind AND id >= :size")
    suspend fun trim(kind: String, size: Int)

    /** Writes only the rows that changed, and drops those past the list's new end. */
    @Transaction
    suspend fun patch(kind: String, rows: List<ItemRow>, size: Int) {
        if (rows.isNotEmpty()) upsert(rows)
        trim(kind, size)
    }

    /** Replaces a whole list atomically. */
    @Transaction
    suspend fun replace(kind: String, rows: List<ItemRow>) {
        clear(kind)
        upsert(rows)
    }
}

@Database(entities = [ItemRow::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun items(): ItemDao

    companion object {
        fun open(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "untitled.db").build()
    }
}

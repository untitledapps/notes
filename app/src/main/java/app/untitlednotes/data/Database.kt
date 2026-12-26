package app.untitlednotes.data

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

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

/** A list to write: the [rows] that changed, its new [size]; [whole] replaces all that was there. */
class ListChange(val kind: String, val rows: List<ItemRow>, val size: Int, val whole: Boolean)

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

    /** Writes only the rows that changed and drops those past each list's new end: all the lists, or none. */
    @Transaction
    suspend fun write(changes: List<ListChange>) = changes.forEach { c ->
        if (c.whole) clear(c.kind)
        if (c.rows.isNotEmpty()) upsert(c.rows)
        trim(c.kind, c.size)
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

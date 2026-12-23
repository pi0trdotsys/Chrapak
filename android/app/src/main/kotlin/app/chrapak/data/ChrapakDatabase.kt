package app.chrapak.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase

@Dao
interface NightDao {
    @Insert
    suspend fun insert(night: NightEntity)

    @Query("UPDATE nights SET sleepEndMs = :endMs WHERE id = :id")
    suspend fun finish(id: String, endMs: Long)

    @Query("DELETE FROM nights WHERE id = :id")
    suspend fun delete(id: String)

    /** Nights never closed, e.g. because the system killed the service mid-night. */
    @Query("SELECT * FROM nights WHERE sleepEndMs IS NULL")
    suspend fun open(): List<NightEntity>

    /** Newest night first. */
    @Query("SELECT * FROM nights ORDER BY sleepStartMs DESC")
    suspend fun all(): List<NightEntity>
}

@Dao
interface SnoreEventDao {
    @Insert
    suspend fun insert(event: SnoreEventEntity)

    @Query("SELECT COUNT(*) FROM snore_events WHERE nightId = :nightId AND falsePositive = 0")
    suspend fun count(nightId: String): Int

    @Query("SELECT MAX(startMs + durationMs) FROM snore_events WHERE nightId = :nightId")
    suspend fun lastEventEndMs(nightId: String): Long?

    @Query("SELECT * FROM snore_events WHERE nightId = :nightId ORDER BY startMs")
    suspend fun forNight(nightId: String): List<SnoreEventEntity>

    @Query("UPDATE snore_events SET starred = :starred WHERE id = :id")
    suspend fun setStarred(id: String, starred: Boolean)

    /** Clips nobody kept or labelled, older than [beforeMs]; the caller picks the loud-breathing ones. */
    @Query("SELECT * FROM snore_events WHERE starred = 0 AND userLabel IS NULL AND clipPath IS NOT NULL AND startMs < :beforeMs")
    suspend fun unreviewedClipsBefore(beforeMs: Long): List<SnoreEventEntity>

    @Query("UPDATE snore_events SET boutWins = :wins, boutVoiced = :voiced WHERE id = :id")
    suspend fun setBout(id: String, wins: Int?, voiced: Int?)

    @Query("UPDATE snore_events SET clipPath = :clipPath WHERE id = :id")
    suspend fun setClipPath(id: String, clipPath: String?)

    @Query("UPDATE snore_events SET userLabel = :label WHERE id = :id")
    suspend fun setUserLabel(id: String, label: String?)

    /** Every episode the sleeper labelled, for fitting the boundary. */
    @Query("SELECT * FROM snore_events WHERE userLabel IS NOT NULL")
    suspend fun labelled(): List<SnoreEventEntity>

    @Query("UPDATE snore_events SET falsePositive = :falsePositive WHERE id = :id")
    suspend fun setFalsePositive(id: String, falsePositive: Boolean)

    @Query("DELETE FROM snore_events WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM snore_events WHERE nightId = :nightId")
    suspend fun deleteForNight(nightId: String)

    /** Uncertain episodes nobody kept: their clips are removed after a while to save space. */
    @Query("SELECT * FROM snore_events WHERE starred = 0 AND falsePositive = 0 AND confidence < :belowConfidence AND startMs < :beforeMs")
    suspend fun uncertainBefore(beforeMs: Long, belowConfidence: Float): List<SnoreEventEntity>
}

@Database(entities = [NightEntity::class, SnoreEventEntity::class], version = 3, exportSchema = true)
abstract class ChrapakDatabase : RoomDatabase() {
    abstract fun nights(): NightDao
    abstract fun events(): SnoreEventDao

    companion object {
        /** Version 2: why an episode is snoring or breathing, the sleeper's label, and the tonality preview. */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE snore_events ADD COLUMN snoreWins INTEGER")
                db.execSQL("ALTER TABLE snore_events ADD COLUMN voicedWindows INTEGER")
                db.execSQL("ALTER TABLE snore_events ADD COLUMN userLabel TEXT")
                db.execSQL("ALTER TABLE snore_events ADD COLUMN tonality REAL")
            }
        }

        /** Version 3: the snoring/breathing counts of the whole stretch a piece belongs to. */
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE snore_events ADD COLUMN boutWins INTEGER")
                db.execSQL("ALTER TABLE snore_events ADD COLUMN boutVoiced INTEGER")
            }
        }

        @Volatile
        private var instance: ChrapakDatabase? = null

        fun get(context: Context): ChrapakDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                ChrapakDatabase::class.java,
                "chrapak.db",
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
        }
    }
}

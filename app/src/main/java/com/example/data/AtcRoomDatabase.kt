package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "phraseology_drill_records")
data class PhraseologyDrillRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val drillId: String,
    val station: String,
    val scorePercent: Int,
    val isCompliant: Boolean,
    val protocol: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface PhraseologyDrillDao {
    @Query("SELECT * FROM phraseology_drill_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<PhraseologyDrillRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: PhraseologyDrillRecordEntity)

    @Query("SELECT COUNT(*) FROM phraseology_drill_records")
    suspend fun getTotalDrillsCompleted(): Int

    @Query("SELECT AVG(scorePercent) FROM phraseology_drill_records")
    suspend fun getAverageScore(): Float?

    @Query("SELECT DISTINCT date(timestamp / 1000, 'unixepoch') FROM phraseology_drill_records ORDER BY timestamp DESC")
    suspend fun getCompletedDates(): List<String>
}

@Database(entities = [PhraseologyDrillRecordEntity::class], version = 1, exportSchema = false)
abstract class AtcRoomDatabase : RoomDatabase() {
    abstract fun phraseologyDrillDao(): PhraseologyDrillDao

    companion object {
        @Volatile
        private var INSTANCE: AtcRoomDatabase? = null

        fun getDatabase(context: Context): AtcRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AtcRoomDatabase::class.java,
                    "atc_pro_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}

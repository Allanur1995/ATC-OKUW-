package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Entity(tableName = "phraseology_drill_records")
data class PhraseologyDrillRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String = "local-utam-trainee",
    val drillId: String,
    val station: String,
    val phase: String = "",
    val scorePercent: Int,
    val isCompliant: Boolean,
    val protocol: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class PhraseologyRoomStats(
    val totalAttempts: Int = 0,
    val compliantCount: Int = 0,
    val averageScorePercent: Int = 0,
    val dayStreak: Int = 0,
    val compliantStreak: Int = 0,
    val recentRecords: List<PhraseologyDrillRecordEntity> = emptyList()
) {
    val complianceRatePercent: Int
        get() = if (totalAttempts > 0) (compliantCount * 100) / totalAttempts else 0
}

@Dao
interface PhraseologyDrillDao {
    @Query("SELECT * FROM phraseology_drill_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<PhraseologyDrillRecordEntity>>

    @Query("SELECT * FROM phraseology_drill_records WHERE userId = :userId ORDER BY timestamp DESC")
    fun getRecordsForUser(userId: String): Flow<List<PhraseologyDrillRecordEntity>>

    @Query("SELECT COUNT(*) FROM phraseology_drill_records")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM phraseology_drill_records WHERE isCompliant = 1")
    fun observeCompliantCount(): Flow<Int>

    @Query("SELECT AVG(scorePercent) FROM phraseology_drill_records")
    fun observeAverageScore(): Flow<Float?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: PhraseologyDrillRecordEntity)

    @Query("SELECT COUNT(*) FROM phraseology_drill_records")
    suspend fun getTotalDrillsCompleted(): Int

    @Query("SELECT AVG(scorePercent) FROM phraseology_drill_records")
    suspend fun getAverageScore(): Float?

    @Query("SELECT DISTINCT date(timestamp / 1000, 'unixepoch') FROM phraseology_drill_records ORDER BY timestamp DESC")
    suspend fun getCompletedDates(): List<String>

    @Query("DELETE FROM phraseology_drill_records")
    suspend fun clearAll()
}

@Database(entities = [PhraseologyDrillRecordEntity::class], version = 3, exportSchema = false)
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
                ).fallbackToDestructiveMigration(true).build()
                INSTANCE = instance
                instance
            }
        }

        fun calculateStats(records: List<PhraseologyDrillRecordEntity>): PhraseologyRoomStats {
            if (records.isEmpty()) return PhraseologyRoomStats()

            val total = records.size
            val compliant = records.count { it.isCompliant }
            val avgScore = records.map { it.scorePercent }.average().roundToInt()

            // Calculate current compliant streak (consecutive compliant records from latest)
            var cStreak = 0
            for (rec in records) {
                if (rec.isCompliant) cStreak++ else break
            }

            // Calculate day streak (consecutive calendar days with drills)
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val uniqueDays = records
                .map { sdf.format(Date(it.timestamp)) }
                .distinct()
                .sortedDescending()

            var dStreak = 0
            if (uniqueDays.isNotEmpty()) {
                val todayStr = sdf.format(Date())
                val yesterdayStr = sdf.format(Date(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)))
                val latestDay = uniqueDays.first()

                if (latestDay == todayStr || latestDay == yesterdayStr) {
                    dStreak = 1
                    var prevDate = sdf.parse(latestDay)
                    for (i in 1 until uniqueDays.size) {
                        val currDate = sdf.parse(uniqueDays[i])
                        if (prevDate != null && currDate != null) {
                            val diffDays = (prevDate.time - currDate.time) / TimeUnit.DAYS.toMillis(1)
                            if (diffDays == 1L) {
                                dStreak++
                                prevDate = currDate
                            } else {
                                break
                            }
                        }
                    }
                }
            }

            return PhraseologyRoomStats(
                totalAttempts = total,
                compliantCount = compliant,
                averageScorePercent = avgScore,
                dayStreak = dStreak,
                compliantStreak = cStreak,
                recentRecords = records.take(6)
            )
        }
    }
}

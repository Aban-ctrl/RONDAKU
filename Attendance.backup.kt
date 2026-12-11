package id.rondaku.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Database
import androidx.room.RoomDatabase

@Entity(tableName = "attendance")
data class Attendance(
    @PrimaryKey val localId: String,
    val memberName: String,
    val groupName: String,
    val shiftDate: String,
    val checkedAt: Long,
    val verificationStatus: String,
    val syncStatus: String = "PENDING"
)

@Dao
interface AttendanceDao {
    @Insert
    suspend fun insert(record: Attendance)

    @Query("SELECT * FROM attendance ORDER BY checkedAt DESC")
    suspend fun all(): List<Attendance>

    @Query("SELECT COUNT(*) FROM attendance WHERE shiftDate = :date")
    suspend fun countForDate(date: String): Int

    @Query("SELECT * FROM attendance WHERE syncStatus = 'PENDING'")
    suspend fun pending(): List<Attendance>

    @Query("UPDATE attendance SET syncStatus = 'SYNCED' WHERE localId = :id")
    suspend fun markSynced(id: String)
}

@Database(entities = [Attendance::class], version = 1, exportSchema = false)
abstract class RondakuDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao
}

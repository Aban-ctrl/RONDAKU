package id.rondaku.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS members (
                memberId TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                groupName TEXT NOT NULL,
                address TEXT NOT NULL,
                isActive INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
        """.trimIndent())
    }
}

@Database(
    entities = [Attendance::class, Member::class, FaceProfile::class],
    version = 3,
    exportSchema = false
)
abstract class RondakuDatabase : RoomDatabase() {
    abstract fun attendanceDao(): AttendanceDao
    abstract fun memberDao(): MemberDao
    abstract fun faceProfileDao(): FaceProfileDao
}


val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS face_profiles (
                memberId TEXT NOT NULL PRIMARY KEY,
                faceData TEXT NOT NULL,
                enrolledAt INTEGER NOT NULL
            )
        """.trimIndent())
    }
}

package id.rondaku.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Entity(tableName = "face_profiles")
data class FaceProfile(
    @PrimaryKey val memberId: String,
    val faceData: String,
    val enrolledAt: Long
)

@Dao
interface FaceProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(profile: FaceProfile)

    @Query("SELECT * FROM face_profiles WHERE memberId = :memberId")
    suspend fun get(memberId: String): FaceProfile?

    @Query("DELETE FROM face_profiles WHERE memberId = :memberId")
    suspend fun delete(memberId: String)
}

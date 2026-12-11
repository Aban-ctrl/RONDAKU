package id.rondaku.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Entity(tableName = "members")
data class Member(
    @PrimaryKey val memberId: String,
    val name: String,
    val groupName: String,
    val address: String,
    val isActive: Boolean,
    val createdAt: Long
)

@Dao
interface MemberDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(member: Member)

    @Query("SELECT * FROM members ORDER BY name COLLATE NOCASE ASC")
    suspend fun all(): List<Member>

    @Query("DELETE FROM members WHERE memberId = :id")
    suspend fun delete(id: String)
}

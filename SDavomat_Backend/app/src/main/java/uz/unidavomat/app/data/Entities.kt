package uz.unidavomat.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "teachers")
data class TeacherEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fullName: String,
    val username: String,
    val password: String,
    val department: String
)

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fullName: String,
    val studentCode: String,
    val faculty: String,
    val direction: String,
    val groupName: String,
    val embedding: FloatArray,
    val createdAt: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StudentEntity) return false
        return id == other.id && studentCode == other.studentCode
    }

    override fun hashCode(): Int = id.hashCode() * 31 + studentCode.hashCode()
}

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val subjectName: String,
    val teacherName: String,
    val faculty: String,
    val direction: String,
    val groupName: String,
    val dateKey: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = LessonEntity::class,
            parentColumns = ["id"],
            childColumns = ["lessonId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("studentId"), Index("lessonId"), Index("dateKey")]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val studentId: Long,
    val lessonId: Long,
    val dateKey: String,
    val timestamp: Long = System.currentTimeMillis(),
    val confidence: Float,
    val status: String = "Keldi",
    val synced: Boolean = false
)

data class AttendanceRecord(
    val id: Long,
    val studentId: Long,
    val lessonId: Long,
    val subjectName: String,
    val teacherName: String,
    val fullName: String,
    val studentCode: String,
    val faculty: String,
    val direction: String,
    val groupName: String,
    val dateKey: String,
    val timestamp: Long,
    val confidence: Float,
    val status: String,
    val synced: Boolean
)

package uz.unidavomat.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TeacherDao {
    @Query("SELECT * FROM teachers ORDER BY id DESC")
    fun observeAll(): Flow<List<TeacherEntity>>

    @Query("SELECT * FROM teachers WHERE username = :username AND password = :password LIMIT 1")
    suspend fun authenticate(username: String, password: String): TeacherEntity?

    @Query("SELECT COUNT(*) FROM teachers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(teacher: TeacherEntity): Long

    @Delete
    suspend fun delete(teacher: TeacherEntity)
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY faculty, direction, groupName, fullName")
    fun observeAll(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students")
    suspend fun getAll(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE groupName = :groupName")
    suspend fun getByGroup(groupName: String): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(student: StudentEntity): Long

    @Delete
    suspend fun delete(student: StudentEntity)
}

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<LessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(lesson: LessonEntity): Long

    @Delete
    suspend fun delete(lesson: LessonEntity)
}

@Dao
interface AttendanceDao {
    @Query(
        """
        SELECT a.id, a.studentId, a.lessonId, l.subjectName, l.teacherName,
               s.fullName, s.studentCode, s.faculty, s.direction, s.groupName,
               a.dateKey, a.timestamp, a.confidence, a.status, a.synced
        FROM attendance a
        INNER JOIN students s ON a.studentId = s.id
        INNER JOIN lessons l ON a.lessonId = l.id
        ORDER BY a.timestamp DESC
        """
    )
    fun observeAllRecords(): Flow<List<AttendanceRecord>>

    @Query(
        """
        SELECT a.id, a.studentId, a.lessonId, l.subjectName, l.teacherName,
               s.fullName, s.studentCode, s.faculty, s.direction, s.groupName,
               a.dateKey, a.timestamp, a.confidence, a.status, a.synced
        FROM attendance a
        INNER JOIN students s ON a.studentId = s.id
        INNER JOIN lessons l ON a.lessonId = l.id
        WHERE a.lessonId = :lessonId
        ORDER BY a.timestamp DESC
        """
    )
    fun observeRecordsByLesson(lessonId: Long): Flow<List<AttendanceRecord>>

    @Query(
        """
        SELECT a.id, a.studentId, a.lessonId, l.subjectName, l.teacherName,
               s.fullName, s.studentCode, s.faculty, s.direction, s.groupName,
               a.dateKey, a.timestamp, a.confidence, a.status, a.synced
        FROM attendance a
        INNER JOIN students s ON a.studentId = s.id
        INNER JOIN lessons l ON a.lessonId = l.id
        WHERE a.synced = 0
        """
    )
    suspend fun getUnsyncedRecords(): List<AttendanceRecord>

    @Query("UPDATE attendance SET synced = 1 WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<Long>)

    @Query("SELECT EXISTS(SELECT 1 FROM attendance WHERE studentId = :studentId AND lessonId = :lessonId AND dateKey = :dateKey)")
    suspend fun hasMarkedForLessonToday(studentId: Long, lessonId: Long, dateKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(record: AttendanceEntity): Long

    @Query("DELETE FROM attendance")
    suspend fun clearAll()
}

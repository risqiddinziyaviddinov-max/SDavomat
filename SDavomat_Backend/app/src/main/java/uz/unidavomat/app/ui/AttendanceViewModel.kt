package uz.unidavomat.app.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.unidavomat.app.data.AppDatabase
import uz.unidavomat.app.data.AttendanceEntity
import uz.unidavomat.app.data.AttendanceRecord
import uz.unidavomat.app.data.LessonEntity
import uz.unidavomat.app.data.StudentEntity
import uz.unidavomat.app.data.TeacherEntity
import uz.unidavomat.app.ml.FaceRecognizer
import uz.unidavomat.app.network.GoogleSheetsSync
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class UserSession {
    data object LoggedOut : UserSession()
    data class Teacher(val teacher: TeacherEntity) : UserSession()
    data object Admin : UserSession()
}

sealed class ScanState {
    data object Idle : ScanState()
    data object NoFace : ScanState()
    data object UnknownFace : ScanState()
    data class Matched(
        val student: StudentEntity,
        val confidence: Float,
        val alreadyMarked: Boolean
    ) : ScanState()
}

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val teacherDao = db.teacherDao()
    private val studentDao = db.studentDao()
    private val lessonDao = db.lessonDao()
    private val attendanceDao = db.attendanceDao()
    private val faceRecognizer = FaceRecognizer(application)
    private val prefs = application.getSharedPreferences("unidavomat_prefs", Context.MODE_PRIVATE)

    private val todayKey: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private val _session = MutableStateFlow<UserSession>(UserSession.LoggedOut)
    val session: StateFlow<UserSession> = _session.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    val teachers: StateFlow<List<TeacherEntity>> = teacherDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<StudentEntity>> = studentDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lessons: StateFlow<List<LessonEntity>> = lessonDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRecords: StateFlow<List<AttendanceRecord>> = attendanceDao.observeAllRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeLesson = MutableStateFlow<LessonEntity?>(null)
    val activeLesson: StateFlow<LessonEntity?> = _activeLesson.asStateFlow()

    private val _scanState = MutableStateFlow<ScanState>(ScanState.Idle)
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val _sheetUrl = MutableStateFlow(prefs.getString("google_sheet_url", "") ?: "")
    val sheetUrl: StateFlow<String> = _sheetUrl.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            if (teacherDao.count() == 0) {
                teacherDao.insert(
                    TeacherEntity(
                        fullName = "Azizbek Karimov",
                        username = "teacher",
                        password = "1234",
                        department = "Axborot texnologiyalari"
                    )
                )
            }
        }
    }

    fun login(username: String, password: String) {
        _loginError.value = null
        if (username == "admin" && password == "admin123") {
            _session.value = UserSession.Admin
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val teacher = teacherDao.authenticate(username, password)
            if (teacher != null) {
                _session.value = UserSession.Teacher(teacher)
            } else {
                _loginError.value = "Login yoki parol noto‘g‘ri"
            }
        }
    }

    fun logout() {
        _session.value = UserSession.LoggedOut
        _activeLesson.value = null
        _scanState.value = ScanState.Idle
    }

    fun addTeacher(fullName: String, username: String, password: String, department: String) {
        viewModelScope.launch(Dispatchers.IO) {
            teacherDao.insert(
                TeacherEntity(
                    fullName = fullName.trim(),
                    username = username.trim(),
                    password = password.trim(),
                    department = department.trim()
                )
            )
        }
    }

    fun deleteTeacher(teacher: TeacherEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            teacherDao.delete(teacher)
        }
    }

    fun selectLesson(lesson: LessonEntity) {
        _activeLesson.value = lesson
        _scanState.value = ScanState.Idle
    }

    fun deleteLesson(lesson: LessonEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (_activeLesson.value?.id == lesson.id) {
                _activeLesson.value = null
            }
            lessonDao.delete(lesson)
        }
    }

    fun createAndSelectLesson(
        subjectName: String,
        faculty: String,
        direction: String,
        groupName: String,
        onCreated: (LessonEntity) -> Unit
    ) {
        val teacherName = when (val s = _session.value) {
            is UserSession.Teacher -> s.teacher.fullName
            UserSession.Admin -> "Administrator"
            UserSession.LoggedOut -> "O‘qituvchi"
        }
        viewModelScope.launch(Dispatchers.IO) {
            val lesson = LessonEntity(
                subjectName = subjectName.trim(),
                teacherName = teacherName,
                faculty = faculty.trim(),
                direction = direction.trim(),
                groupName = groupName.trim(),
                dateKey = todayKey
            )
            val id = lessonDao.insert(lesson)
            val saved = lesson.copy(id = id)
            _activeLesson.value = saved
            _scanState.value = ScanState.Idle
            launch(Dispatchers.Main) {
                onCreated(saved)
            }
        }
    }

    fun onNoFaceDetected() {
        _scanState.value = ScanState.NoFace
    }

    fun resetScanState() {
        _scanState.value = ScanState.Idle
    }

    fun processFaceForLesson(faceBitmap: Bitmap, lesson: LessonEntity) {
        viewModelScope.launch(Dispatchers.Default) {
            val groupStudents = studentDao.getByGroup(lesson.groupName)
            val candidates = if (groupStudents.isNotEmpty()) groupStudents else studentDao.getAll()
            if (candidates.isEmpty()) {
                _scanState.value = ScanState.UnknownFace
                return@launch
            }

            val embedding = faceRecognizer.getEmbedding(faceBitmap)
            var bestStudent: StudentEntity? = null
            var bestScore = -1f

            for (student in candidates) {
                val score = faceRecognizer.cosineSimilarity(embedding, student.embedding)
                if (score > bestScore) {
                    bestScore = score
                    bestStudent = student
                }
            }

            if (bestStudent != null && bestScore >= FaceRecognizer.MATCH_THRESHOLD) {
                val date = todayKey
                val alreadyMarked = attendanceDao.hasMarkedForLessonToday(bestStudent.id, lesson.id, date)
                if (!alreadyMarked) {
                    attendanceDao.insert(
                        AttendanceEntity(
                            studentId = bestStudent.id,
                            lessonId = lesson.id,
                            dateKey = date,
                            confidence = bestScore,
                            status = "Keldi",
                            synced = false
                        )
                    )
                }
                _scanState.value = ScanState.Matched(
                    student = bestStudent,
                    confidence = bestScore,
                    alreadyMarked = alreadyMarked
                )
            } else {
                _scanState.value = ScanState.UnknownFace
            }
        }
    }

    fun registerStudent(
        fullName: String,
        studentCode: String,
        faculty: String,
        direction: String,
        groupName: String,
        faceBitmap: Bitmap,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            val embedding = faceRecognizer.getEmbedding(faceBitmap)
            studentDao.insert(
                StudentEntity(
                    fullName = fullName.trim(),
                    studentCode = studentCode.trim(),
                    faculty = faculty.trim(),
                    direction = direction.trim(),
                    groupName = groupName.trim(),
                    embedding = embedding
                )
            )
            launch(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun deleteStudent(student: StudentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            studentDao.delete(student)
        }
    }

    fun saveSheetUrl(url: String) {
        val trimmed = url.trim()
        prefs.edit().putString("google_sheet_url", trimmed).apply()
        _sheetUrl.value = trimmed
        _syncMessage.value = "Google Sheet havolasi saqlandi"
    }

    fun syncToGoogleSheets() {
        viewModelScope.launch {
            _syncMessage.value = "Sinxronizatsiya qilinmoqda..."
            val unsynced = attendanceDao.getUnsyncedRecords()
            if (unsynced.isEmpty()) {
                _syncMessage.value = "Barcha davomatlar allaqachon sinxronlangan"
                return@launch
            }
            val result = GoogleSheetsSync.syncRecords(_sheetUrl.value, unsynced)
            result.onSuccess { count ->
                attendanceDao.markSynced(unsynced.map { it.id })
                _syncMessage.value = "$count ta yozuv Google Sheet'ga yuborildi!"
            }.onFailure { err ->
                _syncMessage.value = "Xatolik: ${err.message}"
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            attendanceDao.clearAll()
        }
    }

    override fun onCleared() {
        super.onCleared()
        faceRecognizer.close()
    }
}

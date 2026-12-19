package uz.unidavomat.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.unidavomat.app.ui.AttendanceViewModel

@Composable
fun LessonDetailScreen(
    viewModel: AttendanceViewModel,
    onBack: () -> Unit,
    onStartAttendance: () -> Unit
) {
    val activeLesson by viewModel.activeLesson.collectAsState()
    val students by viewModel.students.collectAsState()
    val allRecords by viewModel.allRecords.collectAsState()

    var showAddStudent by remember { mutableStateOf(false) }

    val lesson = activeLesson
    if (lesson == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Dars tanlanmagan")
        }
        return
    }

    val groupStudents = remember(students, lesson.groupName) {
        students.filter { it.groupName.equals(lesson.groupName, ignoreCase = true) }
    }
    val todayKey = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
    }
    val lessonRecords = remember(allRecords, lesson.id, todayKey) {
        allRecords.filter { it.lessonId == lesson.id && it.dateKey == todayKey }
    }
    val presentIds = remember(lessonRecords) {
        lessonRecords.map { it.studentId }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Orqaga")
            }
            Column {
                Text(
                    text = lesson.subjectName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${lesson.groupName} • ${lesson.dateKey}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { showAddStudent = true },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Talaba qo‘shish")
            }

            Button(
                onClick = onStartAttendance,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Face, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Davomat qilish")
            }
        }

        Text(
            text = "Guruh talabalari (${groupStudents.size}) • Keldi: ${presentIds.size}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        if (groupStudents.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Bu guruhda hali talaba yo‘q. «Talaba qo‘shish» tugmasini bosing.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(groupStudents, key = { it.id }) { student ->
                    val isPresent = presentIds.contains(student.id)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = student.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "ID: ${student.studentCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isPresent) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Keldi",
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            } else {
                                Text(
                                    text = "Kutilmoqda",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStudent) {
        AddStudentDialog(
            initialFaculty = lesson.faculty,
            initialDirection = lesson.direction,
            initialGroup = lesson.groupName,
            onDismiss = { showAddStudent = false },
            onSave = { name, code, faculty, direction, group, bitmap ->
                viewModel.registerStudent(name, code, faculty, direction, group, bitmap) {
                    showAddStudent = false
                }
            }
        )
    }
}

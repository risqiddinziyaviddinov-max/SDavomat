package uz.unidavomat.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.unidavomat.app.data.AttendanceRecord
import uz.unidavomat.app.data.LessonEntity
import uz.unidavomat.app.ui.AttendanceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: AttendanceViewModel,
    userTitle: String,
    onStartLessonScanner: () -> Unit,
    onLogout: () -> Unit
) {
    val students by viewModel.students.collectAsState()
    val lessons by viewModel.lessons.collectAsState()
    val allRecords by viewModel.allRecords.collectAsState()
    var showNewLessonDialog by remember { mutableStateOf(false) }
    var deleteWarningLesson by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SDavomat",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = userTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onLogout) {
                    Icon(Icons.Default.Logout, contentDescription = "Chiqish")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Talabalar",
                    value = students.size.toString(),
                    icon = Icons.Default.Group,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Jami davomat",
                    value = allRecords.size.toString(),
                    icon = Icons.Default.CheckCircle,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Button(
                onClick = { showNewLessonDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Yangi dars kiritish va yo‘qlama qilish")
            }
        }

        item {
            Text(
                text = "Darslar ro‘yxati (${lessons.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (lessons.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Hali dars kiritilmagan. Yuqoridagi tugma orqali dars qo‘shing.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(lessons, key = { it.id }) { lesson ->
                LessonCard(
                    lesson = lesson,
                    onClick = {
                        viewModel.selectLesson(lesson)
                        onStartLessonScanner()
                    },
                    onDelete = {
                        val hasStudents = students.any {
                            it.groupName.equals(lesson.groupName, ignoreCase = true)
                        }
                        if (hasStudents) {
                            deleteWarningLesson = lesson.groupName
                        } else {
                            viewModel.deleteLesson(lesson)
                        }
                    }
                )
            }
        }
    }

    if (deleteWarningLesson != null) {
        AlertDialog(
            onDismissRequest = { deleteWarningLesson = null },
            title = { Text("Darsni o‘chirib bo‘lmaydi") },
            text = {
                Text("«${deleteWarningLesson}» guruhida talabalar mavjud. Darsni o‘chirish uchun avval ichidagi talabalarni o‘chiring.")
            },
            confirmButton = {
                Button(onClick = { deleteWarningLesson = null }) {
                    Text("Tushunarli")
                }
            }
        )
    }

    if (showNewLessonDialog) {
        var subject by remember { mutableStateOf("") }
        var faculty by remember { mutableStateOf("") }
        var direction by remember { mutableStateOf("") }
        var group by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showNewLessonDialog = false },
            title = { Text("Yangi dars kiritish") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Fan nomi (Masalan: Mobil ilovalar)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = faculty,
                        onValueChange = { faculty = it },
                        label = { Text("Fakultet") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = direction,
                        onValueChange = { direction = it },
                        label = { Text("Yo‘nalish") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = group,
                        onValueChange = { group = it },
                        label = { Text("Guruh (Masalan: KX-210)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createAndSelectLesson(subject, faculty, direction, group) {
                            showNewLessonDialog = false
                            onStartLessonScanner()
                        }
                    },
                    enabled = subject.isNotBlank() && group.isNotBlank()
                ) {
                    Text("Boshlash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewLessonDialog = false }) {
                    Text("Bekor qilish")
                }
            }
        )
    }
}

@Composable
private fun LessonCard(
    lesson: LessonEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.subjectName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Guruh: ${lesson.groupName} • ${lesson.dateKey}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Darsni o‘chirish",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                FilledTonalIconButton(onClick = onClick) {
                    Icon(Icons.Default.Face, contentDescription = "Yo‘qlama")
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = contentColor)
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun AttendanceRecordCard(record: AttendanceRecord) {
    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(record.timestamp))
    val confidencePct = (record.confidence * 100).toInt().coerceIn(0, 100)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${record.subjectName} • ${record.groupName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (record.synced) "Google Sheet: Sinxronlangan" else "Google Sheet: Kutilmoqda",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record.synced) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$confidencePct% • ${record.dateKey}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

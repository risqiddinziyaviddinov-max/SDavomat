package uz.unidavomat.app.ui.screens

import androidx.camera.core.CameraSelector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.unidavomat.app.ui.AttendanceViewModel
import uz.unidavomat.app.ui.ScanState
import uz.unidavomat.app.ui.components.FaceCameraPreview

@Composable
fun ScannerScreen(viewModel: AttendanceViewModel) {
    val scanState by viewModel.scanState.collectAsState()
    val activeLesson by viewModel.activeLesson.collectAsState()
    val allRecords by viewModel.allRecords.collectAsState()
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }

    if (activeLesson == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Avval Asosiy bo‘limdan darsni tanlang yoki yangi dars kiriting.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val lesson = activeLesson!!
    val todayKey = remember {
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
    }
    val lessonRecords = remember(allRecords, lesson.id, todayKey) {
        allRecords.filter { it.lessonId == lesson.id && it.dateKey == todayKey }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        key(lensFacing, lesson.id) {
            FaceCameraPreview(
                modifier = Modifier.fillMaxSize(),
                lensFacing = lensFacing,
                onFaceDetected = { faceBitmap, _ ->
                    viewModel.processFaceForLesson(faceBitmap, lesson)
                },
                onNoFace = {
                    viewModel.onNoFaceDetected()
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(
                        text = lesson.subjectName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Guruh: ${lesson.groupName}",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            FilledIconButton(
                onClick = {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                        CameraSelector.LENS_FACING_BACK
                    } else {
                        CameraSelector.LENS_FACING_FRONT
                    }
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.6f),
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Cameraswitch, contentDescription = "Kamerani almashtirish")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (val state = scanState) {
                is ScanState.Idle, is ScanState.NoFace -> {
                    StatusBanner(
                        title = "Yuz qidirilmoqda...",
                        subtitle = "Talaba yuzi kamera markazida bo‘lishi kerak",
                        containerColor = Color(0xFF1E293B).copy(alpha = 0.88f),
                        icon = Icons.Default.Face
                    )
                }
                is ScanState.UnknownFace -> {
                    StatusBanner(
                        title = "Talaba topilmadi",
                        subtitle = "Yuz bazada ro‘yxatdan o‘tmagan yoki yorug‘lik past",
                        containerColor = Color(0xFFDC2626).copy(alpha = 0.92f),
                        icon = Icons.Default.ErrorOutline
                    )
                }
                is ScanState.Matched -> {
                    LaunchedEffect(state.student.id, state.alreadyMarked) {
                        kotlinx.coroutines.delay(1800L)
                        viewModel.resetScanState()
                    }
                    val pct = (state.confidence * 100).toInt().coerceIn(0, 100)
                    val subtitle = if (state.alreadyMarked) {
                        "${state.student.groupName} • Ushbu darsga belgilangan ($pct%)"
                    } else {
                        "${state.student.groupName} • Keldi deb belgilandi! ($pct%)"
                    }
                    StatusBanner(
                        title = state.student.fullName,
                        subtitle = subtitle,
                        containerColor = Color(0xFF059669).copy(alpha = 0.94f),
                        icon = Icons.Default.CheckCircle
                    )
                }
            }

            if (lessonRecords.isNotEmpty()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Keldi (${lessonRecords.size}):",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 140.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(lessonRecords, key = { it.id }) { rec ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "✓ ${rec.fullName}",
                                        color = Color(0xFF34D399),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Keldi",
                                        color = Color.White.copy(alpha = 0.8f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(
    title: String,
    subtitle: String,
    containerColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(34.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

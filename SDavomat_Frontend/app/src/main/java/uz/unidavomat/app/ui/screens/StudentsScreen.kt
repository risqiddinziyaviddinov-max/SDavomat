package uz.unidavomat.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.camera.core.CameraSelector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import uz.unidavomat.app.data.StudentEntity
import uz.unidavomat.app.ui.AttendanceViewModel
import uz.unidavomat.app.ui.components.FaceCameraPreview

@Composable
fun StudentsScreen(viewModel: AttendanceViewModel) {
    val students by viewModel.students.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }

    val filtered = remember(students, filterQuery) {
        if (filterQuery.isBlank()) students
        else students.filter {
            it.fullName.contains(filterQuery, ignoreCase = true) ||
                it.faculty.contains(filterQuery, ignoreCase = true) ||
                it.direction.contains(filterQuery, ignoreCase = true) ||
                it.groupName.contains(filterQuery, ignoreCase = true) ||
                it.studentCode.contains(filterQuery, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Talaba qo‘shish") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                text = "Talabalar (HEMIS) • ${filtered.size}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Fakultet, yo‘nalish, guruh yoki ism...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Talabalar topilmadi. + tugmasi orqali qo‘shing.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered, key = { it.id }) { student ->
                        StudentItemCard(
                            student = student,
                            onDelete = { viewModel.deleteStudent(student) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddStudentDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, code, faculty, direction, group, bitmap ->
                viewModel.registerStudent(name, code, faculty, direction, group, bitmap) {
                    showAddDialog = false
                }
            }
        )
    }
}

@Composable
private fun StudentItemCard(
    student: StudentEntity,
    onDelete: () -> Unit
) {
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${student.faculty} • ${student.direction}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Guruh: ${student.groupName} • ID: ${student.studentCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "O‘chirish",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
fun AddStudentDialog(
    initialFaculty: String = "",
    initialDirection: String = "",
    initialGroup: String = "",
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Bitmap) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var studentCode by remember { mutableStateOf("") }
    var faculty by remember { mutableStateOf(initialFaculty) }
    var direction by remember { mutableStateOf(initialDirection) }
    var groupName by remember { mutableStateOf(initialGroup) }
    var step by remember { mutableIntStateOf(1) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var capturedFace by remember { mutableStateOf<Bitmap?>(null) }
    var liveFace by remember { mutableStateOf<Bitmap?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (step == 1) "1-qadam: Talaba ma’lumotlari" else "2-qadam: Face ID olish",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                if (step == 1) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("F.I.Sh") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = studentCode,
                        onValueChange = { studentCode = it },
                        label = { Text("HEMIS ID (Masalan: 39221110045)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = faculty,
                        onValueChange = { faculty = it },
                        label = { Text("Fakultet (Masalan: Dasturiy injiniring)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = direction,
                        onValueChange = { direction = it },
                        label = { Text("Yo‘nalish (Masalan: Kiberxavfsizlik)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Guruh (Masalan: KX-210)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Bekor qilish")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { step = 2 },
                            enabled = fullName.isNotBlank() &&
                                studentCode.isNotBlank() &&
                                faculty.isNotBlank() &&
                                direction.isNotBlank() &&
                                groupName.isNotBlank()
                        ) {
                            Text("Tasdiqlash")
                        }
                    }
                } else {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    var hasCamPerm by remember {
                        mutableStateOf(
                            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                        )
                    }
                    val permLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        hasCamPerm = granted
                    }

                    if (!hasCamPerm) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Face ID olish uchun kameraga ruxsat bering",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                                Text("Ruxsat berish")
                            }
                        }
                    } else if (capturedFace == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            key(lensFacing) {
                                FaceCameraPreview(
                                    modifier = Modifier.fillMaxSize(),
                                    lensFacing = lensFacing,
                                    onFaceDetected = { faceBitmap, _ ->
                                        liveFace = faceBitmap
                                    },
                                    onNoFace = {
                                        liveFace = null
                                    }
                                )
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
                                    containerColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f),
                                    contentColor = androidx.compose.ui.graphics.Color.White
                                ),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.Default.Cameraswitch, contentDescription = "Kamerani aylantirish")
                            }
                            Surface(
                                color = if (liveFace != null) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.88f)
                                } else {
                                    androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = if (liveFace != null) "Yuz aniqlandi ✓" else "Yuzni kamera markaziga keltiring",
                                    color = androidx.compose.ui.graphics.Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { capturedFace = liveFace },
                            enabled = liveFace != null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Face, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (liveFace != null) "Yuzni suratga olish" else "Yuz kutilmoqda...")
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                bitmap = capturedFace!!.asImageBitmap(),
                                contentDescription = "Olingan yuz",
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            TextButton(onClick = { capturedFace = null }) {
                                Text("Qayta olish")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { step = 1 }) {
                            Text("Orqaga")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                capturedFace?.let { bmp ->
                                    onSave(fullName, studentCode, faculty, direction, groupName, bmp)
                                }
                            },
                            enabled = capturedFace != null
                        ) {
                            Text("Saqlash")
                        }
                    }
                }
            }
        }
    }
}

package uz.unidavomat.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import uz.unidavomat.app.ui.AttendanceViewModel
import uz.unidavomat.app.ui.UserSession
import uz.unidavomat.app.ui.screens.AdminScreen
import uz.unidavomat.app.ui.screens.DashboardScreen
import uz.unidavomat.app.ui.screens.HistoryScreen
import uz.unidavomat.app.ui.screens.LessonDetailScreen
import uz.unidavomat.app.ui.screens.LoginScreen
import uz.unidavomat.app.ui.screens.ScannerScreen
import uz.unidavomat.app.ui.screens.StudentsScreen
import uz.unidavomat.app.ui.theme.UniDavomatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            UniDavomatTheme {
                UniDavomatApp()
            }
        }
    }
}

@Composable
fun UniDavomatApp(viewModel: AttendanceViewModel = viewModel()) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Yuzni tanish uchun kamera ruxsati kerak",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Ruxsat berish")
                }
            }
        }
        return
    }

    val session by viewModel.session.collectAsState()
    val loginError by viewModel.loginError.collectAsState()

    if (session is UserSession.LoggedOut) {
        LoginScreen(
            errorMessage = loginError,
            onLogin = { u, p -> viewModel.login(u, p) }
        )
        return
    }

    val isAdmin = session is UserSession.Admin
    val userTitle = when (val s = session) {
        is UserSession.Teacher -> "O‘qituvchi: ${s.teacher.fullName}"
        UserSession.Admin -> "Administrator"
        UserSession.LoggedOut -> ""
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: if (isAdmin) "admin" else "dashboard"

    Scaffold(
        bottomBar = {
            NavigationBar {
                if (isAdmin) {
                    NavigationBarItem(
                        selected = currentRoute == "admin",
                        onClick = { navController.navigate("admin") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                        label = { Text("Admin") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "students",
                        onClick = { navController.navigate("students") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Group, contentDescription = null) },
                        label = { Text("Talabalar") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "history",
                        onClick = { navController.navigate("history") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.History, contentDescription = null) },
                        label = { Text("Tarix") }
                    )
                } else {
                    NavigationBarItem(
                        selected = currentRoute == "dashboard",
                        onClick = { navController.navigate("dashboard") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                        label = { Text("Darslar") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "scanner",
                        onClick = { navController.navigate("scanner") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Face, contentDescription = null) },
                        label = { Text("Yo‘qlama") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "students",
                        onClick = { navController.navigate("students") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Group, contentDescription = null) },
                        label = { Text("Talabalar") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "history",
                        onClick = { navController.navigate("history") { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.History, contentDescription = null) },
                        label = { Text("Tarix") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (isAdmin) "admin" else "dashboard",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("admin") {
                AdminScreen(
                    viewModel = viewModel,
                    onLogout = { viewModel.logout() }
                )
            }
            composable("dashboard") {
                DashboardScreen(
                    viewModel = viewModel,
                    userTitle = userTitle,
                    onStartLessonScanner = { navController.navigate("lesson_detail") },
                    onLogout = { viewModel.logout() }
                )
            }
            composable("lesson_detail") {
                LessonDetailScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onStartAttendance = { navController.navigate("scanner") }
                )
            }
            composable("scanner") {
                ScannerScreen(viewModel = viewModel)
            }
            composable("students") {
                StudentsScreen(viewModel = viewModel)
            }
            composable("history") {
                HistoryScreen(viewModel = viewModel)
            }
        }
    }
}

package uz.unidavomat.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uz.unidavomat.app.ui.AttendanceViewModel

@Composable
fun HistoryScreen(viewModel: AttendanceViewModel) {
    val allRecords by viewModel.allRecords.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(allRecords, searchQuery) {
        if (searchQuery.isBlank()) allRecords
        else allRecords.filter {
            it.fullName.contains(searchQuery, ignoreCase = true) ||
                it.subjectName.contains(searchQuery, ignoreCase = true) ||
                it.groupName.contains(searchQuery, ignoreCase = true) ||
                it.studentCode.contains(searchQuery, ignoreCase = true) ||
                it.dateKey.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Davomat tarixi (${filtered.size})",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Row {
                IconButton(onClick = { viewModel.syncToGoogleSheets() }) {
                    Icon(
                        Icons.Default.CloudSync,
                        contentDescription = "Google Sheet'ga yuborish",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                if (allRecords.isNotEmpty()) {
                    IconButton(onClick = { viewModel.clearHistory() }) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = "Tarixni tozalash",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        if (!syncMessage.isNullOrBlank()) {
            Text(
                text = syncMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Ism, fan, guruh yoki sana bo‘yicha qidirish...") },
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
                    text = "Davomat yozuvlari topilmadi.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { record ->
                    AttendanceRecordCard(record)
                }
            }
        }
    }
}

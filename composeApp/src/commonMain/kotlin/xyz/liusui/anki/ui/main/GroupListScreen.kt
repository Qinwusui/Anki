package xyz.liusui.anki.ui.main

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.koin.compose.viewmodel.koinViewModel
import xyz.liusui.anki.ui.contact.ContactViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupListScreen(viewModel: ContactViewModel = koinViewModel()) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { }) {
                Text("+")
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Text("Group List (Empty)")
        }
    }
}

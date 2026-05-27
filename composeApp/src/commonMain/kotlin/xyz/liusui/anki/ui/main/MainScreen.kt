package xyz.liusui.anki.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import xyz.liusui.anki.model.Chat
import xyz.liusui.anki.model.Message
import xyz.liusui.anki.ui.chat.ChatContract
import xyz.liusui.anki.ui.chat.ChatViewModel
import xyz.liusui.anki.ui.contact.ContactContract
import xyz.liusui.anki.ui.contact.ContactViewModel
import xyz.liusui.anki.ui.settings.SettingsContract
import xyz.liusui.anki.ui.settings.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onNavigateToConference: (String) -> Unit) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs: List<Pair<String, ImageVector>> = listOf(
        "Chats" to Icons.Default.Chat,
        "Contacts" to Icons.Default.ContactPage,
        "Groups" to Icons.Default.Group,
        "Settings" to Icons.Default.Settings
    )

    BoxWithConstraints {
        val isWide = maxWidth > 800.dp

        Scaffold(
            bottomBar = {
                if (!isWide) {
                    NavigationBar {
                        tabs.forEachIndexed { index, (label, icon) ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (isWide) {
                    NavigationRail {
                        tabs.forEachIndexed { index, (label, icon) ->
                            NavigationRailItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                // Main Content
                Column(modifier = Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        0 -> ChatTabScreen(isWide, onNavigateToConference)
                        1 -> ContactListScreen()
                        2 -> GroupListScreen()
                        3 -> SettingsScreen()
                    }
                }
            }
        }
    }
}

@Composable
fun ChatTabScreen(isWide: Boolean, onNavigateToConference: (String) -> Unit, viewModel: ChatViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsState()

    if (isWide) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(300.dp).fillMaxHeight()) {
                ChatList(
                    chats = state.chats,
                    selectedChatId = state.selectedChatId,
                    onChatSelect = { viewModel.handleIntent(ChatContract.Intent.SelectChat(it)) }
                )
            }
            Divider(modifier = Modifier.width(1.dp).fillMaxHeight())
            Box(Modifier.weight(1f).fillMaxHeight()) {
                val selectedChat = state.chats.find { it.id == state.selectedChatId }
                if (selectedChat != null) {
                    ChatDetail(
                        chat = selectedChat,
                        messages = state.messages[selectedChat.id] ?: emptyList(),
                        onSendMessage = { viewModel.handleIntent(ChatContract.Intent.SendMessage(selectedChat.id, it)) },
                        onVideoCall = { onNavigateToConference(selectedChat.id) }
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Select a chat to start messaging")
                    }
                }
            }
        }
    } else {
        ChatList(
            chats = state.chats,
            selectedChatId = state.selectedChatId,
            onChatSelect = { viewModel.handleIntent(ChatContract.Intent.SelectChat(it)) }
        )
    }
}

@Composable
fun ChatList(chats: List<Chat>, selectedChatId: String?, onChatSelect: (String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(chats) { chat ->
            ListItem(
                headlineText = { Text(chat.name) },
                supportingText = { chat.lastMessage?.let { Text(it.content) } },
                modifier = Modifier.clickable { onChatSelect(chat.id) },
                colors = if (chat.id == selectedChatId) {
                    ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                } else {
                    ListItemDefaults.colors()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetail(chat: Chat, messages: List<Message>, onSendMessage: (String) -> Unit, onVideoCall: () -> Unit) {
    var inputText by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(chat.name) },
            actions = {
                IconButton(onClick = onVideoCall) {
                    Icon(Icons.Default.Videocam, contentDescription = "Video Call")
                }
            }
        )
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { message ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (message.senderId == "me") Alignment.End else Alignment.Start
                ) {
                    Surface(
                        color = if (message.senderId == "me") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        if (message.type == xyz.liusui.anki.model.MessageType.Image) {
                            Box(Modifier.size(200.dp).padding(8.dp), contentAlignment = Alignment.Center) {
                                Text("Image: ${message.content}")
                            }
                        } else {
                            Text(message.content, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
            }
        }
        Surface(tonalElevation = 2.dp) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Type a message...") }
                )
                Button(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    },
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text("Send")
                }
            }
        }
    }
}

@Composable
fun ContactListScreen(viewModel: ContactViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsState()

    if (state.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        LazyColumn(Modifier.fillMaxSize()) {
            items(state.contacts) { user ->
                ListItem(
                    headlineText = { Text(user.nickname) },
                    supportingText = { Text(user.status.name) },
                    leadingContent = {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(user.nickname.take(1))
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsState()

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Profile", style = MaterialTheme.typography.titleLarge)
        
        state.currentUser?.let { user ->
            ListItem(
                headlineText = { Text(user.nickname) },
                supportingText = { Text(user.id) },
                leadingContent = {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(user.nickname.take(1), style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                }
            )
        }

        Divider()

        Text("App Settings", style = MaterialTheme.typography.titleLarge)
        
        ListItem(
            headlineText = { Text("Dark Mode") },
            trailingContent = {
                Switch(checked = state.isDarkMode, onCheckedChange = {})
            }
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = { viewModel.handleIntent(SettingsContract.Intent.Logout) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Text("Logout")
        }
    }
}

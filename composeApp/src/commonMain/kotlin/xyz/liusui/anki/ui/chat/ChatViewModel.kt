package xyz.liusui.anki.ui.chat

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import xyz.liusui.anki.repository.ChatRepository
import xyz.liusui.anki.ui.base.BaseViewModel

class ChatViewModel(private val chatRepository: ChatRepository) : BaseViewModel<ChatContract.State, ChatContract.Intent, ChatContract.Effect>(
    ChatContract.State()
) {
    init {
        loadChats()
    }

    override fun handleIntent(intent: ChatContract.Intent) {
        when (intent) {
            ChatContract.Intent.LoadChats -> loadChats()
            is ChatContract.Intent.SelectChat -> selectChat(intent.chatId)
            is ChatContract.Intent.SendMessage -> sendMessage(intent.chatId, intent.content)
        }
    }

    private fun loadChats() {
        viewModelScope.launch {
            chatRepository.getChats().collectLatest { chats ->
                updateState { copy(chats = chats) }
            }
        }
    }

    private fun selectChat(chatId: String) {
        updateState { copy(selectedChatId = chatId) }
        viewModelScope.launch {
            chatRepository.getMessages(chatId).collectLatest { messages ->
                val updatedMessages = currentState.messages.toMutableMap()
                updatedMessages[chatId] = messages
                updateState { copy(messages = updatedMessages) }
            }
        }
    }

    private fun sendMessage(chatId: String, content: String) {
        viewModelScope.launch {
            chatRepository.sendMessage(chatId, content)
        }
    }
}

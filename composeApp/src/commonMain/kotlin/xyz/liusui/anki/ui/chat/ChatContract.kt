package xyz.liusui.anki.ui.chat

import xyz.liusui.anki.base.MviEffect
import xyz.liusui.anki.base.MviIntent
import xyz.liusui.anki.base.MviState
import xyz.liusui.anki.model.Chat
import xyz.liusui.anki.model.Message

class ChatContract {
    data class State(
        val chats: List<Chat> = emptyList(),
        val selectedChatId: String? = null,
        val messages: Map<String, List<Message>> = emptyMap(),
        val isLoading: Boolean = false,
        val error: String? = null
    ) : MviState

    sealed interface Intent : MviIntent {
        data object LoadChats : Intent
        data class SelectChat(val chatId: String) : Intent
        data class SendMessage(val chatId: String, val content: String) : Intent
    }

    sealed interface Effect : MviEffect {
        data class ShowError(val message: String) : Effect
    }
}

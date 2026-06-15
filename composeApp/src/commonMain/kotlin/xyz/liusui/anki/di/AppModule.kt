package xyz.liusui.anki.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import xyz.liusui.anki.ui.login.LoginViewModel
import xyz.liusui.anki.ui.chat.ChatViewModel
import xyz.liusui.anki.ui.contact.ContactViewModel
import xyz.liusui.anki.ui.settings.SettingsViewModel
import xyz.liusui.anki.repository.AuthRepository
import xyz.liusui.anki.repository.ChatRepository

import xyz.liusui.anki.ui.conference.ConferenceViewModel

val appModule = module {
    viewModel { LoginViewModel(get<AuthRepository>()) }
    viewModel { ChatViewModel(get<ChatRepository>()) }
    viewModel { ContactViewModel() }
    viewModel { SettingsViewModel(get()) }
    viewModel { ConferenceViewModel(get(), get()) }
}

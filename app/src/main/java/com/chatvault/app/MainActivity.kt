package com.chatvault.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.chatvault.app.ui.screens.ChatDetailScreen
import com.chatvault.app.ui.screens.DashboardScreen
import com.chatvault.app.ui.screens.OnboardingScreen
import com.chatvault.app.ui.screens.PinLockScreen
import com.chatvault.app.ui.screens.SelectiveContactsScreen
import com.chatvault.app.ui.theme.ChatVaultTheme

sealed interface Screen {
    data object Onboarding : Screen
    data object Dashboard : Screen
    data class ChatDetail(val conversationId: Long) : Screen
    data object SelectiveContacts : Screen
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as ChatVaultApp

        setContent {
            ChatVaultTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var isUnlocked by remember { mutableStateOf(false) }

                    if (!isUnlocked) {
                        PinLockScreen(
                            preferences = app.preferences,
                            onUnlocked = { isUnlocked = true }
                        )
                    } else {
                        var currentScreen by remember {
                            mutableStateOf<Screen>(
                                if (app.preferences.consentAccepted) Screen.Dashboard else Screen.Onboarding
                            )
                        }

                        when (val screen = currentScreen) {
                            Screen.Onboarding -> OnboardingScreen(
                                onContinue = {
                                    app.preferences.consentAccepted = true
                                    currentScreen = Screen.Dashboard
                                }
                            )

                            Screen.Dashboard -> DashboardScreen(
                                chatDao = app.database.chatDao(),
                                preferences = app.preferences,
                                onConversationClick = { id -> currentScreen = Screen.ChatDetail(id) },
                                onManageContactsClick = { currentScreen = Screen.SelectiveContacts }
                            )

                            is Screen.ChatDetail -> ChatDetailScreen(
                                conversationId = screen.conversationId,
                                chatDao = app.database.chatDao(),
                                onBack = { currentScreen = Screen.Dashboard }
                            )

                            Screen.SelectiveContacts -> SelectiveContactsScreen(
                                chatDao = app.database.chatDao(),
                                repository = app.repository,
                                onBack = { currentScreen = Screen.Dashboard }
                            )
                        }
                    }
                }
            }
        }
    }
}

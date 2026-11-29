package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.time2text.app.Time2TextApp
import com.time2text.app.Time2TextApplication
import com.time2text.app.core.notifications.NotificationConstants

class MainActivity : ComponentActivity() {

    private var deepLinkMessageId by mutableLongStateOf(-1L)
    private var deepLinkAutoLaunch by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntentExtras(intent)

        val appContainer = (application as Time2TextApplication).container

        setContent {
            Time2TextApp(
                container = appContainer,
                deepLinkMessageId = deepLinkMessageId,
                deepLinkAutoLaunch = deepLinkAutoLaunch,
                onDeepLinkConsumed = {
                    deepLinkMessageId = -1L
                    deepLinkAutoLaunch = false
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntentExtras(intent)
    }

    private fun parseIntentExtras(intent: Intent?) {
        if (intent == null) return
        val msgId = intent.getLongExtra(NotificationConstants.EXTRA_ACTION_MESSAGE_ID, -1L)
        if (msgId > 0L) {
            deepLinkMessageId = msgId
            deepLinkAutoLaunch = intent.getBooleanExtra(
                NotificationConstants.EXTRA_AUTO_LAUNCH_EXTERNAL,
                false
            )
        }
    }
}

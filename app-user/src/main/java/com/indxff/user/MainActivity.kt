package com.indxff.user

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.indxff.core.nav.UserRoutes
import com.indxff.core.ui.theme.IndxffTheme
import com.indxff.user.navigation.UserNavGraph
import com.indxff.user.vm.AppGateViewModel

class MainActivity : ComponentActivity() {
    private var pendingDeepLinkRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkRoute = parseIndxffDeepLink(intent)

        setContent {
            val gateVm: AppGateViewModel = viewModel()
            val gateState by gateVm.state.collectAsStateWithLifecycle()
            IndxffTheme(darkTheme = gateState.darkTheme) {
                UserNavGraph(
                    gateVm = gateVm,
                    deepLinkRoute = pendingDeepLinkRoute,
                    onConsumeDeepLink = { pendingDeepLinkRoute = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parseIndxffDeepLink(intent)?.let { pendingDeepLinkRoute = it }
    }

    private fun parseIndxffDeepLink(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme != "indxff") return null
        val host = data.host.orEmpty()
        val firstSegment = data.pathSegments.firstOrNull().orEmpty()
        return when (host) {
            "match" -> if (firstSegment.isNotBlank()) "user/match_detail/$firstSegment" else UserRoutes.HOME
            "gift" -> UserRoutes.GIFT_CARD
            "refer" -> UserRoutes.REFER_EARN
            "chat" -> if (firstSegment.isNotBlank()) "user/chat_room/$firstSegment" else UserRoutes.CHAT
            "group" -> if (firstSegment.isNotBlank()) "user/group_room/$firstSegment" else UserRoutes.GROUPS
            "offers" -> UserRoutes.OFFERS
            "promotions" -> UserRoutes.PROMOTIONS
            "notifications" -> UserRoutes.NOTIFICATIONS
            "daily_tasks" -> UserRoutes.DAILY_TASKS
            else -> null
        }
    }
}

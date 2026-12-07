package com.indxff.user.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.indxff.core.ui.theme.IndColors
import com.indxff.user.MainViewModel

@Composable
fun NotificationsScreen(vm: MainViewModel) {
    val list by vm.notifications.collectAsStateWithLifecycle()
    // opening the screen marks everything as seen (the red badge goes away)
    LaunchedEffect(list.size) { vm.markAllSeen() }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionTitle("Notifications") }
        if (list.isEmpty()) item {
            Text("No notifications", Modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(list, key = { it.id }) { n ->
            IndCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    if (n.personal) Box(Modifier.width(3.dp).height(44.dp).background(IndColors.Danger))
                    Icon(
                        if (n.personal) Icons.Filled.Warning else Icons.Filled.Notifications, null,
                        Modifier.padding(horizontal = 10.dp).size(22.dp),
                        tint = if (n.personal) IndColors.Danger else MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(n.title, fontWeight = FontWeight.ExtraBold)
                        Text(n.body, style = MaterialTheme.typography.bodyMedium)
                        if (n.date.isNotEmpty()) Text(n.date, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

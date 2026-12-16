package com.chatvault.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chatvault.app.util.PermissionHelper

@Composable
fun OnboardingScreen(
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    var consentChecked by remember { mutableStateOf(false) }

    val nlsEnabled = PermissionHelper.isNotificationListenerEnabled(context)
    val a11yEnabled = PermissionHelper.isAccessibilityEnabled(context)
    val batteryIgnored = PermissionHelper.isBatteryOptimizationIgnored(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Welcome to ChatVault",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "100% offline, AES-256 encrypted personal chat backup & digital evidence locker.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = consentChecked,
                    onCheckedChange = { consentChecked = it }
                )
                Text(
                    text = "I confirm this app is strictly for backing up my own personal conversations on my own device, not for unauthorized monitoring.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        PermissionCard(
            title = "1. Notification Access (Incoming)",
            description = "Captures incoming WhatsApp messages in the background and detects remote deletions.",
            granted = nlsEnabled,
            onClick = { PermissionHelper.openNotificationListenerSettings(context) }
        )

        PermissionCard(
            title = "2. Accessibility Service (Outgoing & Live)",
            description = "Strictly scoped to WhatsApp. Captures outgoing messages and live active chats. On Android 13+, if greyed out, open App Info > 3-dots > Allow Restricted Settings.",
            granted = a11yEnabled,
            onClick = { PermissionHelper.openAccessibilitySettings(context) },
            secondaryActionLabel = "Open App Info (Android 13+)",
            onSecondaryClick = { PermissionHelper.openAppDetailsSettings(context) }
        )

        PermissionCard(
            title = "3. Battery Optimization Exemption",
            description = "Prevents Xiaomi, Vivo, Realme, and Samsung from killing background sync.",
            granted = batteryIgnored,
            onClick = { PermissionHelper.openBatteryOptimizationSettings(context) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onContinue,
            enabled = consentChecked,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enter ChatVault")
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    granted: Boolean,
    onClick: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (granted) "Granted" else "Required",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
            Text(text = description, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onClick) {
                    Text(if (granted) "Review" else "Grant")
                }
                if (secondaryActionLabel != null && onSecondaryClick != null) {
                    OutlinedButton(onClick = onSecondaryClick) {
                        Text(secondaryActionLabel)
                    }
                }
            }
        }
    }
}

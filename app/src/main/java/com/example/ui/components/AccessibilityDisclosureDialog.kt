package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.MindfulTheme

/**
 * Prominent disclosure shown before opening Android Accessibility Settings,
 * clearly stating why Mindful requests Accessibility Service access and guaranteeing
 * zero screen-content reading or off-device transmission.
 */
@Composable
fun AccessibilityDisclosureDialog(
    onDismiss: () -> Unit,
    onContinueToSettings: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.accessibility_disclosure_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.accessibility_disclosure_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                DisclosureBullet(
                    icon = Icons.Rounded.Block,
                    text = "Detects only foreground app package opens to block apps over their daily limit or during active Focus sessions."
                )
                DisclosureBullet(
                    icon = Icons.Rounded.VisibilityOff,
                    text = "Window content reading is disabled — Mindful never reads messages, passwords, screen text, or keystrokes."
                )
                DisclosureBullet(
                    icon = Icons.Rounded.Lock,
                    text = stringResource(R.string.accessibility_disclosure_privacy)
                )

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "In Android Settings, choose Downloaded Apps → Mindful App Blocker and turn it on.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MindfulTheme.colors.mutedText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onContinueToSettings,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("accessibility_disclosure_continue_button")
            ) {
                Text("Open Settings")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("accessibility_disclosure_cancel_button")
            ) {
                Text("Not Now")
            }
        }
    )
}

@Composable
private fun DisclosureBullet(
    icon: ImageVector,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MindfulTheme.colors.mutedText
        )
    }
}

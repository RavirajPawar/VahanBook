package com.vahanbook.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vahanbook.app.data.model.BackupSnapshot
import com.vahanbook.app.util.Formatters

@Composable
fun BackupInspectorDialog(
    lastBackupTimestamp: Long?,
    backupFileSizeBytes: Long,
    vehicleCount: Int,
    poolTransactionCount: Int,
    isSaving: Boolean,
    pendingRestoreSnapshot: BackupSnapshot?,
    onTriggerBackup: () -> Unit,
    onGetShareUri: () -> Uri?,
    onReadBackupUri: (Uri) -> Unit,
    onConfirmRestore: (BackupSnapshot) -> Unit,
    onDismissRestorePreview: () -> Unit,
    onNoBackupToShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onReadBackupUri(uri)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Backup & Restore") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MetadataRow(
                            label = "Last Backup",
                            value = lastBackupTimestamp?.let { Formatters.formatDateTime(it) }
                                ?: "Not backed up yet"
                        )
                        MetadataRow(
                            label = "Workspace",
                            value = "$vehicleCount vehicles • $poolTransactionCount pool tx"
                        )
                        MetadataRow(
                            label = "File Size",
                            value = if (backupFileSizeBytes > 0L) {
                                Formatters.formatFileSize(backupFileSizeBytes)
                            } else {
                                "—"
                            }
                        )
                        MetadataRow(
                            label = "File",
                            value = "vahanbook_backup.json"
                        )
                    }
                }

                HorizontalDivider()

                FilledTonalButton(
                    onClick = onTriggerBackup,
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Working...")
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Backup,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Back Up Now")
                    }
                }

                OutlinedButton(
                    onClick = {
                        val shareUri = onGetShareUri()
                        if (shareUri == null) {
                            onNoBackupToShare()
                        } else {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                putExtra(
                                    Intent.EXTRA_SUBJECT,
                                    "VahanBook Backup (${Formatters.formatDate(System.currentTimeMillis())})"
                                )
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(
                                Intent.createChooser(sendIntent, "Share VahanBook Backup")
                            )
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share JSON")
                }

                OutlinedButton(
                    onClick = {
                        openDocumentLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import / Restore JSON")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Close")
            }
        }
    )

    if (pendingRestoreSnapshot != null) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) onDismissRestorePreview() },
            title = { Text("Confirm Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This will upsert the following records into the shared Firestore workspace:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MetadataRow("Vehicles", pendingRestoreSnapshot.vehicles.size.toString())
                            MetadataRow(
                                "Pool Entries",
                                pendingRestoreSnapshot.poolTransactions.size.toString()
                            )
                            if (pendingRestoreSnapshot.partnerProfiles.isNotEmpty() ||
                                pendingRestoreSnapshot.customBrands.isNotEmpty()
                            ) {
                                MetadataRow(
                                    "Profiles / Brands",
                                    "${pendingRestoreSnapshot.partnerProfiles.size} profiles • ${pendingRestoreSnapshot.customBrands.size} brands"
                                )
                            }
                            MetadataRow(
                                "Exported By",
                                pendingRestoreSnapshot.exportedBy.ifBlank { "Unknown" }
                            )
                            MetadataRow(
                                "Exported At",
                                pendingRestoreSnapshot.lastBackedUpAt.ifBlank { "Unknown" }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Existing records with matching IDs will be overwritten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmRestore(pendingRestoreSnapshot) },
                    enabled = !isSaving
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restoring...")
                    } else {
                        Text("Restore Data")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissRestorePreview,
                    enabled = !isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MetadataRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

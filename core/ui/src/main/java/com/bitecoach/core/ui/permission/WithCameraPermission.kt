package com.bitecoach.core.ui.permission

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

/**
 * Wraps any composable that requires the camera permission.
 *
 * Behaviour:
 *  1. If permission is already granted → [content] is rendered immediately.
 *  2. If permission is denied and rationale needed → shows an [AlertDialog] explaining why.
 *  3. Otherwise → launches the system permission request automatically.
 *
 * @param onPermissionDenied  Called when the user permanently denies the permission so the
 *                            caller can show a "open settings" message if needed.
 * @param content             The camera-dependent UI to show once permission is granted.
 */
@Composable
fun WithCameraPermission(
    rationale: String = "BiteCoach needs camera access to scan product nutrition labels.",
    onPermissionDenied: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showRationale by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (!granted) {
            permissionDenied = true
            onPermissionDenied()
        }
    }

    when {
        permissionGranted -> content()

        showRationale -> {
            CameraPermissionRationaleDialog(
                rationale = rationale,
                onConfirm = {
                    showRationale = false
                    launcher.launch(Manifest.permission.CAMERA)
                },
                onDismiss = {
                    showRationale = false
                    permissionDenied = true
                    onPermissionDenied()
                },
            )
        }

        permissionDenied -> {
            // Permanent denial — show a nudge for the user to go to settings
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text  = "Camera permission was denied.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    text  = "To scan nutrition labels, please enable camera access in your device Settings → Apps → BiteCoach → Permissions.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        else -> {
            // First request — show rationale before the system dialog
            showRationale = true
        }
    }
}

@Composable
private fun CameraPermissionRationaleDialog(
    rationale: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title   = { Text("Camera permission needed") },
        text    = { Text(rationale) },
        confirmButton = {
            Button(onClick = onConfirm) { Text("Allow") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Not now") }
        },
    )
}

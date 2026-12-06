package dk.appzillo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Viser den dialog der passer til hvor langt opdateringen er nået. */
@Composable
fun UpdateDialog(vm: UpdateViewModel) {
    when (val s = vm.state) {
        UpdateState.Idle -> Unit

        UpdateState.Checking -> AlertDialog(
            onDismissRequest = vm::dismiss,
            title = { Text("Søger efter opdatering …") },
            text = { CircularProgressIndicator() },
            confirmButton = {},
        )

        is UpdateState.UpToDate -> AlertDialog(
            onDismissRequest = vm::dismiss,
            title = { Text("Du har den nyeste version") },
            text = { Text("AppZillo ${s.versionName} er den nyeste. 🎉") },
            confirmButton = { TextButton(onClick = vm::dismiss) { Text("OK") } },
        )

        is UpdateState.Available -> AlertDialog(
            onDismissRequest = vm::dismiss,
            title = { Text("Ny version klar") },
            text = {
                Text(
                    "AppZillo ${s.release.versionName} er klar. Vil du hente og installere den nu? " +
                        "Dine opgaver, XP og streak bliver gemt."
                )
            },
            confirmButton = { TextButton(onClick = { vm.startUpdate(s.release) }) { Text("Opdater") } },
            dismissButton = { TextButton(onClick = vm::dismiss) { Text("Ikke nu") } },
        )

        is UpdateState.NeedsPermission -> AlertDialog(
            onDismissRequest = vm::dismiss,
            title = { Text("Giv lov til opdateringer") },
            text = {
                Text(
                    "Android skal have lov til at AppZillo installerer sine egne opdateringer. " +
                        "Tryk \"Åbn indstillinger\", slå \"Tillad fra denne kilde\" til og gå tilbage. " +
                        "Du skal kun gøre det én gang."
                )
            },
            confirmButton = { TextButton(onClick = vm::openPermissionSettings) { Text("Åbn indstillinger") } },
            dismissButton = { TextButton(onClick = vm::dismiss) { Text("Annuller") } },
        )

        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Henter opdatering …") },
            text = {
                Column {
                    if (s.progress < 0f) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Text("${(s.progress * 100).toInt()} %", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {},
        )

        is UpdateState.Failed -> AlertDialog(
            onDismissRequest = vm::dismiss,
            title = { Text("Opdatering mislykkedes") },
            text = { Text(s.message) },
            confirmButton = { TextButton(onClick = vm::check) { Text("Prøv igen") } },
            dismissButton = { TextButton(onClick = vm::dismiss) { Text("Luk") } },
        )
    }
}

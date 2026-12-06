package dk.appzillo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppZilloTheme {
                AppZilloScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppZilloScreen(vm: GameViewModel = viewModel()) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAddDialog by remember { mutableStateOf(false) }

    // Hvis appen har ligget i baggrunden natten over, skal der komme en ny dag.
    // Tjekker også GitHub for en ny version (højst én gang i timen).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.refreshDay()
        vm.checkForUpdates()
    }
    val uriHandler = LocalUriHandler.current

    fun announce(message: String?) {
        if (message == null) return
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("AppZillo", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { vm.checkForUpdates(manual = true) { announce(it) } }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Tjek for opdatering")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Ny opgave") },
            )
        },
    ) { padding ->
        val state = vm.state
        val today = vm.today
        val doneCount = state.tasks.count { it.isDone(today) }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            vm.availableUpdate?.let { update ->
                item {
                    UpdateCard(
                        update = update,
                        onDownload = { uriHandler.openUri(update.downloadUrl) },
                        onLater = { vm.dismissUpdate() },
                    )
                }
            }
            item { ProgressCard(vm.level, vm.visibleStreak) }
            item {
                ChallengeCard(
                    challenge = vm.challenge,
                    done = state.challengeDone,
                    skipsLeft = vm.skipsLeft,
                    onComplete = { announce(vm.completeChallenge()) },
                    onSkip = { vm.skipChallenge() },
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Dagens opgaver",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "$doneCount / ${state.tasks.size}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (state.tasks.isEmpty()) {
                item {
                    Text(
                        "Ingen opgaver endnu. Tryk på \"Ny opgave\" for at tilføje en.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            items(state.tasks, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    done = task.isDone(today),
                    onToggle = { announce(vm.toggleTask(task.id)) },
                    onDelete = { vm.deleteTask(task.id) },
                )
            }
            if (state.tasks.isNotEmpty() && doneCount == state.tasks.size) {
                item {
                    Text(
                        "🌟 Alle dagens opgaver er klaret – godt gået!",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            item {
                Text(
                    "Version ${vm.installedVersion}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, xp ->
                vm.addTask(title, xp)
                showAddDialog = false
            },
        )
    }
}

@Composable
fun UpdateCard(update: AppUpdate, onDownload: () -> Unit, onLater: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("⬆️ Ny version klar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "AppZillo ${update.versionName} ligger på GitHub. Hent den og åbn filen for at opdatere – dine point bliver gemt.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onDownload) { Text("Hent opdatering") }
                TextButton(onClick = onLater) { Text("Senere") }
            }
        }
    }
}

@Composable
fun ProgressCard(level: LevelInfo, streak: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Level ${level.level}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(level.title, style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (streak > 0) "🔥" else "🪵", fontSize = 32.sp)
                    Text(
                        if (streak == 1) "1 dag" else "$streak dage",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { level.progress },
                modifier = Modifier.fillMaxWidth().height(10.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${level.xpIntoLevel} / ${level.xpForNext} XP til næste level",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
fun ChallengeCard(
    challenge: Challenge,
    done: Boolean,
    skipsLeft: Int,
    onComplete: () -> Unit,
    onSkip: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Dagens udfordring", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(challenge.emoji, fontSize = 36.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(challenge.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("+${challenge.xp} XP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(challenge.description, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            if (done) {
                Text("✅ Klaret! Kom tilbage i morgen for en ny udfordring.", style = MaterialTheme.typography.titleSmall)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onComplete) { Text("Klaret!") }
                    OutlinedButton(onClick = onSkip, enabled = skipsLeft > 0) {
                        Text("Byt ($skipsLeft tilbage)")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskRow(task: DailyTask, done: Boolean, onToggle: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth(), onClick = onToggle) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = done, onCheckedChange = { onToggle() })
            Text(
                task.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            Text(
                "+${task.xp} XP",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Filled.Delete, contentDescription = "Slet opgave")
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Slet opgave?") },
            text = { Text("\"${task.title}\" bliver fjernet fra din liste.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Slet") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Annuller") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskDialog(onDismiss: () -> Unit, onAdd: (String, Int) -> Unit) {
    var title by remember { mutableStateOf("") }
    var xp by remember { mutableIntStateOf(10) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ny daglig opgave") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Hvad skal du gøre?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text("Hvor svær er den?", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5 to "Let", 10 to "Middel", 20 to "Svær").forEach { (value, label) ->
                        FilterChip(
                            selected = xp == value,
                            onClick = { xp = value },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(title, xp) }, enabled = title.isNotBlank()) { Text("Tilføj") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuller") }
        },
    )
}

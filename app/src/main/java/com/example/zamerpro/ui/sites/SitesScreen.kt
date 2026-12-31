package com.example.zamerpro.ui.sites

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.zamerpro.di.AppViewModelProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SitesScreen(onBack: () -> Unit, onSignIn: () -> Unit, onOpenSite: (String) -> Unit) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: SitesViewModel = viewModel(factory = AppViewModelProvider(application))
    val state by viewModel.state.collectAsStateWithLifecycle()
    var nameDialog by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.refresh() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Общие объекты") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (state.signedIn) {
                        IconButton(onClick = { nameDialog = true }) {
                            Icon(Icons.Default.Person, contentDescription = "Моё имя")
                        }
                    }
                },
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let {
                Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error)
            }
            if (!state.signedIn) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Чтобы переписываться с участниками объектов, войдите по номеру телефона.")
                    Button(onClick = onSignIn) { Text("Войти") }
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(state.invites, key = { "invite-${it.siteId}" }) { invite ->
                        Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Column(Modifier.padding(16.dp)) {
                                Text(invite.siteName, style = MaterialTheme.typography.titleMedium)
                                Text("Приглашает ${invite.invitedBy}")
                                Row {
                                    TextButton(onClick = { viewModel.answer(invite.siteId, true) }) {
                                        Text("Принять")
                                    }
                                    TextButton(onClick = { viewModel.answer(invite.siteId, false) }) {
                                        Text("Отклонить")
                                    }
                                }
                            }
                        }
                    }
                    items(state.sites, key = { it.id }) { site ->
                        Text(
                            site.name,
                            Modifier.fillMaxWidth().clickable { onOpenSite(site.id) }.padding(16.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    if (state.sites.isEmpty() && state.invites.isEmpty() && !state.isLoading) {
                        item {
                            Text(
                                "Пока пусто. Откройте свой объект и нажмите «Участники», " +
                                    "или дождитесь приглашения.",
                                Modifier.padding(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (nameDialog) {
        var name by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { nameDialog = false },
            title = { Text("Как вас показывать участникам") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it.take(100) }, singleLine = true)
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        nameDialog = false
                        viewModel.setName(name)
                    },
                ) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { nameDialog = false }) { Text("Отмена") } },
        )
    }
}

package com.example.zamerpro.ui.sites

import android.app.Application
import android.widget.Toast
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.zamerpro.di.AppViewModelProvider

private class Confirmation(val title: String, val action: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteScreen(siteId: String, onBack: () -> Unit, onOpenChat: (String?) -> Unit) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: SiteViewModel =
        viewModel(factory = AppViewModelProvider(application, siteId = siteId))
    val state by viewModel.state.collectAsStateWithLifecycle()
    var phone by rememberSaveable { mutableStateOf("") }
    var confirmation by remember { mutableStateOf<Confirmation?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.refresh() }
    }
    LaunchedEffect(state.closed) {
        if (state.closed) onBack()
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Button(onClick = { onOpenChat(null) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Общий чат")
                    }
                    if (state.isOwner) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Номер нового участника") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { viewModel.invite(phone) },
                            enabled = !state.isLoading && phone.isNotBlank(),
                        ) { Text("Пригласить") }
                    }
                    Text("Участники", style = MaterialTheme.typography.titleMedium)
                }
            }
            items(state.members, key = { it.userId }) { member ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        val suffix = when {
                            member.userId == state.myUserId -> " (вы)"
                            member.isOwner -> " (создатель)"
                            else -> ""
                        }
                        Text(member.title + suffix)
                        if (member.name.isNotBlank()) {
                            Text(member.phone, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (member.userId != state.myUserId) {
                        TextButton(onClick = { onOpenChat(member.userId) }) { Text("Написать") }
                    }
                    if (state.isOwner && member.userId != state.myUserId) {
                        TextButton(onClick = {
                            confirmation = Confirmation("Удалить ${member.title} из объекта?") {
                                viewModel.remove(member.userId)
                            }
                        }) { Text("Удалить") }
                    }
                }
                HorizontalDivider()
            }
            item {
                TextButton(
                    onClick = {
                        confirmation = if (state.isOwner) {
                            Confirmation("Удалить общий объект вместе с перепиской?", viewModel::delete)
                        } else {
                            Confirmation("Выйти из объекта?", viewModel::leave)
                        }
                    },
                    enabled = state.myUserId != null,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text(
                        if (state.isOwner) "Удалить общий объект" else "Выйти из объекта",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    confirmation?.let { current ->
        AlertDialog(
            onDismissRequest = { confirmation = null },
            title = { Text(current.title) },
            confirmButton = {
                TextButton(onClick = {
                    confirmation = null
                    current.action()
                }) { Text("Да") }
            },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text("Отмена") } },
        )
    }
}

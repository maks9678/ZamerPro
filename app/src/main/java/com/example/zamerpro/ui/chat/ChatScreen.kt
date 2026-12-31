package com.example.zamerpro.ui.chat

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.zamerpro.data.chat.Attachment
import com.example.zamerpro.data.chat.Message
import com.example.zamerpro.di.AppViewModelProvider
import kotlinx.coroutines.delay
import java.io.File
import java.text.DateFormat
import java.util.Date

private const val POLL_MS = 3_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(siteId: String, peerId: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: ChatViewModel = viewModel(
        factory = AppViewModelProvider(application, siteId = siteId, peerId = peerId)
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // Опрашиваем сервер только пока чат на экране
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.sync()
                delay(POLL_MS)
            }
        }
    }
    LaunchedEffect(state.closed) {
        if (state.closed) onBack()
    }
    // Новое сообщение прокручивает список, только если человек не читает историю
    val last = state.messages.lastOrNull()
    LaunchedEffect(last?.seq) {
        if (last != null && (last.senderId == state.myUserId || listState.firstVisibleItemIndex <= 1)) {
            listState.animateScrollToItem(0)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
        ) {
            LazyColumn(
                state = listState,
                reverseLayout = true,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.messages.asReversed(), key = { it.seq }) { message ->
                    val mine = message.senderId == state.myUserId
                    MessageBubble(
                        message = message,
                        author = if (mine || peerId != null) null
                        else state.members[message.senderId]?.title ?: "Бывший участник",
                        mine = mine,
                        files = state.files,
                        loadingFiles = state.loadingFiles,
                        onLoad = viewModel::load,
                        onOpen = { openFile(context, it) },
                    )
                }
                if (state.hasOlder) {
                    item {
                        TextButton(onClick = viewModel::loadOlder, modifier = Modifier.fillMaxWidth()) {
                            Text("Показать раньше")
                        }
                    }
                }
            }
            state.error?.let {
                Text(it, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error)
            }
            PendingFiles(state.pending, enabled = !state.isSending, onRemove = viewModel::removePending)
            if (state.isSending) LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AttachButton(onPicked = viewModel::attach)
                OutlinedTextField(
                    value = state.draft,
                    onValueChange = viewModel::onDraftChange,
                    placeholder = { Text("Сообщение") },
                    maxLines = 4,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = viewModel::send,
                    enabled = !state.isSending &&
                        (state.draft.isNotBlank() || state.pending.isNotEmpty()),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить")
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: Message,
    author: String?,
    mine: Boolean,
    files: Map<String, File>,
    loadingFiles: Set<String>,
    onLoad: (Attachment) -> Unit,
    onOpen: (File) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (mine) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            Column(Modifier.padding(12.dp)) {
                author?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
                message.attachments.forEach { attachment ->
                    AttachmentView(
                        attachment = attachment,
                        file = files[attachment.id],
                        isLoading = attachment.id in loadingFiles,
                        onLoad = { onLoad(attachment) },
                        onOpen = onOpen,
                    )
                }
                if (message.text.isNotEmpty()) Text(message.text)
                Text(
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(Date(message.sentAt)),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

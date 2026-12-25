package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.ChatStatus
import com.example.data.model.PrivateChat
import com.example.data.model.SightingCareStatus
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun PrivateChatsListScreen(
  chatsState: UiState<List<PrivateChat>>,
  currentUserId: String,
  onOpenChat: (PrivateChat) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
      Text(
        text = "Chats Privados",
        style = MaterialTheme.typography.headlineSmall,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Solo tú y la otra persona acceden a cada chat. Tu teléfono, correo y domicilio permanecen ocultos.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }

    when (chatsState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(chatsState.message, color = MaterialTheme.colorScheme.error)
        }
      }
      is UiState.Success -> {
        if (chatsState.data.isEmpty()) {
          Column(
            modifier = Modifier.fillMaxSize().padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Rounded.ChatBubbleOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(56.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Aún no tienes conversaciones",
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Cuando alguien te escriba por una mascota perdida o resguardada, la charla segura aparecerá aquí.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(chatsState.data, key = { it.id }) { chat ->
              val isSheltered = chat.careStatus == SightingCareStatus.SHELTERED_AT_HOME.wire
              val isAdoption = chat.postType == "ADOPTION" || chat.careStatus == "ADOPTION"
              val isClosed = chat.statusEnum() == ChatStatus.CLOSED
              Card(
                onClick = { onOpenChat(chat) },
                shape = MaterialTheme.shapes.large,
                colors =
                  CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                  ),
                modifier = Modifier.fillMaxWidth().testTag("chat_item_${chat.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    color =
                      if (isSheltered || isAdoption) MaterialTheme.colorScheme.tertiaryContainer
                      else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(46.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector =
                          when {
                            isSheltered -> Icons.Rounded.Home
                            isAdoption -> Icons.Rounded.Favorite
                            else -> Icons.Rounded.Pets
                          },
                        contentDescription = null,
                        tint =
                          if (isSheltered || isAdoption) MaterialTheme.colorScheme.onTertiaryContainer
                          else MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = chat.otherPartyAlias(currentUserId),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      if (isClosed) {
                        Surface(
                          color = MaterialTheme.colorScheme.surfaceContainerHigh,
                          shape = RoundedCornerShape(8.dp),
                        ) {
                          Text(
                            text = "Cerrado",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                          )
                        }
                      }
                    }
                    Text(
                      text =
                        when {
                          isSheltered -> "${chat.postTitle} · Resguardada en casa"
                          isAdoption -> "${chat.postTitle} · En adopción"
                          else -> chat.postTitle
                        },
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = chat.lastMessagePreview.ifBlank { "Sin mensajes aún" },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateChatThreadScreen(
  chat: PrivateChat,
  messagesState: UiState<List<ChatMessage>>,
  currentUserId: String,
  onSendMessage: suspend (String) -> Result<Unit>,
  onCloseChat: () -> Unit,
  onBlockOtherUser: (otherUid: String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }

  val scope = rememberCoroutineScope()
  val listState = rememberLazyListState()
  var messageText by remember { mutableStateOf("") }
  var isSending by remember { mutableStateOf(false) }
  var showMenu by remember { mutableStateOf(false) }
  var sendError by remember { mutableStateOf<String?>(null) }

  val otherUid = if (chat.ownerUid == currentUserId) chat.requesterUid else chat.ownerUid
  val otherAlias = chat.otherPartyAlias(currentUserId)
  val isClosed = chat.statusEnum() == ChatStatus.CLOSED

  var lastListHeightPx by remember { mutableStateOf(0) }
  val messageCount = (messagesState as? UiState.Success)?.data?.size ?: 0

  LaunchedEffect(messageCount, lastListHeightPx) {
    if (messageCount > 0) {
      listState.scrollToItem(messageCount - 1)
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = {
          Column {
            Text(
              text = otherAlias,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                when {
                  chat.careStatus == SightingCareStatus.SHELTERED_AT_HOME.wire ->
                    "${chat.postTitle} · Resguardada en casa"
                  chat.postType == "ADOPTION" || chat.careStatus == "ADOPTION" ->
                    "${chat.postTitle} · En adopción"
                  else -> chat.postTitle
                },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver a chats")
          }
        },
        actions = {
          Box {
            IconButton(onClick = { showMenu = true }) {
              Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones de seguridad")
            }
            DropdownMenu(
              expanded = showMenu,
              onDismissRequest = { showMenu = false },
            ) {
              if (!isClosed) {
                DropdownMenuItem(
                  text = { Text("Cerrar conversación") },
                  leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                  onClick = {
                    showMenu = false
                    onCloseChat()
                  },
                )
              }
              DropdownMenuItem(
                text = { Text("Bloquear a $otherAlias") },
                leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                onClick = {
                  showMenu = false
                  onBlockOtherUser(otherUid)
                  onBack()
                },
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      ) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Chat privado seguro. Acuerda encuentros en lugares públicos y evita compartir datos bancarios o tu domicilio exacto.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }

      Box(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .onSizeChanged { size ->
              if (size.height != lastListHeightPx) {
                lastListHeightPx = size.height
              }
            }
      ) {
        when (messagesState) {
          is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          }
          is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
              Text(messagesState.message, color = MaterialTheme.colorScheme.error)
            }
          }
          is UiState.Success -> {
            if (messagesState.data.isEmpty()) {
              Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                  text = "Envía el primer mensaje para coordinar de forma segura sin compartir tu teléfono ni dirección.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            } else {
              LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(messagesState.data, key = { it.id }) { msg ->
                  val isMine = msg.senderUid == currentUserId
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                  ) {
                    Surface(
                      color =
                        if (isMine) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                      shape =
                        RoundedCornerShape(
                          topStart = 18.dp,
                          topEnd = 18.dp,
                          bottomStart = if (isMine) 18.dp else 4.dp,
                          bottomEnd = if (isMine) 4.dp else 18.dp,
                        ),
                      modifier = Modifier.widthIn(max = 290.dp),
                    ) {
                      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                          text = msg.text,
                          style = MaterialTheme.typography.bodyMedium,
                          color =
                            if (isMine) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                        )
                        val ts = msg.createdAt?.toDate()?.time
                        if (ts != null) {
                          Spacer(modifier = Modifier.height(2.dp))
                          Text(
                            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts)),
                            style = MaterialTheme.typography.labelSmall,
                            color =
                              if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                              else MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      if (sendError != null) {
        Text(
          text = sendError.orEmpty(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
      }

      if (isClosed) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Esta conversación fue cerrada.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      } else {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          tonalElevation = 2.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = messageText,
              onValueChange = { messageText = it.take(500) },
              placeholder = { Text("Escribe un mensaje privado...") },
              maxLines = 4,
              modifier = Modifier.weight(1f).testTag("chat_message_input"),
            )
            FilledIconButton(
              onClick = {
                val draft = messageText.trim()
                if (draft.isEmpty() || isSending) return@FilledIconButton
                isSending = true
                sendError = null
                scope.launch {
                  val result = onSendMessage(draft)
                  isSending = false
                  if (result.isSuccess) {
                    messageText = ""
                  } else {
                    sendError = result.exceptionOrNull()?.localizedMessage ?: "No se pudo enviar."
                  }
                }
              },
              enabled = !isSending && messageText.isNotBlank(),
              modifier = Modifier.padding(bottom = 4.dp).size(48.dp).testTag("send_chat_message_button"),
            ) {
              if (isSending) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              } else {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar mensaje")
              }
            }
          }
        }
      }
      }
    }
  }
}

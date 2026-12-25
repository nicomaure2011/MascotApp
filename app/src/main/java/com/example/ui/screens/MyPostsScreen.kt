package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Streetview
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AdoptionPetReport
import com.example.data.model.AdoptionStatus
import com.example.data.model.LostPetReport
import com.example.data.model.LostPetStatus
import com.example.data.model.ReportedSighting
import com.example.data.model.SightingCareStatus
import com.example.data.model.SightingStatus
import com.example.ui.components.PetBase64Photo
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyPostsScreen(
  currentAlias: String,
  fuzzyLocationDefault: Boolean,
  isDeletingAccount: Boolean,
  myLostPetsState: UiState<List<LostPetReport>>,
  mySightingsState: UiState<List<ReportedSighting>>,
  myAdoptionsState: UiState<List<AdoptionPetReport>>,
  onSavePrivacyPreferences: (alias: String, fuzzyDefault: Boolean) -> Unit,
  onMarkLostPetFound: (String) -> Unit,
  onDeleteLostPet: (String) -> Unit,
  onUpdateSightingCareStatus: (String, SightingCareStatus) -> Unit,
  onMarkSightingResolved: (String) -> Unit,
  onDeleteSighting: (String) -> Unit,
  onMarkAdoptionAdopted: (String) -> Unit,
  onDeleteAdoption: (String) -> Unit,
  onDeleteAllMyDataAndSignOut: () -> Unit,
  isCheckingUpdate: Boolean = false,
  updateStatusMessage: String? = null,
  onCheckForUpdates: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var aliasDraft by remember(currentAlias) { mutableStateOf(currentAlias) }
  var fuzzyDraft by remember(fuzzyLocationDefault) { mutableStateOf(fuzzyLocationDefault) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "Privacidad y Mis Avisos",
          style = MaterialTheme.typography.headlineSmall,
        )
      }

      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Controles de Privacidad",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Text(
              text = "Tu correo de Google, teléfono y domicilio nunca se muestran al público. Elige el alias visible en tus avisos y chats.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
              value = aliasDraft,
              onValueChange = { aliasDraft = it.take(40) },
              label = { Text("Alias público en MascotApp") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("privacy_alias_input"),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = "Desenfocar ubicación exacta por defecto",
                  style = MaterialTheme.typography.labelLarge,
                )
                Text(
                  text = "Mueve el pin ~400 m automáticamente al publicar.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = fuzzyDraft,
                onCheckedChange = { fuzzyDraft = it },
                modifier = Modifier.testTag("privacy_fuzzy_switch"),
              )
            }
            Button(
              onClick = { onSavePrivacyPreferences(aliasDraft, fuzzyDraft) },
              enabled = aliasDraft.trim().length >= 2,
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save_privacy_button"),
            ) {
              Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Guardar preferencias")
            }
          }
        }
      }

      item {
        Text(
          text = "Perdí mi mascota",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      when (myLostPetsState) {
        is UiState.Loading -> {
          item { LoadingBlock() }
        }
        is UiState.Error -> {
          item { Text(myLostPetsState.message, color = MaterialTheme.colorScheme.error) }
        }
        is UiState.Success -> {
          if (myLostPetsState.data.isEmpty()) {
            item { EmptyPostsBox("Aún no publicaste búsquedas de mascotas perdidas.") }
          } else {
            items(myLostPetsState.data, key = { "my_lost_${it.id}" }) { pet ->
              val isFound = pet.statusEnum() == LostPetStatus.FOUND
              Card(
                shape = MaterialTheme.shapes.large,
                colors =
                  CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                  ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    PetBase64Photo(
                      base64 = pet.photoBase64,
                      contentDescription = pet.petName,
                      modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.medium),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(pet.petName, style = MaterialTheme.typography.titleMedium)
                      Text(
                        "${pet.speciesEnum().label} · ${pet.locality}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = if (isFound) "Estado: ¡Encontrada!" else "Estado: Búsqueda activa",
                        style = MaterialTheme.typography.labelMedium,
                        color =
                          if (isFound) MaterialTheme.colorScheme.secondary
                          else MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(10.dp))
                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    if (!isFound) {
                      FilledTonalButton(
                        onClick = { onMarkLostPetFound(pet.id) },
                        modifier = Modifier.heightIn(min = 48.dp),
                      ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("¡Ya apareció!")
                      }
                    }
                    OutlinedButton(
                      onClick = { onDeleteLostPet(pet.id) },
                      modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                      Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Eliminar")
                    }
                  }
                }
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Mis Avistamientos y Resguardos",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.secondary,
        )
      }

      when (mySightingsState) {
        is UiState.Loading -> {
          item { LoadingBlock() }
        }
        is UiState.Error -> {
          item { Text(mySightingsState.message, color = MaterialTheme.colorScheme.error) }
        }
        is UiState.Success -> {
          if (mySightingsState.data.isEmpty()) {
            item { EmptyPostsBox("Aún no reportaste avistamientos ni mascotas resguardadas.") }
          } else {
            items(mySightingsState.data, key = { "my_sight_${it.id}" }) { sighting ->
              val resolved = sighting.statusEnum() == SightingStatus.RESOLVED
              val isSheltered = sighting.careStatusEnum() == SightingCareStatus.SHELTERED_AT_HOME
              Card(
                shape = MaterialTheme.shapes.large,
                colors =
                  CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                  ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    PetBase64Photo(
                      base64 = sighting.photoBase64,
                      contentDescription = "Foto de avistamiento",
                      modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.medium),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        "${sighting.speciesEnum().label} · ${sighting.color}",
                        style = MaterialTheme.typography.titleMedium,
                      )
                      Text(
                        sighting.details,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text =
                          when {
                            resolved -> "Estado: Reunida / Resuelto"
                            isSheltered -> "Resguardada en tu hogar temporal"
                            else -> "Vista en la calle"
                          },
                        style = MaterialTheme.typography.labelMedium,
                        color =
                          if (isSheltered) MaterialTheme.colorScheme.tertiary
                          else MaterialTheme.colorScheme.secondary,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(10.dp))
                  if (!resolved) {
                    val targetStatus =
                      if (isSheltered) SightingCareStatus.IN_STREET
                      else SightingCareStatus.SHELTERED_AT_HOME
                    OutlinedButton(
                      onClick = { onUpdateSightingCareStatus(sighting.id, targetStatus) },
                      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                      Icon(
                        imageVector = if (isSheltered) Icons.Rounded.Streetview else Icons.Rounded.Home,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        if (isSheltered) "Cambiar a vista en la calle"
                        else "Marcar como resguardada en casa"
                      )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                  }
                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    if (!resolved) {
                      FilledTonalButton(
                        onClick = { onMarkSightingResolved(sighting.id) },
                        modifier = Modifier.heightIn(min = 48.dp),
                      ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Marcar reunida")
                      }
                    }
                    OutlinedButton(
                      onClick = { onDeleteSighting(sighting.id) },
                      modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                      Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Eliminar")
                    }
                  }
                }
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Mis Publicaciones en Adopción",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.tertiary,
        )
      }

      when (myAdoptionsState) {
        is UiState.Loading -> {
          item { LoadingBlock() }
        }
        is UiState.Error -> {
          item { Text(myAdoptionsState.message, color = MaterialTheme.colorScheme.error) }
        }
        is UiState.Success -> {
          if (myAdoptionsState.data.isEmpty()) {
            item { EmptyPostsBox("Aún no publicaste mascotas en adopción responsable.") }
          } else {
            items(myAdoptionsState.data, key = { "my_adopt_${it.id}" }) { adoption ->
              val isAdopted = adoption.statusEnum() == AdoptionStatus.ADOPTED
              Card(
                shape = MaterialTheme.shapes.large,
                colors =
                  CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                  ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    if (adoption.photoBase64.isNotBlank()) {
                      PetBase64Photo(
                        base64 = adoption.photoBase64,
                        contentDescription = adoption.displayTitle(),
                        modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.medium),
                      )
                    } else {
                      Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.size(72.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                          )
                        }
                      }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(adoption.displayTitle(), style = MaterialTheme.typography.titleMedium)
                      Text(
                        "${adoption.speciesEnum().label} · ${adoption.locality}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        text = if (isAdopted) "Estado: ¡Adoptada!" else "Estado: En adopción responsable",
                        style = MaterialTheme.typography.labelMedium,
                        color =
                          if (isAdopted) MaterialTheme.colorScheme.secondary
                          else MaterialTheme.colorScheme.tertiary,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(10.dp))
                  FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    if (!isAdopted) {
                      FilledTonalButton(
                        onClick = { onMarkAdoptionAdopted(adoption.id) },
                        modifier = Modifier.heightIn(min = 48.dp),
                      ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("¡Adoptada!")
                      }
                    }
                    OutlinedButton(
                      onClick = { onDeleteAdoption(adoption.id) },
                      modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                      Icon(Icons.Rounded.Delete, contentDescription = "Eliminar", modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Eliminar")
                    }
                  }
                }
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(8.dp))
        Card(
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Versión y actualizaciones",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Text(
              text = "Instalada: v${BuildConfig.VERSION_NAME} (compilación ${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!updateStatusMessage.isNullOrBlank()) {
              Text(
                text = updateStatusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            OutlinedButton(
              onClick = onCheckForUpdates,
              enabled = !isCheckingUpdate,
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("check_updates_button"),
            ) {
              if (isCheckingUpdate) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buscando...")
              } else {
                Icon(
                  Icons.Rounded.SystemUpdate,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buscar actualizaciones")
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Control total de tus datos",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.error,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Puedes borrar permanentemente todas tus publicaciones, chats privados y perfil de MascotApp cuando quieras.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = { showDeleteConfirm = true },
              enabled = !isDeletingAccount,
              colors =
                ButtonDefaults.outlinedButtonColors(
                  contentColor = MaterialTheme.colorScheme.error,
                ),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("delete_all_data_button"),
            ) {
              if (isDeletingAccount) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Eliminando datos...")
              } else {
                Icon(
                  Icons.Rounded.DeleteForever,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Eliminar mis avisos y cuenta")
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("¿Eliminar todos tus datos?") },
      text = {
        Text(
          "Esta acción eliminará tus avisos de mascotas perdidas, avistamientos, publicaciones en adopción, conversaciones privadas y perfil de MascotApp, y cerrará tu sesión."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDeleteAllMyDataAndSignOut()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
          Text("Sí, eliminar todo")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Cancelar")
        }
      },
    )
  }
}

@Composable
private fun LoadingBlock() {
  Box(
    modifier = Modifier.fillMaxWidth().padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    CircularProgressIndicator()
  }
}

@Composable
private fun EmptyPostsBox(message: String) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      modifier = Modifier.padding(14.dp),
    )
  }
}

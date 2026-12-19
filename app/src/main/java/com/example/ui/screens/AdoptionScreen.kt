package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AdoptionFilters
import com.example.data.model.AdoptionPetReport
import com.example.data.model.PetSpecies
import com.example.ui.components.PetBase64Photo
import com.example.ui.components.ReportSafetyDialog
import com.example.ui.components.ZoneSelectorFields
import com.example.ui.viewmodel.UiState

@Composable
fun AdoptionScreen(
  state: UiState<List<AdoptionPetReport>>,
  filters: AdoptionFilters,
  currentUserId: String,
  onFiltersChange: ((AdoptionFilters) -> AdoptionFilters) -> Unit,
  onResetFilters: () -> Unit,
  onOpenCreateAdoption: () -> Unit,
  onStartPrivateChatForAdoption: (AdoptionPetReport) -> Unit,
  onOpenMyChats: () -> Unit,
  onReportPost: (adoptionId: String, reason: String) -> Unit,
  onBlockUser: (userId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showFilters by remember { mutableStateOf(false) }
  var selectedAdoption by remember { mutableStateOf<AdoptionPetReport?>(null) }
  val isEmptyListState = state is UiState.Success && state.data.isEmpty()

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(
          text = "En adopción",
          style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Favorite,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Adopción responsable y privada. Toda comunicación se realiza por chat privado dentro de MascotApp.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = filters.queryText,
            onValueChange = { text -> onFiltersChange { it.copy(queryText = text) } },
            placeholder = { Text("Buscar por descripción, barrio...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("adoption_search_input"),
          )
          Surface(
            color =
              if (showFilters) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.small,
          ) {
            IconButton(
              onClick = { showFilters = !showFilters },
              modifier = Modifier.testTag("toggle_adoption_filters_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.FilterList,
                contentDescription = "Filtros por zona",
                tint =
                  if (showFilters) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PetSpecies.entries.forEach { sp ->
            item {
              FilterChip(
                selected = filters.species == sp,
                onClick = {
                  onFiltersChange {
                    it.copy(species = if (it.species == sp) null else sp)
                  }
                },
                label = { Text(sp.label) },
                modifier = Modifier.testTag("adoption_species_chip_${sp.wire}"),
              )
            }
          }
        }

        AnimatedVisibility(visible = showFilters) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              ZoneSelectorFields(
                province = filters.province,
                department = filters.department,
                locality = filters.locality,
                onProvinceChange = { prov, _ ->
                  onFiltersChange { it.copy(province = prov, department = "", locality = "") }
                },
                onDepartmentChange = { dept ->
                  onFiltersChange { it.copy(department = dept, locality = "") }
                },
                onLocalityChange = { loc ->
                  onFiltersChange { it.copy(locality = loc) }
                },
                allowAllOption = true,
              )
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onResetFilters) {
                  Text("Limpiar filtros")
                }
              }
            }
          }
        }
      }

      when (state) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = MaterialTheme.colorScheme.error)
          }
        }
        is UiState.Success -> {
          if (state.data.isEmpty()) {
            Column(
              modifier =
                Modifier
                  .fillMaxSize()
                  .verticalScroll(rememberScrollState())
                  .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Pets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp),
              )
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = "No hay mascotas en adopción con esos filtros",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Si tienes una mascota para dar en adopción responsable, publica su historia aquí.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(16.dp))
              Button(
                onClick = onOpenCreateAdoption,
                modifier = Modifier.heightIn(min = 48.dp).testTag("empty_create_adoption_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Dar en adopción")
              }
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(state.data, key = { it.id }) { adoption ->
                AdoptionPetCard(
                  report = adoption,
                  onClick = { selectedAdoption = adoption },
                )
              }
            }
          }
        }
      }
    }

    if (!isEmptyListState) {
      ExtendedFloatingActionButton(
        onClick = onOpenCreateAdoption,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text("Publicar adopción", maxLines = 1) },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier =
          Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp)
            .testTag("fab_create_adoption"),
      )
    }
  }

  selectedAdoption?.let { adoption ->
    AdoptionPetDetailDialog(
      report = adoption,
      currentUserId = currentUserId,
      onStartPrivateChat = { onStartPrivateChatForAdoption(adoption) },
      onOpenMyChats = onOpenMyChats,
      onReportPost = { reason -> onReportPost(adoption.id, reason) },
      onBlockUser = { onBlockUser(adoption.userId) },
      onDismiss = { selectedAdoption = null },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdoptionPetCard(
  report: AdoptionPetReport,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("adoption_card_${report.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      PetBase64Photo(
        base64 = report.photoBase64,
        contentDescription = "Foto de ${report.displayTitle()}",
        emptyLabel = report.speciesEnum().label,
        modifier = Modifier.size(92.dp).clip(MaterialTheme.shapes.medium),
      )

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = report.displayTitle(),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = report.speciesEnum().label,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = report.authorName,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = report.situationDetails,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${report.locality}, ${report.department}, ${report.province}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun AdoptionPetDetailDialog(
  report: AdoptionPetReport,
  currentUserId: String,
  onStartPrivateChat: () -> Unit,
  onOpenMyChats: () -> Unit,
  onReportPost: (reason: String) -> Unit,
  onBlockUser: () -> Unit,
  onDismiss: () -> Unit,
) {
  var showSafetyDialog by remember { mutableStateOf(false) }
  val isOwnPost = report.userId == currentUserId

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = report.displayTitle(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Publicado por ${report.authorName}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (!isOwnPost) {
              IconButton(onClick = { showSafetyDialog = true }) {
                Icon(
                  Icons.Rounded.Flag,
                  contentDescription = "Reportar o bloquear",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            IconButton(onClick = onDismiss) {
              Icon(Icons.Rounded.Close, contentDescription = "Cerrar detalle")
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          PetBase64Photo(
            base64 = report.photoBase64,
            contentDescription = "Foto de ${report.displayTitle()}",
            emptyLabel = report.speciesEnum().label,
            modifier =
              Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(MaterialTheme.shapes.large),
          )

          Spacer(modifier = Modifier.height(12.dp))

          AssistChip(
            onClick = {},
            label = { Text("${report.speciesEnum().label} · Adopción responsable") },
            leadingIcon = {
              Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
            },
          )

          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Zona",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${report.locality}, ${report.department}, ${report.province}",
            style = MaterialTheme.typography.bodyMedium,
          )

          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Situación y condiciones",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = report.situationDetails,
            style = MaterialTheme.typography.bodyMedium,
          )

          Spacer(modifier = Modifier.height(12.dp))
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Privacidad activa: ni teléfonos ni correos se exponen públicamente. Toda charla ocurre en el chat privado.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          if (isOwnPost) {
            OutlinedButton(
              onClick = {
                onDismiss()
                onOpenMyChats()
              },
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
              Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Ver mensajes de interesados")
            }
          } else {
            Button(
              onClick = {
                onDismiss()
                onStartPrivateChat()
              },
              modifier =
                Modifier
                  .fillMaxWidth()
                  .heightIn(min = 50.dp)
                  .testTag("start_chat_adoption_button"),
            ) {
              Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Postularme por chat privado")
            }
          }
        }
      }
    }
  }

  if (showSafetyDialog) {
    ReportSafetyDialog(
      authorAlias = report.authorName,
      onReport = { reason ->
        showSafetyDialog = false
        onReportPost(reason)
        onDismiss()
      },
      onBlock = {
        showSafetyDialog = false
        onBlockUser()
        onDismiss()
      },
      onDismiss = { showSafetyDialog = false },
    )
  }
}

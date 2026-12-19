package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GeoPointData
import com.example.data.model.LostPetFilters
import com.example.data.model.LostPetReport
import com.example.data.model.PetSize
import com.example.data.model.PetSpecies
import com.example.data.model.ReportedSighting
import com.example.ui.components.CommunityPetsMap
import com.example.ui.components.LostPetCard
import com.example.ui.components.LostPetDetailDialog
import com.example.ui.components.ZoneSelectorFields
import com.example.ui.viewmodel.LostPetWithDistance
import com.example.ui.viewmodel.UiState
import com.example.util.LocationHelper
import kotlin.math.roundToInt

@Composable
fun LostPetsBrowseScreen(
  state: UiState<List<LostPetWithDistance>>,
  sightingsForMap: List<ReportedSighting>,
  filters: LostPetFilters,
  userLocation: GeoPointData?,
  currentUserId: String,
  onFiltersChange: ((LostPetFilters) -> LostPetFilters) -> Unit,
  onResetFilters: () -> Unit,
  onRequestLocation: (activateNearMe: Boolean) -> Unit,
  onOpenPublishLostPet: () -> Unit,
  onStartPrivateChatForPet: (LostPetReport) -> Unit,
  onOpenMyChats: () -> Unit,
  onReportPost: (petId: String, reason: String) -> Unit,
  onBlockUser: (userId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var showFilters by remember { mutableStateOf(false) }
  var showMap by remember { mutableStateOf(false) }
  var selectedPet by remember { mutableStateOf<LostPetWithDistance?>(null) }

  val locationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
      if (res.values.any { it }) {
        onRequestLocation(true)
      }
    }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Mascotas Perdidas",
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
          )
          SingleChoiceSegmentedButtonRow {
            SegmentedButton(
              selected = !showMap,
              onClick = { showMap = false },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              icon = { Icon(Icons.Rounded.List, contentDescription = null, modifier = Modifier.size(16.dp)) },
            ) {
              Text("Lista", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
              selected = showMap,
              onClick = { showMap = true },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              icon = { Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp)) },
            ) {
              Text("Mapa", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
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
            placeholder = { Text("Nombre, color, raza, barrio...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("lost_pets_search_input"),
          )
          Surface(
            color =
              if (showFilters) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.small,
          ) {
            IconButton(
              onClick = { showFilters = !showFilters },
              modifier = Modifier.testTag("toggle_filters_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.FilterList,
                contentDescription = "Filtros avanzados",
                tint =
                  if (showFilters) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = filters.nearMeOnly,
              onClick = {
                if (!filters.nearMeOnly) {
                  if (userLocation != null) {
                    onFiltersChange { it.copy(nearMeOnly = true) }
                  } else if (LocationHelper.hasLocationPermission(context)) {
                    onRequestLocation(true)
                  } else {
                    locationLauncher.launch(
                      arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                      )
                    )
                  }
                } else {
                  onFiltersChange { it.copy(nearMeOnly = false) }
                }
              },
              label = { Text("Cerca de mí (${filters.maxRadiusKm} km)") },
              leadingIcon = { Icon(Icons.Rounded.NearMe, contentDescription = null, modifier = Modifier.size(16.dp)) },
              modifier = Modifier.testTag("near_me_chip"),
            )
          }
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
              )
            }
          }
          PetSize.entries.forEach { sz ->
            item {
              FilterChip(
                selected = filters.size == sz,
                onClick = {
                  onFiltersChange {
                    it.copy(size = if (it.size == sz) null else sz)
                  }
                },
                label = { Text(sz.label) },
              )
            }
          }
        }

        AnimatedVisibility(visible = filters.nearMeOnly || showFilters) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              if (filters.nearMeOnly) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("Radio de búsqueda cercano", style = MaterialTheme.typography.labelLarge)
                  Text(
                    "${filters.maxRadiusKm} km",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Slider(
                  value = filters.maxRadiusKm.toFloat(),
                  onValueChange = { valKm ->
                    onFiltersChange { it.copy(maxRadiusKm = valKm.roundToInt().coerceIn(1, 50)) }
                  },
                  valueRange = 1f..50f,
                  modifier = Modifier.testTag("search_radius_slider"),
                )
              }

              if (showFilters) {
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
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                  TextButton(onClick = onResetFilters) {
                    Text("Limpiar filtros")
                  }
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
          if (showMap) {
            CommunityPetsMap(
              lostPets = state.data.map { it.report },
              sightings = sightingsForMap,
              userLocation = userLocation,
              onLostPetClick = { pet ->
                selectedPet = state.data.firstOrNull { it.report.id == pet.id }
              },
              onSightingClick = {},
              modifier = Modifier.fillMaxSize(),
            )
          } else if (state.data.isEmpty()) {
            Column(
              modifier =
                Modifier
                  .fillMaxSize()
                  .verticalScroll(rememberScrollState())
                  .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 96.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_empty_pet_search),
                contentDescription = "Sin resultados",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(160.dp).clip(MaterialTheme.shapes.large),
              )
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = "No encontramos avisos con esos filtros",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Prueba ampliando el radio de búsqueda o limpiando los filtros de zona.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(14.dp))
              OutlinedButton(
                onClick = onResetFilters,
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Text("Ver todos los avisos")
              }
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(state.data, key = { it.report.id }) { item ->
                LostPetCard(
                  report = item.report,
                  distanceMeters = item.distanceMeters,
                  onClick = { selectedPet = item },
                )
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = onOpenPublishLostPet,
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("fab_publish_lost_pet"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Publicar mascota perdida")
    }
  }

  selectedPet?.let { item ->
    LostPetDetailDialog(
      report = item.report,
      distanceMeters = item.distanceMeters,
      currentUserId = currentUserId,
      onStartPrivateChat = { onStartPrivateChatForPet(item.report) },
      onOpenMyChats = onOpenMyChats,
      onReportPost = { reason -> onReportPost(item.report.id, reason) },
      onBlockUser = { onBlockUser(item.report.userId) },
      onDismiss = { selectedPet = null },
    )
  }
}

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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.PetSpecies
import com.example.data.model.ReportedSighting
import com.example.ui.components.CommunityPetsMap
import com.example.ui.components.SightingCard
import com.example.ui.components.SightingDetailDialog
import com.example.ui.components.ZoneSelectorFields
import com.example.ui.viewmodel.SightingWithDistance
import com.example.ui.viewmodel.UiState
import com.example.util.LocationHelper
import kotlin.math.roundToInt

@Composable
fun SightingsScreen(
  state: UiState<List<SightingWithDistance>>,
  filters: LostPetFilters,
  userLocation: GeoPointData?,
  currentUserId: String,
  onFiltersChange: ((LostPetFilters) -> LostPetFilters) -> Unit,
  onResetFilters: () -> Unit,
  onRequestLocation: () -> Unit,
  onOpenCreateSighting: () -> Unit,
  onStartPrivateChatForSighting: (ReportedSighting) -> Unit,
  onOpenMyChats: () -> Unit,
  onReportPost: (sightingId: String, reason: String) -> Unit,
  onBlockUser: (userId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var showFilters by remember { mutableStateOf(false) }
  var showMap by remember { mutableStateOf(false) }
  var selectedSighting by remember { mutableStateOf<SightingWithDistance?>(null) }

  val locationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
      if (res.values.any { it }) {
        onRequestLocation()
        onFiltersChange { it.copy(nearMeOnly = true) }
      }
    }

  val isEmptyListState = !showMap && state is UiState.Success && state.data.isEmpty()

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
            text = "Mascotas Reportadas",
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

        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Fotos en vivo desde MascotApp y contacto por chat privado sin publicar teléfonos ni domicilios.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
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
            placeholder = { Text("Color, collar, zona...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          Surface(
            color =
              if (showFilters) MaterialTheme.colorScheme.secondaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.small,
          ) {
            IconButton(onClick = { showFilters = !showFilters }) {
              Icon(
                imageVector = Icons.Rounded.FilterList,
                contentDescription = "Filtros de avistamientos",
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = filters.shelteredOnly,
              onClick = {
                onFiltersChange { it.copy(shelteredOnly = !it.shelteredOnly) }
              },
              label = { Text("En hogar temporal") },
              leadingIcon = {
                Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              modifier = Modifier.testTag("sheltered_filter_chip"),
            )
          }
          item {
            FilterChip(
              selected = filters.nearMeOnly,
              onClick = {
                if (!filters.nearMeOnly) {
                  if (userLocation != null) {
                    onFiltersChange { it.copy(nearMeOnly = true) }
                  } else if (LocationHelper.hasLocationPermission(context)) {
                    onRequestLocation()
                    onFiltersChange { it.copy(nearMeOnly = true) }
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
              label = { Text("Cerca (${filters.maxRadiusKm} km)") },
              leadingIcon = { Icon(Icons.Rounded.NearMe, contentDescription = null, modifier = Modifier.size(16.dp)) },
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
                  Text("Radio de búsqueda", style = MaterialTheme.typography.labelLarge)
                  Text("${filters.maxRadiusKm} km", style = MaterialTheme.typography.titleSmall)
                }
                Slider(
                  value = filters.maxRadiusKm.toFloat(),
                  onValueChange = { valKm ->
                    onFiltersChange { it.copy(maxRadiusKm = valKm.roundToInt().coerceIn(1, 50)) }
                  },
                  valueRange = 1f..50f,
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
              lostPets = emptyList(),
              sightings = state.data.map { it.sighting },
              userLocation = userLocation,
              onLostPetClick = {},
              onSightingClick = { sighting ->
                selectedSighting = state.data.firstOrNull { it.sighting.id == sighting.id }
              },
              modifier = Modifier.fillMaxSize(),
            )
          } else if (state.data.isEmpty()) {
            Column(
              modifier =
                Modifier
                  .fillMaxSize()
                  .verticalScroll(rememberScrollState())
                  .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_empty_pet_search),
                contentDescription = "Sin avistamientos",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(160.dp).clip(MaterialTheme.shapes.large),
              )
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = "Aún no hay mascotas reportadas aquí",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Si viste o resguardaste una mascota en tu casa, tómale una foto en vivo para ayudar a su familia.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(16.dp))
              Button(
                onClick = onOpenCreateSighting,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                modifier = Modifier.heightIn(min = 48.dp).testTag("empty_create_sighting_button"),
              ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reportar / Resguardar")
              }
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(state.data, key = { it.sighting.id }) { item ->
                SightingCard(
                  sighting = item.sighting,
                  distanceMeters = item.distanceMeters,
                  onClick = { selectedSighting = item },
                )
              }
            }
          }
        }
      }
    }

    if (!isEmptyListState) {
      ExtendedFloatingActionButton(
        onClick = onOpenCreateSighting,
        icon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
        text = { Text("Reportar / Resguardar") },
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("fab_create_sighting"),
      )
    }
  }

  selectedSighting?.let { item ->
    SightingDetailDialog(
      sighting = item.sighting,
      distanceMeters = item.distanceMeters,
      currentUserId = currentUserId,
      onStartPrivateChat = { onStartPrivateChatForSighting(item.sighting) },
      onOpenMyChats = onOpenMyChats,
      onReportPost = { reason -> onReportPost(item.sighting.id, reason) },
      onBlockUser = { onBlockUser(item.sighting.userId) },
      onDismiss = { selectedSighting = null },
    )
  }
}

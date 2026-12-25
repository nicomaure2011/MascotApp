package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ArgentinaLocations
import com.example.data.model.GeoPointData
import com.example.data.model.LocationMode
import com.example.data.model.PetSize
import com.example.data.model.PetSpecies
import com.example.ui.components.LostPetRadiusMapPicker
import com.example.ui.components.PetBase64Photo
import com.example.ui.components.ZoneSelectorFields
import com.example.util.ImageCodec
import com.example.util.LocationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublishLostPetScreen(
  userLocation: GeoPointData?,
  fuzzyLocationDefault: Boolean,
  isSubmitting: Boolean,
  onSubmit: suspend (
    petName: String,
    species: PetSpecies,
    breedOrType: String,
    color: String,
    size: PetSize,
    characteristics: String,
    observations: String,
    photoBase64: String?,
    province: String,
    department: String,
    locality: String,
    locationMode: LocationMode,
    latitude: Double?,
    longitude: Double?,
    radiusMeters: Int,
    protectExactAddress: Boolean,
  ) -> Result<String>,
  onSuccessNavigateBack: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var petName by remember { mutableStateOf("") }
  var species by remember { mutableStateOf(PetSpecies.PERRO) }
  var breedOrType by remember { mutableStateOf("") }
  var color by remember { mutableStateOf("") }
  var size by remember { mutableStateOf(PetSize.MEDIANO) }
  var characteristics by remember { mutableStateOf("") }
  var observations by remember { mutableStateOf("") }
  var photoBase64 by remember { mutableStateOf<String?>(null) }
  var isLoadingPhoto by remember { mutableStateOf(false) }

  var province by remember { mutableStateOf("Ciudad Autónoma de Buenos Aires") }
  var department by remember { mutableStateOf("Comuna 14") }
  var locality by remember { mutableStateOf("Palermo") }

  var locationMode by remember { mutableStateOf(LocationMode.BOTH) }
  var mapPoint by remember {
    mutableStateOf(userLocation ?: ArgentinaLocations.defaultCenter)
  }
  var radiusMeters by remember { mutableIntStateOf(1500) }
  var protectExactAddress by remember(fuzzyLocationDefault) { mutableStateOf(fuzzyLocationDefault) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        isLoadingPhoto = true
        scope.launch {
          photoBase64 = ImageCodec.compressUriToBase64(context, uri)
          isLoadingPhoto = false
          if (photoBase64 == null) {
            errorText = "No se pudo leer la imagen seleccionada."
          }
        }
      }
    }

  val gpsPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
      if (res.values.any { it }) {
        scope.launch {
          LocationHelper.fetchCurrentLocation(context)?.let { mapPoint = it }
        }
      }
    }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = { Text("Perdí mi mascota") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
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
        modifier =
          Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          if (photoBase64 != null) {
            PetBase64Photo(
              base64 = photoBase64.orEmpty(),
              contentDescription = "Foto de la mascota",
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(190.dp)
                  .clip(MaterialTheme.shapes.medium),
            )
            Spacer(modifier = Modifier.height(10.dp))
          }
          OutlinedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            enabled = !isLoadingPhoto,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pick_lost_pet_photo_button"),
          ) {
            if (isLoadingPhoto) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Procesando imagen...")
            } else {
              Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(if (photoBase64 == null) "Subir foto de tu mascota" else "Cambiar foto")
            }
          }
        }
      }

      OutlinedTextField(
        value = petName,
        onValueChange = { petName = it.take(40) },
        label = { Text("Nombre al que responde *") },
        placeholder = { Text("Ej. Toby, Luna, Michi") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("pet_name_input"),
      )

      Text("Especie", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PetSpecies.entries.forEach { sp ->
          FilterChip(
            selected = species == sp,
            onClick = { species = sp },
            label = { Text(sp.label) },
          )
        }
      }

      Text("Tamaño", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PetSize.entries.forEach { sz ->
          FilterChip(
            selected = size == sz,
            onClick = { size = sz },
            label = { Text(sz.label) },
          )
        }
      }

      OutlinedTextField(
        value = breedOrType,
        onValueChange = { breedOrType = it.take(60) },
        label = { Text("Raza o tipo (opcional)") },
        placeholder = { Text("Ej. Mestizo, Caniche, Siamés") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = color,
        onValueChange = { color = it.take(60) },
        label = { Text("Color principal *") },
        placeholder = { Text("Ej. Negro con pecho blanco") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("pet_color_input"),
      )

      OutlinedTextField(
        value = characteristics,
        onValueChange = { characteristics = it.take(300) },
        label = { Text("Características identificatorias *") },
        placeholder = { Text("Collar, chapita, mancha en una pata, tamaño de orejas...") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("pet_characteristics_input"),
      )

      OutlinedTextField(
        value = observations,
        onValueChange = { observations = it.take(500) },
        label = { Text("Detalles y observaciones") },
        placeholder = { Text("Cómo se perdió, si es asustadiza, esquina aproximada (sin tu domicilio exacto)...") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
      )

      // Privacy assurance instead of public phone/address
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Contacto y dirección protegidos",
              style = MaterialTheme.typography.titleSmall,
            )
          }
          Text(
            text = "Tu teléfono, correo y domicilio nunca se publican. Quienes vean a tu mascota te escribirán por el chat privado de MascotApp.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Desenfocar punto exacto (~400 m)",
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.weight(1f),
            )
            Switch(
              checked = protectExactAddress,
              onCheckedChange = { protectExactAddress = it },
            )
          }
        }
      }

      Text("Ubicación y rango de posible extravío", style = MaterialTheme.typography.titleMedium)

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        LocationMode.entries.forEachIndexed { idx, mode ->
          SegmentedButton(
            selected = locationMode == mode,
            onClick = { locationMode = mode },
            shape = SegmentedButtonDefaults.itemShape(idx, LocationMode.entries.size),
          ) {
            Text(
              text =
                when (mode) {
                  LocationMode.ZONE -> "Zona"
                  LocationMode.MAP -> "Mapa"
                  LocationMode.BOTH -> "Ambos"
                },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      if (locationMode == LocationMode.ZONE || locationMode == LocationMode.BOTH) {
        ZoneSelectorFields(
          province = province,
          department = department,
          locality = locality,
          onProvinceChange = { prov, center ->
            province = prov
            department = ArgentinaLocations.departmentsFor(prov).firstOrNull()?.name ?: ""
            locality =
              ArgentinaLocations.localitiesFor(prov, department).firstOrNull() ?: ""
            if (center != null) mapPoint = center
          },
          onDepartmentChange = { dept ->
            department = dept
            locality = ArgentinaLocations.localitiesFor(province, dept).firstOrNull() ?: ""
          },
          onLocalityChange = { loc -> locality = loc },
        )
      }

      if (locationMode == LocationMode.MAP || locationMode == LocationMode.BOTH) {
        LostPetRadiusMapPicker(
          selectedPoint = mapPoint,
          radiusMeters = radiusMeters,
          onPointSelected = { mapPoint = it },
          onRadiusChanged = { radiusMeters = it },
          onUseCurrentLocation = {
            if (LocationHelper.hasLocationPermission(context)) {
              scope.launch {
                LocationHelper.fetchCurrentLocation(context)?.let { mapPoint = it }
              }
            } else {
              gpsPermissionLauncher.launch(
                arrayOf(
                  Manifest.permission.ACCESS_COARSE_LOCATION,
                  Manifest.permission.ACCESS_FINE_LOCATION,
                )
              )
            }
          },
        )
      }

      if (errorText != null) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = errorText.orEmpty(),
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Button(
        onClick = {
          errorText = null
          if (petName.isBlank()) {
            errorText = "Por favor ingresa el nombre al que responde la mascota."
            return@Button
          }
          if (color.isBlank()) {
            errorText = "Por favor indica el color de la mascota."
            return@Button
          }
          if (characteristics.isBlank()) {
            errorText = "Agrega al menos una característica física o collar."
            return@Button
          }
          val includeMap = locationMode == LocationMode.MAP || locationMode == LocationMode.BOTH
          scope.launch {
            val result =
              onSubmit(
                petName,
                species,
                breedOrType,
                color,
                size,
                characteristics,
                observations,
                photoBase64,
                province.ifBlank { "Sin especificar" },
                department.ifBlank { "Sin especificar" },
                locality.ifBlank { "Sin especificar" },
                locationMode,
                if (includeMap) mapPoint.latitude else null,
                if (includeMap) mapPoint.longitude else null,
                radiusMeters,
                protectExactAddress,
              )
            if (result.isSuccess) {
              onSuccessNavigateBack()
            } else {
              errorText =
                result.exceptionOrNull()?.localizedMessage ?: "No se pudo publicar el aviso."
            }
          }
        },
        enabled = !isSubmitting,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("submit_lost_pet_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Publicando aviso...")
        } else {
          Icon(Icons.Rounded.Check, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Publicar mascota perdida")
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}

package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Streetview
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.model.PetSize
import com.example.data.model.PetSpecies
import com.example.data.model.SightingCareStatus
import com.example.ui.components.InAppCameraScreen
import com.example.ui.components.PetBase64Photo
import com.example.ui.components.SightingPointMapPicker
import com.example.ui.components.ZoneSelectorFields
import com.example.util.LocationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateSightingScreen(
  userLocation: GeoPointData?,
  fuzzyLocationDefault: Boolean,
  isSubmitting: Boolean,
  onSubmit: suspend (
    species: PetSpecies,
    color: String,
    size: PetSize,
    careStatus: SightingCareStatus,
    details: String,
    observations: String,
    photoBase64: String,
    capturedAtMillis: Long,
    province: String,
    department: String,
    locality: String,
    latitude: Double,
    longitude: Double,
    protectExactAddress: Boolean,
  ) -> Result<String>,
  onSuccessNavigateBack: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var showCamera by remember { mutableStateOf(false) }
  var photoBase64 by remember { mutableStateOf<String?>(null) }
  var capturedAtMillis by remember { mutableLongStateOf(0L) }

  var species by remember { mutableStateOf(PetSpecies.PERRO) }
  var color by remember { mutableStateOf("") }
  var size by remember { mutableStateOf(PetSize.MEDIANO) }
  var careStatus by remember { mutableStateOf(SightingCareStatus.IN_STREET) }
  var details by remember { mutableStateOf("") }
  var observations by remember { mutableStateOf("") }

  var province by remember { mutableStateOf("Ciudad Autónoma de Buenos Aires") }
  var department by remember { mutableStateOf("Comuna 14") }
  var locality by remember { mutableStateOf("Palermo") }
  var mapPoint by remember {
    mutableStateOf(userLocation ?: ArgentinaLocations.defaultCenter)
  }
  var protectExactAddress by remember(fuzzyLocationDefault) { mutableStateOf(fuzzyLocationDefault) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val gpsPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
      if (res.values.any { it }) {
        scope.launch {
          LocationHelper.fetchCurrentLocation(context)?.let { mapPoint = it }
        }
      }
    }

  if (showCamera) {
    InAppCameraScreen(
      onPhotoCaptured = { base64, millis ->
        photoBase64 = base64
        capturedAtMillis = millis
        showCamera = false
      },
      onClose = { showCamera = false },
    )
    return
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = { Text("Mascota posiblemente perdida") },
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
      // Mandatory in-app camera capture card (no gallery allowed)
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Foto en vivo obligatoria (sin galería)",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Para evitar fotos falsas o creadas con IA, solo puedes tomar la imagen en el momento desde la cámara de MascotApp.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
          )
          Spacer(modifier = Modifier.height(10.dp))

          if (photoBase64 != null) {
            PetBase64Photo(
              base64 = photoBase64.orEmpty(),
              contentDescription = "Foto tomada en vivo",
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(200.dp)
                  .clip(MaterialTheme.shapes.medium),
            )
            Spacer(modifier = Modifier.height(10.dp))
          }

          if (photoBase64 == null) {
            Button(
              onClick = { showCamera = true },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.secondary,
                  contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_in_app_camera_button"),
            ) {
              Icon(Icons.Rounded.CameraAlt, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Abrir cámara y tomar foto *")
            }
          } else {
            OutlinedButton(
              onClick = { showCamera = true },
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("retake_sighting_camera_button"),
            ) {
              Icon(Icons.Rounded.CameraAlt, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Tomar otra foto desde la app")
            }
          }
        }
      }

      Text("¿En qué situación está la mascota? *", style = MaterialTheme.typography.titleSmall)
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = careStatus == SightingCareStatus.IN_STREET,
          onClick = { careStatus = SightingCareStatus.IN_STREET },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
          icon = {
            Icon(Icons.Rounded.Streetview, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier.testTag("care_in_street_option"),
        ) {
          Text("En la calle", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SegmentedButton(
          selected = careStatus == SightingCareStatus.SHELTERED_AT_HOME,
          onClick = {
            careStatus = SightingCareStatus.SHELTERED_AT_HOME
            protectExactAddress = true
          },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
          icon = {
            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          modifier = Modifier.testTag("care_sheltered_option"),
        ) {
          Text("En mi casa", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      if (careStatus == SightingCareStatus.SHELTERED_AT_HOME) {
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Protección de hogar activa: marca en el mapa dónde la encontraste en la calle, nunca la puerta de tu casa. El dueño se comunicará contigo por chat privado sin ver tu teléfono ni dirección.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
      }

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

      Text("Tamaño estimado", style = MaterialTheme.typography.labelLarge)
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
        value = color,
        onValueChange = { color = it.take(60) },
        label = { Text("Color *") },
        placeholder = { Text("Ej. Blanco con manchas marrones") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("sighting_color_input"),
      )

      OutlinedTextField(
        value = details,
        onValueChange = { details = it.take(300) },
        label = { Text("Detalles visibles *") },
        placeholder = { Text("¿Tenía collar? ¿Estaba herida o asustada? ¿Cómo es?") },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("sighting_details_input"),
      )

      OutlinedTextField(
        value = observations,
        onValueChange = { observations = it.take(500) },
        label = {
          Text(
            if (careStatus == SightingCareStatus.SHELTERED_AT_HOME) {
              "Estado de la mascota y señas particulares"
            } else {
              "Observaciones (dirección o movimiento)"
            }
          )
        },
        placeholder = {
          Text(
            if (careStatus == SightingCareStatus.SHELTERED_AT_HOME) {
              "Cómo se comporta, si tomó agua, si responde a algún silbido..."
            } else {
              "Hacia qué esquina caminaba..."
            }
          )
        },
        minLines = 2,
        maxLines = 4,
        modifier = Modifier.fillMaxWidth(),
      )

      // Privacy toggle (mandatory/locked on if sheltered at home, optional on street sighting)
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Proteger ubicación exacta (~400 m)",
                style = MaterialTheme.typography.labelLarge,
              )
              Text(
                text =
                  if (careStatus == SightingCareStatus.SHELTERED_AT_HOME) {
                    "Activo por seguridad para no revelar tu domicilio."
                  } else {
                    "Evita exponer puntos privados; el dueño te escribe por chat privado."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = protectExactAddress || careStatus == SightingCareStatus.SHELTERED_AT_HOME,
              onCheckedChange = { checked ->
                if (careStatus != SightingCareStatus.SHELTERED_AT_HOME) {
                  protectExactAddress = checked
                }
              },
              enabled = careStatus != SightingCareStatus.SHELTERED_AT_HOME,
            )
          }
        }
      }

      Text(
        text =
          if (careStatus == SightingCareStatus.SHELTERED_AT_HOME) {
            "Zona aproximada donde la encontraste en el mapa"
          } else {
            "Punto donde la viste en el mapa"
          },
        style = MaterialTheme.typography.titleMedium,
      )

      SightingPointMapPicker(
        selectedPoint = mapPoint,
        onPointSelected = { mapPoint = it },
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

      Text("Referencia de zona (opcional)", style = MaterialTheme.typography.labelLarge)
      ZoneSelectorFields(
        province = province,
        department = department,
        locality = locality,
        onProvinceChange = { prov, center ->
          province = prov
          department = ArgentinaLocations.departmentsFor(prov).firstOrNull()?.name ?: ""
          locality = ArgentinaLocations.localitiesFor(prov, department).firstOrNull() ?: ""
          if (center != null) mapPoint = center
        },
        onDepartmentChange = { dept ->
          department = dept
          locality = ArgentinaLocations.localitiesFor(province, dept).firstOrNull() ?: ""
        },
        onLocalityChange = { loc -> locality = loc },
      )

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
          val photo = photoBase64
          if (photo.isNullOrBlank() || capturedAtMillis <= 0L) {
            errorText = "Debes tomar una foto real desde la cámara de la app antes de publicar."
            return@Button
          }
          if (color.isBlank()) {
            errorText = "Indica el color de la mascota."
            return@Button
          }
          if (details.isBlank()) {
            errorText = "Agrega detalles para que su familia pueda reconocerla."
            return@Button
          }
          scope.launch {
            val result =
              onSubmit(
                species,
                color,
                size,
                careStatus,
                details,
                observations,
                photo,
                capturedAtMillis,
                province,
                department,
                locality,
                mapPoint.latitude,
                mapPoint.longitude,
                protectExactAddress,
              )
            if (result.isSuccess) {
              onSuccessNavigateBack()
            } else {
              errorText =
                result.exceptionOrNull()?.localizedMessage ?: "No se pudo publicar el reporte."
            }
          }
        },
        enabled = !isSubmitting,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
          ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("submit_sighting_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = MaterialTheme.colorScheme.onSecondary,
            strokeWidth = 2.dp,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Publicando reporte...")
        } else {
          Icon(Icons.Rounded.Check, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            if (careStatus == SightingCareStatus.SHELTERED_AT_HOME) {
              "Publicar mascota resguardada"
            } else {
              "Publicar avistamiento"
            }
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}

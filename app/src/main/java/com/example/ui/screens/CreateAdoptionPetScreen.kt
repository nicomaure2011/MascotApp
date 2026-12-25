package com.example.ui.screens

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ArgentinaLocations
import com.example.data.model.PetSpecies
import com.example.ui.components.PetBase64Photo
import com.example.ui.components.ZoneSelectorFields
import com.example.util.ImageCodec
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateAdoptionPetScreen(
  isSubmitting: Boolean,
  onSubmit: suspend (
    petName: String,
    species: PetSpecies,
    situationDetails: String,
    photoBase64: String?,
    province: String,
    department: String,
    locality: String,
  ) -> Result<String>,
  onSuccessNavigateBack: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var petName by remember { mutableStateOf("") }
  var species by remember { mutableStateOf(PetSpecies.PERRO) }
  var situationDetails by remember { mutableStateOf("") }
  var photoBase64 by remember { mutableStateOf<String?>(null) }
  var isLoadingPhoto by remember { mutableStateOf(false) }

  var province by remember { mutableStateOf("Ciudad Autónoma de Buenos Aires") }
  var department by remember { mutableStateOf("Comuna 14") }
  var locality by remember { mutableStateOf("Palermo") }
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

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = { Text("Dar en adopción responsable") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding),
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
                contentDescription = "Foto de mascota en adopción",
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(200.dp)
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
              modifier =
                Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("pick_adoption_photo_button"),
            ) {
              if (isLoadingPhoto) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Procesando imagen...")
              } else {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (photoBase64 == null) "Agregar imagen de la mascota" else "Cambiar imagen")
              }
            }
          }
        }

        Text("Tipo de mascota *", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PetSpecies.entries.forEach { sp ->
            FilterChip(
              selected = species == sp,
              onClick = { species = sp },
              label = { Text(sp.label) },
              modifier = Modifier.testTag("adoption_form_species_${sp.wire}"),
            )
          }
        }

        OutlinedTextField(
          value = petName,
          onValueChange = { petName = it.take(40) },
          label = { Text("Nombre o apodo (opcional)") },
          placeholder = { Text("Ej. Rocco, Michi, Cachorrito rescatado") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("adoption_pet_name_input"),
        )

        Text("Ubicación aproximada (Zona)", style = MaterialTheme.typography.titleMedium)
        ZoneSelectorFields(
          province = province,
          department = department,
          locality = locality,
          onProvinceChange = { prov, _ ->
            province = prov
            department = ArgentinaLocations.departmentsFor(prov).firstOrNull()?.name ?: ""
            locality =
              ArgentinaLocations.localitiesFor(prov, department).firstOrNull() ?: ""
          },
          onDepartmentChange = { dept ->
            department = dept
            locality = ArgentinaLocations.localitiesFor(province, dept).firstOrNull() ?: ""
          },
          onLocalityChange = { loc -> locality = loc },
        )

        OutlinedTextField(
          value = situationDetails,
          onValueChange = { situationDetails = it.take(800) },
          label = { Text("Detalla la situación *") },
          placeholder = {
            Text("Edad aproximada, carácter, vacunas/castración, requisitos de adopción responsable. No escribas tu teléfono ni dirección.")
          },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth().testTag("adoption_situation_input"),
        )

        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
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
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Privacidad protegida: nunca se publican teléfonos, correos ni tu dirección. Quien quiera adoptar te escribirá por chat privado.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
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
            if (situationDetails.isBlank()) {
              errorText = "Por favor detalla la situación y cuidados de la mascota."
              return@Button
            }
            scope.launch {
              val result =
                onSubmit(
                  petName,
                  species,
                  situationDetails,
                  photoBase64,
                  province.ifBlank { "Sin especificar" },
                  department.ifBlank { "Sin especificar" },
                  locality.ifBlank { "Sin especificar" },
                )
              if (result.isSuccess) {
                onSuccessNavigateBack()
              } else {
                errorText =
                  result.exceptionOrNull()?.localizedMessage ?: "No se pudo publicar en adopción."
              }
            }
          },
          enabled = !isSubmitting,
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .testTag("submit_adoption_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Publicando...")
          } else {
            Icon(Icons.Rounded.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Publicar en adopción")
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}

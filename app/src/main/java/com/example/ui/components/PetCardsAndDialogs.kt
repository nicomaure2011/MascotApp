package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ArgentinaLocations
import com.example.data.model.GeoPointData
import com.example.data.model.LostPetReport
import com.example.data.model.ReportedSighting
import com.example.data.model.SightingCareStatus
import com.example.data.model.formatDistanceLabel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZoneSelectorFields(
  province: String,
  department: String,
  locality: String,
  onProvinceChange: (String, GeoPointData?) -> Unit,
  onDepartmentChange: (String) -> Unit,
  onLocalityChange: (String) -> Unit,
  allowAllOption: Boolean = false,
  modifier: Modifier = Modifier,
) {
  var provExpanded by remember { mutableStateOf(false) }
  var deptExpanded by remember { mutableStateOf(false) }
  var locExpanded by remember { mutableStateOf(false) }

  val provinceList = remember { ArgentinaLocations.provinces.map { it.name } }
  val departmentList =
    remember(province) { ArgentinaLocations.departmentsFor(province).map { it.name } }
  val localityList =
    remember(province, department) { ArgentinaLocations.localitiesFor(province, department) }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    ExposedDropdownMenuBox(
      expanded = provExpanded,
      onExpandedChange = { provExpanded = !provExpanded },
    ) {
      OutlinedTextField(
        value = province.ifEmpty { if (allowAllOption) "Todas las provincias" else "" },
        onValueChange = { if (!allowAllOption) onProvinceChange(it, null) },
        readOnly = allowAllOption || provinceList.isNotEmpty(),
        label = { Text("Provincia") },
        placeholder = { Text("Selecciona una provincia") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provExpanded) },
        modifier =
          Modifier
            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
            .fillMaxWidth()
            .testTag("province_dropdown"),
      )
      ExposedDropdownMenu(
        expanded = provExpanded,
        onDismissRequest = { provExpanded = false },
      ) {
        if (allowAllOption) {
          DropdownMenuItem(
            text = { Text("Todas las provincias") },
            onClick = {
              onProvinceChange("", null)
              provExpanded = false
            },
          )
        }
        provinceList.forEach { name ->
          DropdownMenuItem(
            text = { Text(name) },
            onClick = {
              onProvinceChange(name, ArgentinaLocations.findProvinceCenter(name))
              provExpanded = false
            },
          )
        }
      }
    }

    ExposedDropdownMenuBox(
      expanded = deptExpanded,
      onExpandedChange = { deptExpanded = !deptExpanded },
    ) {
      OutlinedTextField(
        value = department.ifEmpty { if (allowAllOption) "Todos los departamentos" else "" },
        onValueChange = { onDepartmentChange(it) },
        readOnly = allowAllOption && departmentList.isNotEmpty(),
        label = { Text("Departamento / Partido") },
        placeholder = { Text("Selecciona o escribe") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
        modifier =
          Modifier
            .menuAnchor(
              if (allowAllOption && departmentList.isNotEmpty()) MenuAnchorType.PrimaryNotEditable
              else MenuAnchorType.PrimaryEditable
            )
            .fillMaxWidth()
            .testTag("department_dropdown"),
      )
      if (departmentList.isNotEmpty() || allowAllOption) {
        ExposedDropdownMenu(
          expanded = deptExpanded,
          onDismissRequest = { deptExpanded = false },
        ) {
          if (allowAllOption) {
            DropdownMenuItem(
              text = { Text("Todos los departamentos") },
              onClick = {
                onDepartmentChange("")
                deptExpanded = false
              },
            )
          }
          departmentList.forEach { dept ->
            DropdownMenuItem(
              text = { Text(dept) },
              onClick = {
                onDepartmentChange(dept)
                deptExpanded = false
              },
            )
          }
        }
      }
    }

    ExposedDropdownMenuBox(
      expanded = locExpanded,
      onExpandedChange = { locExpanded = !locExpanded },
    ) {
      OutlinedTextField(
        value = locality.ifEmpty { if (allowAllOption) "Todas las localidades" else "" },
        onValueChange = { onLocalityChange(it) },
        readOnly = allowAllOption && localityList.isNotEmpty(),
        label = { Text("Localidad / Barrio") },
        placeholder = { Text("Selecciona o escribe") },
        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locExpanded) },
        modifier =
          Modifier
            .menuAnchor(
              if (allowAllOption && localityList.isNotEmpty()) MenuAnchorType.PrimaryNotEditable
              else MenuAnchorType.PrimaryEditable
            )
            .fillMaxWidth()
            .testTag("locality_dropdown"),
      )
      if (localityList.isNotEmpty() || allowAllOption) {
        ExposedDropdownMenu(
          expanded = locExpanded,
          onDismissRequest = { locExpanded = false },
        ) {
          if (allowAllOption) {
            DropdownMenuItem(
              text = { Text("Todas las localidades") },
              onClick = {
                onLocalityChange("")
                locExpanded = false
              },
            )
          }
          localityList.forEach { loc ->
            DropdownMenuItem(
              text = { Text(loc) },
              onClick = {
                onLocalityChange(loc)
                locExpanded = false
              },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LostPetCard(
  report: LostPetReport,
  distanceMeters: Double?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier.fillMaxWidth().testTag("lost_pet_card_${report.id}"),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      PetBase64Photo(
        base64 = report.photoBase64,
        contentDescription = "Foto de ${report.petName}",
        emptyLabel = report.speciesEnum().label,
        modifier = Modifier.size(96.dp).clip(MaterialTheme.shapes.medium),
      )

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = report.petName,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (distanceMeters != null) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NearMe,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = formatDistanceLabel(distanceMeters),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          SmallBadge(text = report.speciesEnum().label, isPrimary = true)
          SmallBadge(text = report.sizeEnum().label, isPrimary = false)
          SmallBadge(text = report.color, isPrimary = false)
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = report.characteristics,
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
            text = "${report.locality}, ${report.province}",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SightingCard(
  sighting: ReportedSighting,
  distanceMeters: Double?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isSheltered = sighting.careStatusEnum() == SightingCareStatus.SHELTERED_AT_HOME

  Card(
    onClick = onClick,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier.fillMaxWidth().testTag("sighting_card_${sighting.id}"),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Box(modifier = Modifier.fillMaxWidth()) {
        PetBase64Photo(
          base64 = sighting.photoBase64,
          contentDescription = "Foto de mascota reportada",
          modifier =
            Modifier
              .fillMaxWidth()
              .height(170.dp)
              .clip(MaterialTheme.shapes.medium),
        )
        Surface(
          color = Color.Black.copy(alpha = 0.7f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.VerifiedUser,
              contentDescription = null,
              tint = Color(0xFF96D5BE),
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Foto desde MascotApp",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }
        }
        if (distanceMeters != null) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
          ) {
            Text(
              text = "A ${formatDistanceLabel(distanceMeters)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (isSheltered) {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Home,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(12.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "Resguardada en casa",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }
        SmallBadge(text = sighting.speciesEnum().label, isPrimary = false, isSecondary = true)
        SmallBadge(text = sighting.sizeEnum().label, isPrimary = false)
        SmallBadge(text = sighting.color, isPrimary = false)
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = sighting.details,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(6.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          val zoneLabel =
            listOf(sighting.locality, sighting.province)
              .filter { it.isNotBlank() }
              .joinToString(", ")
              .ifEmpty { "Zona aproximada en mapa" }
          Text(
            text = if (sighting.locationApproximate) "$zoneLabel (zona aprox.)" else zoneLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = formatTimeAgo(sighting.capturedAtMillis),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun SmallBadge(
  text: String,
  isPrimary: Boolean,
  isSecondary: Boolean = false,
) {
  val bg =
    when {
      isPrimary -> MaterialTheme.colorScheme.primaryContainer
      isSecondary -> MaterialTheme.colorScheme.secondaryContainer
      else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
  val fg =
    when {
      isPrimary -> MaterialTheme.colorScheme.onPrimaryContainer
      isSecondary -> MaterialTheme.colorScheme.onSecondaryContainer
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

fun formatTimeAgo(millis: Long): String {
  if (millis <= 0L) return "Reciente"
  val diff = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
  val mins = diff / 60_000L
  val hours = mins / 60L
  return when {
    mins < 1 -> "Hace instantes"
    mins < 60 -> "Hace $mins min"
    hours < 24 -> "Hace $hours h"
    else -> SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(millis))
  }
}

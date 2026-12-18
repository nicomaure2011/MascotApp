package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.GeoPointData
import com.example.data.model.LostPetReport
import com.example.data.model.ReportedSighting
import com.example.data.model.SightingCareStatus
import com.example.data.model.formatDistanceLabel
import com.example.data.model.formatRadiusLabel

@Composable
fun LostPetDetailDialog(
  report: LostPetReport,
  distanceMeters: Double?,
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
              text = report.petName,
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
          contentDescription = "Foto de ${report.petName}",
          modifier =
            Modifier
              .fillMaxWidth()
              .height(220.dp)
              .clip(MaterialTheme.shapes.large),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          AssistChip(
            onClick = {},
            label = { Text("${report.speciesEnum().label} · ${report.sizeEnum().label}") },
            leadingIcon = {
              Icon(Icons.Rounded.Pets, contentDescription = null, modifier = Modifier.size(16.dp))
            },
          )
          if (distanceMeters != null) {
            AssistChip(
              onClick = {},
              label = { Text("A ${formatDistanceLabel(distanceMeters)}") },
              colors =
                AssistChipDefaults.assistChipColors(
                  containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        DetailRow("Color", report.color)
        if (report.breedOrType.isNotBlank()) DetailRow("Raza / Tipo", report.breedOrType)
        DetailRow("Características", report.characteristics)
        if (report.observations.isNotBlank()) DetailRow("Observaciones", report.observations)
        DetailRow("Zona", "${report.locality}, ${report.department}, ${report.province}")

        Spacer(modifier = Modifier.height(10.dp))
        PrivacyProtectedBanner(isApproximate = report.locationApproximate)

        Spacer(modifier = Modifier.height(12.dp))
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
            Text("Ver mis mensajes privados")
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
                .testTag("start_chat_lost_pet_button"),
          ) {
            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Contactar por chat privado")
          }
        }

        if (report.latitude != null && report.longitude != null) {
          Spacer(modifier = Modifier.height(12.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Rounded.Radar,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (report.locationApproximate) {
                  "Zona aproximada (${formatRadiusLabel(report.radiusMeters.toInt())})"
                } else {
                  "Rango de extravío (${formatRadiusLabel(report.radiusMeters.toInt())})"
                },
              style = MaterialTheme.typography.titleSmall,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          StaticMiniMapPreview(
            point = GeoPointData(report.latitude, report.longitude),
            radiusMeters = report.radiusMeters.toInt(),
            title = report.petName,
            modifier = Modifier.fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.medium),
          )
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

@Composable
fun SightingDetailDialog(
  sighting: ReportedSighting,
  distanceMeters: Double?,
  currentUserId: String,
  onStartPrivateChat: () -> Unit,
  onOpenMyChats: () -> Unit,
  onReportPost: (reason: String) -> Unit,
  onBlockUser: () -> Unit,
  onDismiss: () -> Unit,
) {
  var showSafetyDialog by remember { mutableStateOf(false) }
  val isOwnPost = sighting.userId == currentUserId
  val isSheltered = sighting.careStatusEnum() == SightingCareStatus.SHELTERED_AT_HOME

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
              text =
                if (isSheltered) "Mascota resguardada en casa"
                else "Mascota posiblemente perdida",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Reportada por ${sighting.authorName} · ${formatTimeAgo(sighting.capturedAtMillis)}",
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
          base64 = sighting.photoBase64,
          contentDescription = "Foto real de mascota reportada",
          modifier =
            Modifier
              .fillMaxWidth()
              .height(230.dp)
              .clip(MaterialTheme.shapes.large),
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (isSheltered) {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
              Icon(
                Icons.Rounded.Home,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Un vecino la resguardó en su hogar temporal. Escríbele por el chat privado para coordinar de forma segura.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Icon(
              Icons.Rounded.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Capturada en vivo con la cámara de MascotApp",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        DetailRow("Especie y tamaño", "${sighting.speciesEnum().label} · ${sighting.sizeEnum().label}")
        DetailRow("Color", sighting.color)
        DetailRow("Detalles", sighting.details)
        if (sighting.observations.isNotBlank()) DetailRow("Observaciones", sighting.observations)
        if (sighting.locality.isNotBlank() || sighting.province.isNotBlank()) {
          DetailRow(
            "Zona",
            listOf(sighting.locality, sighting.department, sighting.province)
              .filter { it.isNotBlank() }
              .joinToString(", "),
          )
        }
        if (distanceMeters != null) {
          DetailRow("Distancia", "A ${formatDistanceLabel(distanceMeters)} de tu ubicación")
        }

        Spacer(modifier = Modifier.height(10.dp))
        PrivacyProtectedBanner(isApproximate = sighting.locationApproximate || isSheltered)

        Spacer(modifier = Modifier.height(12.dp))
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
            Text("Ver mensajes de posibles dueños")
          }
        } else {
          Button(
            onClick = {
              onDismiss()
              onStartPrivateChat()
            },
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
              ),
            modifier =
              Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("start_chat_sighting_button"),
          ) {
            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isSheltered) "Escribir al hogar que la resguarda" else "Contactar por chat privado")
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text =
            if (isSheltered) "Zona aproximada donde fue encontrada (domicilio oculto)"
            else "Punto donde fue vista",
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.height(6.dp))

        StaticMiniMapPreview(
          point = GeoPointData(sighting.latitude, sighting.longitude),
          radiusMeters = if (sighting.locationApproximate || isSheltered) 400 else null,
          title = if (isSheltered) "Zona aproximada del hallazgo" else "Avistamiento reportado",
          modifier = Modifier.fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.medium),
        )
      }
    }
  }
  }

  if (showSafetyDialog) {
    ReportSafetyDialog(
      authorAlias = sighting.authorName,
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

@Composable
private fun PrivacyProtectedBanner(isApproximate: Boolean) {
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
        text =
          if (isApproximate) {
            "Privacidad activa: ni el domicilio ni datos personales se muestran en público."
          } else {
            "Privacidad activa: la comunicación es 100% privada dentro de MascotApp."
          },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun ReportSafetyDialog(
  authorAlias: String,
  onReport: (reason: String) -> Unit,
  onBlock: () -> Unit,
  onDismiss: () -> Unit,
) {
  var reason by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Seguridad y privacidad") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Si esta publicación contiene información falsa o sospechosa, puedes reportarla o bloquear a $authorAlias.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it.take(300) },
          label = { Text("Motivo del reporte") },
          placeholder = { Text("Ej. Contenido engañoso o pedido de dinero") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
          onClick = onBlock,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
          Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Bloquear a $authorAlias")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onReport(reason.ifBlank { "Publicación sospechosa" }) },
      ) {
        Text("Enviar reporte")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancelar")
      }
    },
  )
}

@Composable
private fun DetailRow(label: String, value: String) {
  Column(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

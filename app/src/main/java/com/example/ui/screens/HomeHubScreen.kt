package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GeoPointData
import com.example.data.model.LostPetReport
import com.example.ui.components.LostPetCard
import com.example.ui.components.LostPetDetailDialog
import com.example.ui.viewmodel.LostPetWithDistance
import com.example.util.LocationHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeHubScreen(
  userAlias: String,
  currentUserId: String,
  userLocation: GeoPointData?,
  isFetchingLocation: Boolean,
  nearbyLostPets: List<LostPetWithDistance>,
  activeLostCount: Int,
  openSightingsCount: Int,
  availableAdoptionCount: Int,
  activeChatsCount: Int,
  onOpenLostPetForm: () -> Unit,
  onOpenLostPetsBrowse: (nearMe: Boolean) -> Unit,
  onOpenSightingsFeed: () -> Unit,
  onOpenCreateSighting: () -> Unit,
  onOpenAdoptionFeed: () -> Unit,
  onOpenCreateAdoption: () -> Unit,
  onOpenChats: () -> Unit,
  onOpenMyPostsAndPrivacy: () -> Unit,
  onStartPrivateChatForPet: (LostPetReport) -> Unit,
  onReportLostPet: (petId: String, reason: String) -> Unit,
  onBlockUser: (userId: String) -> Unit,
  onRefreshLocation: () -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedPet by remember { mutableStateOf<LostPetWithDistance?>(null) }
  var pendingNavigateNearMe by remember { mutableStateOf(false) }

  val locationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
      val granted = result.values.any { it }
      if (granted) {
        onRefreshLocation()
        if (pendingNavigateNearMe) {
          pendingNavigateNearMe = false
          onOpenLostPetsBrowse(true)
        }
      } else {
        pendingNavigateNearMe = false
      }
    }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primary,
              shape = CircleShape,
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Pets,
                  contentDescription = "MascotApp",
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Hola, $userAlias",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "MascotApp · Red segura",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onOpenChats,
              modifier = Modifier.testTag("home_chats_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Chat,
                contentDescription = "Chats privados ($activeChatsCount)",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = onOpenMyPostsAndPrivacy,
              modifier = Modifier.testTag("home_privacy_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = "Mis avisos y privacidad",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = onSignOut,
              modifier = Modifier.testTag("sign_out_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = "Cerrar sesión",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // BRAND BANNER USING OFFICIAL MASCOTAPP ICON ARTWORK (NO AI ILLUSTRATION)
      item {
        Card(
          shape = MaterialTheme.shapes.extraLarge,
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                      )
                  )
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_launcher_art),
              contentDescription = "Logo de MascotApp",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Sin datos personales públicos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Reencuentros y adopciones seguras",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "Publica búsquedas, avistamientos, resguardos o adopciones con chat privado.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // MAIN ENTRY OPTION 1: PERDI MI MASCOTA
      item {
        Card(
          onClick = onOpenLostPetForm,
          shape = MaterialTheme.shapes.extraLarge,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth().testTag("home_lost_pet_card"),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                      )
                  )
                )
                .padding(18.dp),
          ) {
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primary,
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.AddAlert,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "$activeLostCount búsquedas activas",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                  }
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }

              Spacer(modifier = Modifier.height(12.dp))

              Text(
                text = "Perdí mi mascota",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Publica foto, nombre al que responde, señas y delimita provincia o radio en el mapa.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              )

              Spacer(modifier = Modifier.height(12.dp))

              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = onOpenLostPetForm,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("publish_lost_pet_cta"),
                ) {
                  Text("Publicar aviso")
                }
                OutlinedButton(
                  onClick = { onOpenLostPetsBrowse(false) },
                  modifier = Modifier.heightIn(min = 48.dp).testTag("browse_lost_pets_cta"),
                ) {
                  Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Ver perdidas")
                }
              }
            }
          }
        }
      }

      // MAIN ENTRY OPTION 2: MASCOTAS REPORTADAS (SIGHTINGS & SHELTERED IN HOME)
      item {
        Card(
          onClick = onOpenSightingsFeed,
          shape = MaterialTheme.shapes.extraLarge,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth().testTag("home_reported_pets_card"),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                      )
                  )
                )
                .padding(18.dp),
          ) {
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.secondary,
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CameraAlt,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onSecondary,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "$openSightingsCount reportes verificados",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSecondary,
                    )
                  }
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }

              Spacer(modifier = Modifier.height(12.dp))

              Text(
                text = "Mascotas Reportadas",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "¿Viste una mascota o la resguardaste en tu casa? Toma una foto en vivo y habla con el dueño por chat privado.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
              )

              Spacer(modifier = Modifier.height(12.dp))

              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = onOpenCreateSighting,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.secondary,
                      contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("create_sighting_cta"),
                ) {
                  Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Reportar / Cuidar")
                }
                OutlinedButton(
                  onClick = onOpenSightingsFeed,
                  modifier = Modifier.heightIn(min = 48.dp).testTag("view_sightings_cta"),
                ) {
                  Text("Ver todas")
                }
              }
            }
          }
        }
      }

      // MAIN ENTRY OPTION 3: EN ADOPCION
      item {
        Card(
          onClick = onOpenAdoptionFeed,
          shape = MaterialTheme.shapes.extraLarge,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth().testTag("home_adoption_card"),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f),
                      )
                  )
                )
                .padding(18.dp),
          ) {
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.tertiary,
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Favorite,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onTertiary,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "$availableAdoptionCount en adopción responsable",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onTertiary,
                    )
                  }
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }

              Spacer(modifier = Modifier.height(12.dp))

              Text(
                text = "En adopción",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Explora perros, gatos y otros animales que buscan familia o publica un registro sin exponer datos de contacto.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
              )

              Spacer(modifier = Modifier.height(12.dp))

              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = onOpenAdoptionFeed,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.tertiary,
                      contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("view_adoptions_cta"),
                ) {
                  Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Ver en adopción")
                }
                OutlinedButton(
                  onClick = onOpenCreateAdoption,
                  modifier = Modifier.heightIn(min = 48.dp).testTag("create_adoption_cta"),
                ) {
                  Text("Dar en adopción")
                }
              }
            }
          }
        }
      }

      // ACCOUNT / MY POSTS & PRIVACY SHORTCUT
      item {
        Surface(
          onClick = onOpenMyPostsAndPrivacy,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth().testTag("home_my_posts_shortcut"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Security,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Mis avisos y privacidad",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Administra tus publicaciones, alias visible y eliminación de cuenta.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // NEARBY SECTION ("Mascotas perdidas cerca de tu ubicación")
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Rounded.NearMe,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Cerca de tu ubicación",
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          TextButton(
            onClick = {
              if (userLocation != null || LocationHelper.hasLocationPermission(context)) {
                onOpenLostPetsBrowse(true)
              } else {
                pendingNavigateNearMe = true
                locationPermissionLauncher.launch(
                  arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                  )
                )
              }
            },
            modifier = Modifier.heightIn(min = 48.dp).testTag("open_nearby_filter_button"),
          ) {
            Text("Filtrar radio")
          }
        }
      }

      if (userLocation == null) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Text(
                text = "Encuentra mascotas perdidas cerca de ti",
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Activa tu ubicación para ordenar automáticamente los avisos por distancia y filtrar por radio en kilómetros.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(12.dp))
              FilledTonalButton(
                onClick = {
                  if (LocationHelper.hasLocationPermission(context)) {
                    onRefreshLocation()
                  } else {
                    locationPermissionLauncher.launch(
                      arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                      )
                    )
                  }
                },
                enabled = !isFetchingLocation,
                modifier = Modifier.heightIn(min = 48.dp).testTag("activate_location_button"),
              ) {
                if (isFetchingLocation) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Buscando ubicación...")
                } else {
                  Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Mostrar cerca de mi ubicación")
                }
              }
            }
          }
        }
      } else if (nearbyLostPets.isEmpty()) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "No hay mascotas perdidas reportadas dentro de 25 km.",
                style = MaterialTheme.typography.bodyMedium,
              )
              Spacer(modifier = Modifier.height(8.dp))
              TextButton(
                onClick = { onOpenLostPetsBrowse(false) },
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Text("Explorar todo el país")
              }
            }
          }
        }
      } else {
        items(nearbyLostPets, key = { it.report.id }) { item ->
          LostPetCard(
            report = item.report,
            distanceMeters = item.distanceMeters,
            onClick = { selectedPet = item },
          )
        }
      }
    }
  }

  selectedPet?.let { item ->
    LostPetDetailDialog(
      report = item.report,
      distanceMeters = item.distanceMeters,
      currentUserId = currentUserId,
      onStartPrivateChat = { onStartPrivateChatForPet(item.report) },
      onOpenMyChats = onOpenChats,
      onReportPost = { reason -> onReportLostPet(item.report.id, reason) },
      onBlockUser = { onBlockUser(item.report.userId) },
      onDismiss = { selectedPet = null },
    )
  }
}

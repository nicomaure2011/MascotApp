package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.MotionEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.GeoPointData
import com.example.data.model.LostPetReport
import com.example.data.model.ReportedSighting
import com.example.data.model.formatRadiusLabel
import java.io.File
import kotlin.math.roundToInt
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.infowindow.InfoWindow

private fun initOsmdroidConfig(context: Context) {
  val appCtx = context.applicationContext
  val cfg = Configuration.getInstance()
  cfg.userAgentValue = appCtx.packageName
  cfg.osmdroidBasePath = appCtx.cacheDir
  cfg.osmdroidTileCache = File(appCtx.cacheDir, "osmdroid_tiles")
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun rememberManagedMapView(allowParentScrollIntercept: Boolean = true): MapView {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val mapView = remember {
    initOsmdroidConfig(context)
    MapView(context).apply {
      setTileSource(TileSourceFactory.MAPNIK)
      setMultiTouchControls(true)
      zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
      controller.setZoom(14.5)
      if (allowParentScrollIntercept) {
        setOnTouchListener { view, event ->
          when (event.actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_MOVE -> view.parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> view.parent?.requestDisallowInterceptTouchEvent(false)
          }
          false
        }
      }
    }
  }

  DisposableEffect(lifecycleOwner, mapView) {
    mapView.onResume()
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> mapView.onResume()
        Lifecycle.Event.ON_PAUSE -> mapView.onPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      InfoWindow.closeAllInfoWindowsOn(mapView)
      mapView.overlays.clear()
      mapView.onPause()
      mapView.onDetach()
    }
  }

  return mapView
}

@Composable
private fun MapZoomControls(
  mapView: MapView,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
    shape = RoundedCornerShape(14.dp),
    shadowElevation = 2.dp,
    modifier = modifier,
  ) {
    Column {
      IconButton(onClick = { mapView.controller.zoomIn() }) {
        Icon(Icons.Rounded.Add, contentDescription = "Acercar mapa")
      }
      HorizontalDivider(modifier = Modifier.width(32.dp).align(Alignment.CenterHorizontally))
      IconButton(onClick = { mapView.controller.zoomOut() }) {
        Icon(Icons.Rounded.Remove, contentDescription = "Alejar mapa")
      }
    }
  }
}

@Composable
fun LostPetRadiusMapPicker(
  selectedPoint: GeoPointData,
  radiusMeters: Int,
  onPointSelected: (GeoPointData) -> Unit,
  onRadiusChanged: (Int) -> Unit,
  onUseCurrentLocation: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showFullscreen by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Toca el mapa para fijar la zona de extravío",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      FilledTonalButton(
        onClick = onUseCurrentLocation,
        modifier = Modifier.heightIn(min = 48.dp).testTag("use_gps_lost_pet_button"),
      ) {
        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Mi GPS", maxLines = 1)
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(230.dp)
          .clip(MaterialTheme.shapes.medium),
    ) {
      OsmRadiusMapCanvas(
        selectedPoint = selectedPoint,
        radiusMeters = radiusMeters,
        onPointSelected = onPointSelected,
        modifier = Modifier.fillMaxSize(),
      )
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
      ) {
        IconButton(
          onClick = { showFullscreen = true },
          modifier = Modifier.testTag("expand_lost_map_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.OpenInFull,
            contentDescription = "Ampliar mapa",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Radio aproximado de extravío",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = formatRadiusLabel(radiusMeters),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    Slider(
      value = radiusMeters.toFloat(),
      onValueChange = { raw ->
        val stepped = ((raw / 100f).roundToInt() * 100).coerceIn(200, 15000)
        onRadiusChanged(stepped)
      },
      valueRange = 200f..15000f,
      modifier = Modifier.fillMaxWidth().testTag("lost_pet_radius_slider"),
    )

    Text(
      text = String.format("Coordenadas: %.5f, %.5f", selectedPoint.latitude, selectedPoint.longitude),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }

  if (showFullscreen) {
    Dialog(
      onDismissRequest = { showFullscreen = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier =
            Modifier
              .fillMaxSize()
              .statusBarsPadding()
              .navigationBarsPadding(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Zona y radio de extravío",
              style = MaterialTheme.typography.titleLarge,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showFullscreen = false }) {
              Icon(Icons.Rounded.Close, contentDescription = "Cerrar mapa ampliado")
            }
          }
          Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            OsmRadiusMapCanvas(
              selectedPoint = selectedPoint,
              radiusMeters = radiusMeters,
              onPointSelected = onPointSelected,
              modifier = Modifier.fillMaxSize(),
            )
          }
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Radio: ${formatRadiusLabel(radiusMeters)}", style = MaterialTheme.typography.titleSmall)
              Text(
                String.format("%.4f, %.4f", selectedPoint.latitude, selectedPoint.longitude),
                style = MaterialTheme.typography.labelSmall,
              )
            }
            Slider(
              value = radiusMeters.toFloat(),
              onValueChange = { raw ->
                val stepped = ((raw / 100f).roundToInt() * 100).coerceIn(200, 15000)
                onRadiusChanged(stepped)
              },
              valueRange = 200f..15000f,
            )
            Button(
              onClick = { showFullscreen = false },
              modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
              Text("Confirmar zona")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OsmRadiusMapCanvas(
  selectedPoint: GeoPointData,
  radiusMeters: Int,
  onPointSelected: (GeoPointData) -> Unit,
  modifier: Modifier = Modifier,
) {
  val mapView = rememberManagedMapView()
  val currentCallback by rememberUpdatedState(onPointSelected)

  val circleOverlay = remember(mapView) {
    Polygon(mapView).apply {
      fillPaint.color = AndroidColor.argb(55, 200, 75, 36)
      outlinePaint.color = AndroidColor.rgb(200, 75, 36)
      outlinePaint.strokeWidth = 4f
    }
  }

  val markerOverlay = remember(mapView) {
    Marker(mapView).apply {
      title = "Zona probable de extravío"
      infoWindow = null
      setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    }
  }

  val eventsOverlay = remember(mapView) {
    MapEventsOverlay(
      object : MapEventsReceiver {
        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
          currentCallback(GeoPointData(p.latitude, p.longitude))
          return true
        }

        override fun longPressHelper(p: GeoPoint): Boolean {
          currentCallback(GeoPointData(p.latitude, p.longitude))
          return true
        }
      }
    )
  }

  LaunchedEffect(mapView) {
    mapView.overlays.clear()
    mapView.overlays.add(eventsOverlay)
    mapView.overlays.add(circleOverlay)
    mapView.overlays.add(markerOverlay)
  }

  LaunchedEffect(selectedPoint.latitude, selectedPoint.longitude) {
    mapView.controller.animateTo(GeoPoint(selectedPoint.latitude, selectedPoint.longitude))
  }

  Box(modifier = modifier) {
    AndroidView(
      factory = { mapView },
      modifier = Modifier.fillMaxSize(),
      update = { map ->
        val center = GeoPoint(selectedPoint.latitude, selectedPoint.longitude)
        circleOverlay.points = Polygon.pointsAsCircle(center, radiusMeters.toDouble())
        markerOverlay.position = center
        markerOverlay.snippet = "Radio: ${formatRadiusLabel(radiusMeters)}"
        map.invalidate()
      },
    )
    MapZoomControls(
      mapView = mapView,
      modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
    )
  }
}

@Composable
fun SightingPointMapPicker(
  selectedPoint: GeoPointData,
  onPointSelected: (GeoPointData) -> Unit,
  onUseCurrentLocation: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showFullscreen by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Marca dónde viste a la mascota",
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.weight(1f),
      )
      FilledTonalButton(
        onClick = onUseCurrentLocation,
        modifier = Modifier.heightIn(min = 48.dp).testTag("use_gps_sighting_button"),
      ) {
        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Mi GPS", maxLines = 1)
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .height(230.dp)
          .clip(MaterialTheme.shapes.medium),
    ) {
      OsmPointMapCanvas(
        selectedPoint = selectedPoint,
        onPointSelected = onPointSelected,
        modifier = Modifier.fillMaxSize(),
      )
      Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
      ) {
        IconButton(
          onClick = { showFullscreen = true },
          modifier = Modifier.testTag("expand_sighting_map_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.OpenInFull,
            contentDescription = "Ampliar mapa",
            tint = MaterialTheme.colorScheme.secondary,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = String.format("Punto exacto: %.5f, %.5f", selectedPoint.latitude, selectedPoint.longitude),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }

  if (showFullscreen) {
    Dialog(
      onDismissRequest = { showFullscreen = false },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(modifier = Modifier.fillMaxSize()) {
        Column(
          modifier =
            Modifier
              .fillMaxSize()
              .statusBarsPadding()
              .navigationBarsPadding(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Seleccionar punto de avistamiento",
              style = MaterialTheme.typography.titleLarge,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { showFullscreen = false }) {
              Icon(Icons.Rounded.Close, contentDescription = "Cerrar mapa")
            }
          }
          Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            OsmPointMapCanvas(
              selectedPoint = selectedPoint,
              onPointSelected = onPointSelected,
              modifier = Modifier.fillMaxSize(),
            )
          }
          Button(
            onClick = { showFullscreen = false },
            modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp),
          ) {
            Text("Confirmar punto")
          }
        }
      }
    }
  }
}

@Composable
private fun OsmPointMapCanvas(
  selectedPoint: GeoPointData,
  onPointSelected: (GeoPointData) -> Unit,
  modifier: Modifier = Modifier,
) {
  val mapView = rememberManagedMapView()
  val currentCallback by rememberUpdatedState(onPointSelected)

  val markerOverlay = remember(mapView) {
    Marker(mapView).apply {
      title = "Lugar del avistamiento"
      infoWindow = null
      setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    }
  }

  val eventsOverlay = remember(mapView) {
    MapEventsOverlay(
      object : MapEventsReceiver {
        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
          currentCallback(GeoPointData(p.latitude, p.longitude))
          return true
        }

        override fun longPressHelper(p: GeoPoint): Boolean {
          currentCallback(GeoPointData(p.latitude, p.longitude))
          return true
        }
      }
    )
  }

  LaunchedEffect(mapView) {
    mapView.overlays.clear()
    mapView.overlays.add(eventsOverlay)
    mapView.overlays.add(markerOverlay)
  }

  LaunchedEffect(selectedPoint.latitude, selectedPoint.longitude) {
    mapView.controller.animateTo(GeoPoint(selectedPoint.latitude, selectedPoint.longitude))
  }

  Box(modifier = modifier) {
    AndroidView(
      factory = { mapView },
      modifier = Modifier.fillMaxSize(),
      update = { map ->
        markerOverlay.position = GeoPoint(selectedPoint.latitude, selectedPoint.longitude)
        map.invalidate()
      },
    )
    MapZoomControls(
      mapView = mapView,
      modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
    )
  }
}

@Composable
fun StaticMiniMapPreview(
  point: GeoPointData,
  radiusMeters: Int?,
  title: String,
  modifier: Modifier = Modifier,
) {
  val mapView = rememberManagedMapView()

  LaunchedEffect(point.latitude, point.longitude) {
    mapView.controller.setZoom(14.5)
    mapView.controller.setCenter(GeoPoint(point.latitude, point.longitude))
  }

  Box(modifier = modifier) {
    AndroidView(
      factory = { mapView },
      modifier = Modifier.fillMaxSize(),
      update = { map ->
        val center = GeoPoint(point.latitude, point.longitude)
        map.overlays.clear()
        if (radiusMeters != null && radiusMeters > 0) {
          map.overlays.add(
            Polygon(map).apply {
              points = Polygon.pointsAsCircle(center, radiusMeters.toDouble())
              fillPaint.color = AndroidColor.argb(55, 200, 75, 36)
              outlinePaint.color = AndroidColor.rgb(200, 75, 36)
              outlinePaint.strokeWidth = 3.5f
            }
          )
        }
        map.overlays.add(
          Marker(map).apply {
            position = center
            this.title = title
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
          }
        )
        map.invalidate()
      },
    )
    MapZoomControls(
      mapView = mapView,
      modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
    )
  }
}

@Composable
fun CommunityPetsMap(
  lostPets: List<LostPetReport>,
  sightings: List<ReportedSighting>,
  userLocation: GeoPointData?,
  onLostPetClick: (LostPetReport) -> Unit,
  onSightingClick: (ReportedSighting) -> Unit,
  modifier: Modifier = Modifier,
) {
  val mapView = rememberManagedMapView(allowParentScrollIntercept = false)
  val currentOnLostClick by rememberUpdatedState(onLostPetClick)
  val currentOnSightingClick by rememberUpdatedState(onSightingClick)

  val initialCenter =
    remember(userLocation, lostPets, sightings) {
      when {
        userLocation != null -> GeoPoint(userLocation.latitude, userLocation.longitude)
        lostPets.firstOrNull { it.latitude != null && it.longitude != null } != null -> {
          val first = lostPets.first { it.latitude != null && it.longitude != null }
          GeoPoint(first.latitude!!, first.longitude!!)
        }
        sightings.isNotEmpty() -> GeoPoint(sightings.first().latitude, sightings.first().longitude)
        else -> GeoPoint(-34.6037, -58.3816)
      }
    }

  LaunchedEffect(initialCenter) {
    mapView.controller.setZoom(13.0)
    mapView.controller.setCenter(initialCenter)
  }

  Box(modifier = modifier) {
    AndroidView(
      factory = { mapView },
      modifier = Modifier.fillMaxSize(),
      update = { map ->
        map.overlays.clear()

        userLocation?.let { loc ->
          val locPoint = GeoPoint(loc.latitude, loc.longitude)
          map.overlays.add(
            Polygon(map).apply {
              points = Polygon.pointsAsCircle(locPoint, 350.0)
              fillPaint.color = AndroidColor.argb(55, 30, 136, 229)
              outlinePaint.color = AndroidColor.rgb(30, 136, 229)
              outlinePaint.strokeWidth = 3f
            }
          )
          map.overlays.add(
            Marker(map).apply {
              position = locPoint
              title = "Tu ubicación"
              setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
          )
        }

        lostPets.forEach { pet ->
          val lat = pet.latitude
          val lng = pet.longitude
          if (lat != null && lng != null) {
            val pos = GeoPoint(lat, lng)
            map.overlays.add(
              Polygon(map).apply {
                points = Polygon.pointsAsCircle(pos, pet.radiusMeters.toDouble())
                fillPaint.color = AndroidColor.argb(40, 200, 75, 36)
                outlinePaint.color = AndroidColor.argb(170, 200, 75, 36)
                outlinePaint.strokeWidth = 2.5f
              }
            )
            map.overlays.add(
              Marker(map).apply {
                position = pos
                title = "${pet.petName} (${pet.speciesEnum().label} perdida)"
                snippet = "${pet.locality} · Radio ${formatRadiusLabel(pet.radiusMeters.toInt())}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                  currentOnLostClick(pet)
                  true
                }
              }
            )
          }
        }

        sightings.forEach { sighting ->
          val pos = GeoPoint(sighting.latitude, sighting.longitude)
          val isSheltered =
            sighting.careStatusEnum() == com.example.data.model.SightingCareStatus.SHELTERED_AT_HOME
          map.overlays.add(
            Marker(map).apply {
              position = pos
              title =
                if (isSheltered) "Resguardada en hogar: ${sighting.speciesEnum().label}"
                else "Avistamiento: ${sighting.speciesEnum().label}"
              snippet = sighting.details.take(48)
              setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
              setOnMarkerClickListener { _, _ ->
                currentOnSightingClick(sighting)
                true
              }
            }
          )
        }

        map.invalidate()
      },
    )
    MapZoomControls(
      mapView = mapView,
      modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
    )
  }
}

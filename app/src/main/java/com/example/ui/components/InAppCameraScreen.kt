package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.util.ImageCodec
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun InAppCameraScreen(
  onPhotoCaptured: (base64: String, capturedAtMillis: Long) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler { onClose() }

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scope = rememberCoroutineScope()

  var hasPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasPermission = granted
    }

  LaunchedEffect(Unit) {
    if (!hasPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
  var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
  var capturedFile by remember { mutableStateOf<File?>(null) }
  var capturedAtMillis by remember { mutableStateOf(0L) }
  var isCapturing by remember { mutableStateOf(false) }
  var isProcessing by remember { mutableStateOf(false) }
  var cameraError by remember { mutableStateOf<String?>(null) }

  val imageCapture = remember {
    ImageCapture.Builder()
      .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
      .build()
  }

  LaunchedEffect(flashMode) {
    imageCapture.flashMode = flashMode
  }

  DisposableEffect(Unit) {
    onDispose {
      capturedFile?.delete()
    }
  }

  Surface(
    color = Color.Black,
    modifier = Modifier.fillMaxSize(),
  ) {
    if (!hasPermission) {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.Rounded.CameraAlt,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(64.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "Foto en vivo obligatoria",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Para evitar imágenes falsas o generadas con IA, los reportes solo aceptan fotos tomadas directamente desde la cámara de MascotApp.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
          onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("grant_camera_button"),
        ) {
          Text("Permitir acceso a la cámara")
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
          onClick = onClose,
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Volver")
        }
      }
    } else if (capturedFile != null) {
      val previewFile = capturedFile!!
      val previewBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, previewFile.absolutePath) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
          try {
            val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
            android.graphics.BitmapFactory.decodeFile(previewFile.absolutePath, opts)
          } catch (_: Exception) {
            null
          }
        }
      }

      Box(modifier = Modifier.fillMaxSize()) {
        val decodedPreview = previewBitmap
        if (decodedPreview != null) {
          Image(
            bitmap = decodedPreview.asImageBitmap(),
            contentDescription = "Vista previa de foto capturada",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
          )
        }

        Surface(
          color = Color.Black.copy(alpha = 0.65f),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 16.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.VerifiedUser,
              contentDescription = null,
              tint = Color(0xFF96D5BE),
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Foto capturada en vivo desde MascotApp",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
          }
        }

        Row(
          modifier =
            Modifier
              .align(Alignment.BottomCenter)
              .fillMaxWidth()
              .background(Color.Black.copy(alpha = 0.7f))
              .navigationBarsPadding()
              .padding(20.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = {
              previewFile.delete()
              capturedFile = null
            },
            enabled = !isProcessing,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("retake_photo_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Repetir", maxLines = 1)
          }

          Button(
            onClick = {
              isProcessing = true
              scope.launch {
                val base64 = ImageCodec.compressFileToBase64(previewFile)
                previewFile.delete()
                isProcessing = false
                if (!base64.isNullOrBlank()) {
                  onPhotoCaptured(base64, capturedAtMillis)
                } else {
                  cameraError = "No se pudo procesar la foto. Intenta nuevamente."
                  capturedFile = null
                }
              }
            },
            enabled = !isProcessing,
            modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("confirm_photo_button"),
          ) {
            if (isProcessing) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
              )
            } else {
              Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Usar foto")
            }
          }
        }
      }
    } else {
      val previewView = remember { PreviewView(context) }

      LaunchedEffect(lensFacing) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
          {
            try {
              val cameraProvider = providerFuture.get()
              val preview =
                Preview.Builder().build().also {
                  it.surfaceProvider = previewView.surfaceProvider
                }
              val selector =
                CameraSelector.Builder().requireLensFacing(lensFacing).build()
              cameraProvider.unbindAll()
              cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
              cameraError = null
            } catch (e: Exception) {
              cameraError = "Cámara no disponible en este dispositivo (${e.localizedMessage ?: "error"})."
            }
          },
          ContextCompat.getMainExecutor(context),
        )
      }

      Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
          factory = { previewView },
          modifier = Modifier.fillMaxSize(),
        )

        Row(
          modifier =
            Modifier
              .align(Alignment.TopCenter)
              .fillMaxWidth()
              .statusBarsPadding()
              .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledIconButton(
            onClick = onClose,
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = Color.Black.copy(alpha = 0.55f),
                contentColor = Color.White,
              ),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Cerrar cámara",
            )
          }

          Surface(
            color = Color.Black.copy(alpha = 0.55f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.weight(1f, fill = false).padding(horizontal = 8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = Color(0xFF96D5BE),
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Cámara en vivo",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          FilledIconButton(
            onClick = {
              flashMode =
                when (flashMode) {
                  ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                  ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                  else -> ImageCapture.FLASH_MODE_AUTO
                }
            },
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = Color.Black.copy(alpha = 0.55f),
                contentColor = Color.White,
              ),
          ) {
            Icon(
              imageVector =
                when (flashMode) {
                  ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
                  ImageCapture.FLASH_MODE_OFF -> Icons.Rounded.FlashOff
                  else -> Icons.Rounded.FlashAuto
                },
              contentDescription = "Cambiar modo de flash",
            )
          }
        }

        if (cameraError != null) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.align(Alignment.Center).padding(24.dp),
          ) {
            Text(
              text = cameraError.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(16.dp),
            )
          }
        }

        Row(
          modifier =
            Modifier
              .align(Alignment.BottomCenter)
              .fillMaxWidth()
              .background(Color.Black.copy(alpha = 0.55f))
              .navigationBarsPadding()
              .padding(vertical = 22.dp, horizontal = 28.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Spacer(modifier = Modifier.size(48.dp))

          IconButton(
            onClick = {
              if (isCapturing) return@IconButton
              isCapturing = true
              val outFile = File(context.cacheDir, "huellas_sighting_${System.currentTimeMillis()}.jpg")
              val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
              imageCapture.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                  override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturing = false
                    capturedAtMillis = System.currentTimeMillis()
                    capturedFile = outFile
                  }

                  override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    outFile.delete()
                    cameraError = "Error al capturar foto: ${exception.message ?: "intenta de nuevo"}"
                  }
                },
              )
            },
            modifier =
              Modifier
                .size(76.dp)
                .border(4.dp, Color.White, CircleShape)
                .padding(6.dp)
                .background(Color.White, CircleShape)
                .testTag("camera_shutter_button"),
          ) {
            if (isCapturing) {
              CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
            } else {
              Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = "Tomar foto de mascota",
                tint = Color.Black,
                modifier = Modifier.size(30.dp),
              )
            }
          }

          FilledIconButton(
            onClick = {
              lensFacing =
                if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                  CameraSelector.LENS_FACING_FRONT
                } else {
                  CameraSelector.LENS_FACING_BACK
                }
            },
            colors =
              IconButtonDefaults.filledIconButtonColors(
                containerColor = Color.White.copy(alpha = 0.2f),
                contentColor = Color.White,
              ),
          ) {
            Icon(
              imageVector = Icons.Rounded.Cameraswitch,
              contentDescription = "Cambiar cámara",
            )
          }
        }
      }
    }
  }
}

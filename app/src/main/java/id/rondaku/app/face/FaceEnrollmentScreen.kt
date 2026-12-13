package id.rondaku.app.face


import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import id.rondaku.app.Gold
import id.rondaku.app.Navy
import id.rondaku.app.data.FaceProfile
import id.rondaku.app.data.Member
import id.rondaku.app.data.RondakuDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

@Composable
fun FaceEnrollmentScreen(
    member: Member,
    db: RondakuDatabase,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var modelInfo by remember { mutableStateOf("Pemeriksaan model belum dijalankan.") }
    var inspecting by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var consent by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Siapkan kamera dan posisikan wajah.") }
    var busy by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) cameraError = "Izin kamera belum diberikan."
    }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(previewView, lifecycleOwner, hasPermission, imageCapture) {
        var provider: ProcessCameraProvider? = null
        var disposed = false

        if (hasPermission) {
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                if (!disposed) {
                    try {
                        provider = future.get()

                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }

                        provider?.unbindAll()
                        provider?.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            imageCapture
                        )
                    } catch (e: Exception) {
                        cameraError = e.message ?: "Kamera gagal dibuka."
                    }
                }
            }, ContextCompat.getMainExecutor(context))
        }

        onDispose {
            disposed = true
            provider?.unbindAll()
        }
    }

    fun captureFace() {
        if (busy || !consent) return

        busy = true
        status = "Mengambil foto wajah..."
        cameraError = null

        val photoFile = File(
            context.cacheDir,
            "face_${member.memberId}_${System.currentTimeMillis()}.jpg"
        )

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(
                    outputFileResults: ImageCapture.OutputFileResults
                ) {
                    scope.launch {
                        try {
                            status = "Memeriksa wajah..."

                            val saved = withContext(Dispatchers.IO) {
                                val options = FaceDetectorOptions.Builder()
                                    .setPerformanceMode(
                                        FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE
                                    )
                                    .build()

                                val detector = FaceDetection.getClient(options)

                                try {
                                    val image = InputImage.fromFilePath(
                                        context,
                                        Uri.fromFile(photoFile)
                                    )

                                    val faces = Tasks.await(
                                        detector.process(image),
                                        15,
                                        TimeUnit.SECONDS
                                    )

                                    if (faces.size != 1) {
                                        throw IllegalStateException(
                                            if (faces.isEmpty()) {
                                                "Wajah tidak terdeteksi. Coba lagi."
                                            } else {
                                                "Terdeteksi lebih dari satu wajah. Pastikan hanya satu orang di kamera."
                                            }
                                        )
                                    }

                                    val encrypted = FaceDataCrypto.encrypt(
                                        photoFile.readBytes()
                                    )

                                    db.faceProfileDao().save(
                                        FaceProfile(
                                            memberId = member.memberId,
                                            faceData = encrypted,
                                            enrolledAt = System.currentTimeMillis()
                                        )
                                    )
                                    true
                                } finally {
                                    detector.close()
                                    photoFile.delete()
                                }
                            }

                            if (saved) {
                                status = "Pendaftaran wajah berhasil disimpan."
                            }
                        } catch (e: TimeoutException) {
                            photoFile.delete()
                            status = "Pemeriksaan wajah melewati batas 15 detik. Silakan coba lagi."
                        } catch (e: Exception) {
                            photoFile.delete()
                            status = e.message ?: "Pendaftaran gagal. Silakan coba lagi."
                        } finally {
                            busy = false
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    photoFile.delete()
                    busy = false
                    status = "Gagal mengambil foto: ${exception.message}"
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F6FA))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "PENDAFTARAN WAJAH",
            color = Navy,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )

        Text(
            "Anggota: ${member.name}",
            color = Navy,
            fontWeight = FontWeight.SemiBold
        )

        Text("Kelompok: ${member.groupName}", color = Color.DarkGray)
        OutlinedButton(
            enabled = !inspecting,
            onClick = {
                inspecting = true
                modelInfo = "Memeriksa model..."
                scope.launch {
                    modelInfo = withContext(Dispatchers.IO) {
                        try {
                            FaceModelInspector.inspect(context, "face_detector.tflite") +
                                "\n\n" +
                                FaceModelInspector.inspect(context, "face_recognizer.tflite")
                        } catch (e: Exception) {
                            "GAGAL: ${e.javaClass.simpleName}: ${e.message}"
                        }
                    }
                    inspecting = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (inspecting) "MEMERIKSA MODEL..." else "PERIKSA MODEL WAJAH")
        }
        Text(
            modelInfo,
            color = Color.DarkGray,
            fontSize = 11.sp
        )


        if (hasPermission) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Button(onClick = {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }) {
                    Text("BERI IZIN KAMERA")
                }
            }
        }

        Text(
            "Pastikan wajah terlihat jelas, menghadap kamera, dan hanya satu orang di dalam gambar.",
            color = Color.DarkGray,
            fontSize = 13.sp
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = consent,
                onCheckedChange = { consent = it },
                enabled = !busy
            )
            Text(
                "Saya menyetujui pendaftaran dan penyimpanan data foto wajah anggota ini.",
                fontSize = 12.sp
            )
        }

        Text(
            status,
            color = if (status.contains("berhasil", true)) {
                Color(0xFF16803C)
            } else {
                Navy
            },
            fontSize = 13.sp
        )

        cameraError?.let {
            Text(it, color = Color.Red, fontSize = 12.sp)
        }

        Button(
            onClick = { captureFace() },
            enabled = hasPermission && consent && !busy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Navy)
        ) {
            Text(if (busy) "MEMPROSES..." else "AMBIL FOTO & DAFTARKAN")
        }

        OutlinedButton(
            onClick = onClose,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("KEMBALI")
        }
    }
}

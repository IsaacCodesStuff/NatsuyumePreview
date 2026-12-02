package ics.natsuyume.ui.screens.dev

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import ics.natsuyume.R
import ics.natsuyume.core.CoreTrack
import ics.natsuyume.core.NatsuyumeEngineManager
import ics.natsuyume.core.SafFolderResolution
import ics.natsuyume.core.SafFolderResolver

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperPanelScreen(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Observe Engine StateFlows
    val isInitialized by NatsuyumeEngineManager.isInitialized.collectAsState()
    val isPlaying by NatsuyumeEngineManager.isPlaying.collectAsState()
    val playbackPosition by NatsuyumeEngineManager.playbackPosition.collectAsState()
    val duration by NatsuyumeEngineManager.duration.collectAsState()
    val currentTrack by NatsuyumeEngineManager.currentTrack.collectAsState()
    val isScanning by NatsuyumeEngineManager.isScanning.collectAsState()
    val scanProgress by NatsuyumeEngineManager.scanProgress.collectAsState()
    val scanTotal by NatsuyumeEngineManager.scanTotal.collectAsState()
    val scanningFile by NatsuyumeEngineManager.scanningFile.collectAsState()
    val libraryTracks by NatsuyumeEngineManager.libraryTracks.collectAsState()

    // SAF folder resolution state
    var resolvedFolderPath by remember { mutableStateOf<String?>(null) }
    var resolvedFolderLabel by remember { mutableStateOf<String?>(null) }
    var resolutionError by remember { mutableStateOf<String?>(null) }

    // Runtime Storage/Audio Permission Handling
    val requiredPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        "READ_MEDIA_AUDIO"
    } else {
        "READ_EXTERNAL_STORAGE"
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var permissionDeniedPermanently by remember { mutableStateOf(false) }
    var pendingScanAfterPermission by remember { mutableStateOf(false) }

    // Auto-refresh permission state when returning to the activity (e.g. from System Settings)
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = activity as? LifecycleOwner
    if (lifecycleOwner != null) {
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val granted = ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED
                    hasPermission = granted
                    if (granted) {
                        showPermissionRationale = false
                        permissionDeniedPermanently = false
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        val shouldStartPendingScan = pendingScanAfterPermission
        pendingScanAfterPermission = false
        if (isGranted) {
            showPermissionRationale = false
            permissionDeniedPermanently = false
            val targetPath = resolvedFolderPath
            if (shouldStartPendingScan && targetPath != null && isInitialized && !isScanning) {
                NatsuyumeEngineManager.scanFolder(targetPath)
            }
        } else {
            if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, requiredPermission)) {
                permissionDeniedPermanently = true
                showPermissionRationale = false
            } else {
                showPermissionRationale = true
                permissionDeniedPermanently = false
            }
        }
    }

    val startScanWithPermissionCheck: (String) -> Unit = { targetPath ->
        val granted = ContextCompat.checkSelfPermission(context, requiredPermission) == PackageManager.PERMISSION_GRANTED
        hasPermission = granted
        if (granted) {
            showPermissionRationale = false
            permissionDeniedPermanently = false
            if (isInitialized && !isScanning) {
                NatsuyumeEngineManager.scanFolder(targetPath)
            }
        } else {
            if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, requiredPermission) && permissionDeniedPermanently) {
                pendingScanAfterPermission = false
            } else {
                pendingScanAfterPermission = true
                permissionLauncher.launch(requiredPermission)
            }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                Log.w("DevPanel", "Could not persist URI permission: ${e.message}")
            }

            when (val resolution = SafFolderResolver.resolveTreeUri(context, uri)) {
                is SafFolderResolution.Success -> {
                    resolvedFolderPath = resolution.posixPath
                    resolvedFolderLabel = resolution.displayName
                    resolutionError = null
                    startScanWithPermissionCheck(resolution.posixPath)
                }
                is SafFolderResolution.Failure -> {
                    resolvedFolderPath = null
                    resolvedFolderLabel = null
                    resolutionError = resolution.reason
                    pendingScanAfterPermission = false
                }
            }
        }
    }

    val onScanClick: () -> Unit = {
        resolvedFolderPath?.let { path ->
            startScanWithPermissionCheck(path)
        }
    }

    // Seeking slider local state
    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderPos by remember { mutableFloatStateOf(0f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Developer Diagnostics",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Engine, Scanner & Playback Controls",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_arrow_back_24),
                            contentDescription = "Close Developer Panel"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }

            // ---------------------------------------------------------------
            // 1. Engine Status Section
            // ---------------------------------------------------------------
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "1. Engine Status",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Native Engine: ", fontWeight = FontWeight.Medium)
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isInitialized) Color(0xFF2E7D32) else Color(0xFFC62828)
                            ) {
                                Text(
                                    text = if (isInitialized) " INITIALIZED " else " UNINITIALIZED ",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Data Directory: ${context.filesDir.absolutePath}/natsuyume_data",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Discovered Library Tracks: ${libraryTracks.size}",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Playback State: ${if (isPlaying) "Playing" else "Paused"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // ---------------------------------------------------------------
            // 2. Library Scanner Section
            // ---------------------------------------------------------------
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "2. Library Scanner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Storage / Audio Runtime Permission Status
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Storage Permission: ", fontWeight = FontWeight.Medium)
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (hasPermission) Color(0xFF2E7D32) else Color(0xFFE65100)
                            ) {
                                Text(
                                    text = if (hasPermission) " GRANTED " else " NOT GRANTED ",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = permissionName,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Permission Request / Denied Banner if permission is not granted
                        if (!hasPermission) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (permissionDeniedPermanently) {
                                            "Storage Permission Denied (Manual Enable Required)"
                                        } else {
                                            "Storage Permission Required"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (permissionDeniedPermanently) {
                                            "Audio permission ($permissionName) was denied. Android requires enabling it manually in App Settings to allow the native scanner to read music."
                                        } else if (showPermissionRationale) {
                                            "Natsuyume needs audio access ($permissionName) to scan the selected music folder."
                                        } else {
                                            "Audio permission ($permissionName) is required to scan the selected folder."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (permissionDeniedPermanently) {
                                        Button(
                                            onClick = {
                                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                }
                                                context.startActivity(intent)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Text("Open App Settings")
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                pendingScanAfterPermission = false
                                                permissionLauncher.launch(requiredPermission)
                                            }
                                        ) {
                                            Text("Grant Permission ($permissionName)")
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // SAF Folder Picker Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Music Folder:", fontWeight = FontWeight.Medium)
                            Button(
                                onClick = { folderPickerLauncher.launch(null) },
                                enabled = isInitialized && !isScanning
                            ) {
                                Text("Select Music Folder")
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (resolvedFolderLabel != null) {
                                "Selected Folder: $resolvedFolderLabel"
                            } else {
                                "Selected Folder: (No folder selected yet)"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (resolvedFolderLabel != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        if (resolvedFolderPath != null) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = resolvedFolderPath ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val currentError = resolutionError
                        if (currentError != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Folder Not Supported",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = currentError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Scan Actions
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onScanClick,
                                enabled = isInitialized && !isScanning && resolvedFolderPath != null
                            ) {
                                Text(if (isScanning) "Scanning..." else "Rescan Folder")
                            }

                            if (isScanning) {
                                OutlinedButton(
                                    onClick = { NatsuyumeEngineManager.cancelScan() },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Cancel")
                                }
                            }
                        }

                        // Scanning Progress Display
                        if (isScanning) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val progress = if (scanTotal > 0) scanProgress.toFloat() / scanTotal.toFloat() else 0f
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Progress: $scanProgress / $scanTotal files (${(progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (scanningFile.isNotBlank()) {
                                Text(
                                    text = "Indexing: $scanningFile",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------------
            // 3. Playback Diagnostics & Controls Section
            // ---------------------------------------------------------------
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "3. Playback Diagnostics & Controls",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Metadata
                        Text(
                            text = "Title: ${currentTrack?.title?.ifEmpty { "—" } ?: "—"}",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Artist: ${currentTrack?.artist?.ifEmpty { "—" } ?: "—"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Album: ${currentTrack?.album?.ifEmpty { "—" } ?: "—"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Path: ${currentTrack?.path ?: "—"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Position / Duration
                        val effectivePos = if (isSeeking) (seekSliderPos * duration.coerceAtLeast(1L)).toLong() else playbackPosition
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatMs(effectivePos),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = formatMs(duration),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        val sliderValue = if (duration > 0) (effectivePos.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
                        Slider(
                            value = sliderValue,
                            onValueChange = {
                                isSeeking = true
                                seekSliderPos = it
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = isInitialized && duration > 0,
                            onValueChangeFinished = {
                                val targetMs = (seekSliderPos * duration).toLong()
                                NatsuyumeEngineManager.seekTo(targetMs)
                                isSeeking = false
                            }
                        )

                        // Transport Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { NatsuyumeEngineManager.playPrevious() },
                                enabled = isInitialized
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.baseline_skip_previous_24),
                                    contentDescription = "Previous Track"
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Button(
                                onClick = { NatsuyumeEngineManager.togglePlayPause() },
                                enabled = isInitialized,
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(28.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isPlaying) R.drawable.baseline_pause_24 else R.drawable.baseline_play_arrow_24
                                    ),
                                    contentDescription = if (isPlaying) "Pause" else "Play"
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            IconButton(
                                onClick = { NatsuyumeEngineManager.playNext() },
                                enabled = isInitialized
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.baseline_skip_next_24),
                                    contentDescription = "Next Track"
                                )
                            }
                        }
                    }
                }
            }

            // ---------------------------------------------------------------
            // 4. Discovered Tracks Section
            // ---------------------------------------------------------------
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "4. Discovered Tracks (${libraryTracks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = { NatsuyumeEngineManager.reloadLibraryTracks() },
                        enabled = isInitialized
                    ) {
                        Text("Reload")
                    }
                }
            }

            if (libraryTracks.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "No tracks discovered yet. Enter a valid directory path and scan to populate the database.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(libraryTracks) { index, track ->
                    TrackRowItem(
                        index = index + 1,
                        track = track,
                        isCurrent = currentTrack?.path == track.path,
                        onClick = { NatsuyumeEngineManager.playTrack(track) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun TrackRowItem(
    index: Int,
    track: CoreTrack,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$index",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(32.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title.ifEmpty { track.path.substringAfterLast('/') },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${track.artist.ifEmpty { "Unknown Artist" }} • ${track.album.ifEmpty { "Unknown Album" }}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = track.path,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = formatMs(track.duration),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

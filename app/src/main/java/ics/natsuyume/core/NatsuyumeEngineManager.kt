package ics.natsuyume.core

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicLong

object NatsuyumeEngineManager : NatsuyumeBridgeListener {
    private const val TAG = "NatsuyumeEngineManager"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackPosition = MutableStateFlow(0L)
    val playbackPosition: StateFlow<Long> = _playbackPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _currentTrack = MutableStateFlow<CoreTrack?>(null)
    val currentTrack: StateFlow<CoreTrack?> = _currentTrack.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanProgress = MutableStateFlow(0)
    val scanProgress: StateFlow<Int> = _scanProgress.asStateFlow()

    private val _scanTotal = MutableStateFlow(0)
    val scanTotal: StateFlow<Int> = _scanTotal.asStateFlow()

    private val _scanningFile = MutableStateFlow("")
    val scanningFile: StateFlow<String> = _scanningFile.asStateFlow()

    private val _libraryTracks = MutableStateFlow<List<CoreTrack>>(emptyList())
    val libraryTracks: StateFlow<List<CoreTrack>> = _libraryTracks.asStateFlow()

    private val _queueTracks = MutableStateFlow<List<CoreTrack>>(emptyList())
    val queueTracks: StateFlow<List<CoreTrack>> = _queueTracks.asStateFlow()

    private val _queueTrackIndex = MutableStateFlow(-1)
    val queueTrackIndex: StateFlow<Int> = _queueTrackIndex.asStateFlow()

    private val queueReloadGeneration = AtomicLong(0L)

    @Synchronized
    fun init(context: Context): Boolean {
        if (_isInitialized.value) {
            Log.i(TAG, "NatsuyumeEngine already initialized for process")
            return true
        }

        val appDataDir = File(context.applicationContext.filesDir, "natsuyume_data").apply {
            if (!exists()) mkdirs()
        }.absolutePath

        Log.i(TAG, "Initializing NatsuyumeEngine with data dir: $appDataDir")
        val success = NatsuyumeBridge.nativeInit(appDataDir, this)
        if (success) {
            _isInitialized.value = true
            reloadLibraryTracks()
            syncCurrentState()
            reloadQueueState()
            Log.i(TAG, "NatsuyumeEngine initialized successfully")
        } else {
            Log.e(TAG, "Failed to initialize NatsuyumeEngine")
        }
        return success
    }

    private fun syncCurrentState() {
        _isPlaying.value = NatsuyumeBridge.nativeIsPlaying()
        _playbackPosition.value = NatsuyumeBridge.nativeGetPosition()
        _duration.value = NatsuyumeBridge.nativeGetDuration()
        _currentTrack.value = NatsuyumeBridge.nativeGetCurrentTrack()
    }

    fun play() {
        if (!_isInitialized.value) return
        NatsuyumeBridge.nativePlay()
        _isPlaying.value = true
    }

    fun pause() {
        if (!_isInitialized.value) return
        NatsuyumeBridge.nativePause()
        _isPlaying.value = false
    }

    fun togglePlayPause() {
        if (_isPlaying.value) {
            pause()
        } else {
            play()
        }
    }

    fun seekTo(positionMs: Long) {
        if (!_isInitialized.value) return
        NatsuyumeBridge.nativeSeekTo(positionMs)
        _playbackPosition.value = positionMs
    }

    fun playNext() {
        if (!_isInitialized.value) return
        NatsuyumeBridge.nativePlayNext()
    }

    fun playPrevious() {
        if (!_isInitialized.value) return
        NatsuyumeBridge.nativePlayPrevious()
    }

    fun playTracks(
        tracks: List<CoreTrack>,
        startIndex: Int = 0,
        queueName: String = "Preview Queue",
        shuffle: Boolean = false
    ) {
        if (!_isInitialized.value || tracks.isEmpty()) return

        scope.launch(Dispatchers.IO) {
            val paths = tracks.map { it.path }.toTypedArray()
            NatsuyumeBridge.nativeOpenFilesInNewQueue(paths, queueName, shuffle)
            if (!shuffle && startIndex > 0 && startIndex < tracks.size) {
                NatsuyumeBridge.nativeJumpToTrack(startIndex)
            }
            NatsuyumeBridge.nativePlay()
            val activeTrack = NatsuyumeBridge.nativeGetCurrentTrack()
            _currentTrack.value = activeTrack
            if (activeTrack != null && activeTrack.duration > 0) {
                _duration.value = activeTrack.duration
            }
            reloadQueueState()
        }
    }

    fun playTrack(track: CoreTrack) {
        val all = _libraryTracks.value
        val index = all.indexOfFirst { it.path == track.path }
        if (index >= 0) {
            playTracks(all, startIndex = index)
        } else {
            playTracks(listOf(track), startIndex = 0)
        }
    }

    fun jumpToTrack(index: Int) {
        if (!_isInitialized.value || index < 0) return
        scope.launch(Dispatchers.IO) {
            NatsuyumeBridge.nativeJumpToTrack(index)
        }
    }

    fun jumpToTrackByPath(path: String) {
        if (!_isInitialized.value || path.isBlank()) return
        scope.launch(Dispatchers.IO) {
            NatsuyumeBridge.nativeJumpToTrackByPath(path)
        }
    }

    fun scanFolder(folderPath: String) {
        if (!_isInitialized.value) return

        scope.launch(Dispatchers.IO) {
            Log.i(TAG, "Starting scan for: $folderPath")
            NatsuyumeBridge.nativeScanFolder(folderPath)

            while (NatsuyumeBridge.nativeIsScanning()) {
                delay(100)
                NatsuyumeBridge.nativeDrainLibraryCallbacks()
            }

            // Final drain to ensure all batches and scan-finished events are dispatched
            NatsuyumeBridge.nativeDrainLibraryCallbacks()
            reloadLibraryTracks()
            Log.i(TAG, "Scan completed for: $folderPath. Total tracks in library: ${_libraryTracks.value.size}")
        }
    }

    fun cancelScan() {
        if (!_isInitialized.value) return
        NatsuyumeBridge.nativeCancelScan()
    }

    fun reloadLibraryTracks() {
        if (!_isInitialized.value) return
        scope.launch(Dispatchers.IO) {
            val allSongsId = NatsuyumeBridge.nativeGetAllSongsPlaylistId()
            val tracksArray = NatsuyumeBridge.nativeGetTracksForPlaylist(allSongsId)
            val list = tracksArray.toList()
            _libraryTracks.value = list
            Log.d(TAG, "Reloaded library tracks: ${list.size} tracks found")
        }
    }

    fun reloadQueueState() {
        val generation = queueReloadGeneration.incrementAndGet()
        if (!_isInitialized.value) {
            _queueTracks.value = emptyList()
            _queueTrackIndex.value = -1
            return
        }
        scope.launch(Dispatchers.IO) {
            val tracks = NatsuyumeBridge.nativeGetQueueTracks().toList()
            val index = NatsuyumeBridge.nativeGetPlayingTrackIndex()
            if (queueReloadGeneration.get() == generation) {
                _queueTracks.value = tracks
                _queueTrackIndex.value = index
            }
        }
    }

    // --- NatsuyumeBridgeListener implementation ---

    override fun onPlaybackStateChanged(isPlaying: Boolean) {
        scope.launch {
            _isPlaying.value = isPlaying
        }
    }

    override fun onPositionChanged(positionMs: Long) {
        scope.launch {
            _playbackPosition.value = positionMs
        }
    }

    override fun onDurationChanged(durationMs: Long) {
        scope.launch {
            _duration.value = durationMs
        }
    }

    override fun onTrackChanged(track: CoreTrack?) {
        scope.launch {
            _currentTrack.value = track
            if (track != null && track.duration > 0) {
                _duration.value = track.duration
            }
        }
    }

    override fun onScanningChanged(isScanning: Boolean) {
        scope.launch {
            _isScanning.value = isScanning
        }
    }

    override fun onScanProgressChanged(current: Int, total: Int, file: String) {
        scope.launch {
            _scanProgress.value = current
            _scanTotal.value = total
            _scanningFile.value = file
        }
    }

    override fun onLibraryChanged() {
        reloadLibraryTracks()
    }

    override fun onQueueChanged() {
        reloadQueueState()
    }
}

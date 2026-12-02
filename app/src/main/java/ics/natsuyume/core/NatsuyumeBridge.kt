package ics.natsuyume.core

interface NatsuyumeBridgeListener {
    fun onPlaybackStateChanged(isPlaying: Boolean)
    fun onPositionChanged(positionMs: Long)
    fun onDurationChanged(durationMs: Long)
    fun onTrackChanged(track: CoreTrack?)
    fun onScanningChanged(isScanning: Boolean)
    fun onScanProgressChanged(current: Int, total: Int, file: String)
    fun onLibraryChanged()
    fun onQueueChanged()
}

object NatsuyumeBridge {
    init {
        System.loadLibrary("natsuyume_bridge")
    }

    external fun nativeInit(dataDir: String, listener: NatsuyumeBridgeListener): Boolean
    external fun nativePlay()
    external fun nativePause()
    external fun nativeSeekTo(positionMs: Long)
    external fun nativePlayNext()
    external fun nativePlayPrevious()
    external fun nativeIsPlaying(): Boolean
    external fun nativeGetPosition(): Long
    external fun nativeGetDuration(): Long
    external fun nativeGetCurrentTrack(): CoreTrack?
    external fun nativeScanFolder(folderPath: String)
    external fun nativeCancelScan()
    external fun nativeIsScanning(): Boolean
    external fun nativeGetScanProgress(): Int
    external fun nativeGetScanTotal(): Int
    external fun nativeGetScanningFile(): String
    external fun nativeDrainLibraryCallbacks()
    external fun nativeGetTracksForPlaylist(playlistId: Int): Array<CoreTrack>
    external fun nativeGetAllSongsPlaylistId(): Int
    external fun nativeOpenFilesInNewQueue(paths: Array<String>, name: String, shuffle: Boolean)
    external fun nativeJumpToTrack(index: Int)
    external fun nativeGetTrackArtwork(path: String): ByteArray?
    external fun nativeGetAlbumArtwork(albumName: String): ByteArray?
    external fun nativeGetQueueTracks(): Array<CoreTrack>
    external fun nativeGetPlayingTrackIndex(): Int
    external fun nativeJumpToTrackByPath(path: String)
}

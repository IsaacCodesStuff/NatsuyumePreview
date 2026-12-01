package ics.natsuyume.ui.artwork

import android.content.Context
import android.util.LruCache
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import ics.natsuyume.core.NatsuyumeBridge
import ics.natsuyume.core.NatsuyumeEngineManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path.Companion.toOkioPath

object ArtworkCache {

    private const val MAX_BYTES_CACHE_SIZE = 16 * 1024 * 1024

    @Volatile
    private var instance: ImageLoader? = null

    private val bytesCache = object : LruCache<String, ByteArray>(MAX_BYTES_CACHE_SIZE) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size.coerceAtLeast(1)
    }

    private fun trackKey(path: String): String = "track:$path"

    private fun albumKey(albumName: String): String = "album:$albumName"

    fun peekTrackArtwork(path: String): ByteArray? {
        if (path.isBlank()) return null
        return bytesCache.get(trackKey(path))
    }

    fun peekAlbumArtwork(albumName: String): ByteArray? {
        if (albumName.isBlank()) return null
        return bytesCache.get(albumKey(albumName))
    }

    suspend fun getTrackArtwork(path: String): ByteArray? {
        if (path.isBlank()) return null
        val key = trackKey(path)
        bytesCache.get(key)?.let { return it }

        val extracted = withContext(Dispatchers.IO) {
            NatsuyumeBridge.nativeGetTrackArtwork(path)
        }
        if (extracted != null && extracted.isNotEmpty()) {
            bytesCache.put(key, extracted)
            return extracted
        }
        return null
    }

    suspend fun getAlbumArtwork(albumName: String): ByteArray? {
        if (albumName.isBlank()) return null
        val key = albumKey(albumName)
        bytesCache.get(key)?.let { return it }

        if (!NatsuyumeEngineManager.isInitialized.value) return null

        val extracted = withContext(Dispatchers.IO) {
            NatsuyumeBridge.nativeGetAlbumArtwork(albumName)
        }
        if (extracted != null && extracted.isNotEmpty()) {
            bytesCache.put(key, extracted)
            return extracted
        }
        return null
    }

    fun clear() {
        bytesCache.evictAll()
        instance?.memoryCache?.clear()
    }

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .memoryCache {
                    MemoryCache.Builder()
                        .maxSizePercent(context, 0.20)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(context.cacheDir.resolve("artwork_cache").toOkioPath())
                        .maxSizeBytes(64L * 1024 * 1024)
                        .build()
                }
                .build()
                .also { instance = it }
        }
    }
}
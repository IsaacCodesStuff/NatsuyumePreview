package ics.natsuyume.ui.screens.universal.detail.model

import androidx.annotation.DrawableRes
import ics.natsuyume.R
import ics.natsuyume.core.CoreTrack
import java.util.Locale

private const val UNKNOWN_ALBUM = "Unknown Album"
private const val UNKNOWN_ARTIST = "Unknown Artist"

private data class AlbumGroupKey(
    val albumKey: String,
    val artistKey: String
)

data class AlbumLibraryResult(
    val albums: List<Album>,
    val tracksByAlbumId: Map<String, List<CoreTrack>>
)

fun groupTracksIntoAlbums(
    tracks: List<CoreTrack>,
    @DrawableRes fallbackArtwork: Int = R.drawable.albumcover
): AlbumLibraryResult {
    if (tracks.isEmpty()) {
        return AlbumLibraryResult(
            albums = emptyList(),
            tracksByAlbumId = emptyMap()
        )
    }

    val deduplicated = tracks.distinctBy { it.path }

    val grouped = deduplicated.groupBy { track ->
        val albumTitle = track.album.trim().ifEmpty { UNKNOWN_ALBUM }
        val artistName = track.artist.trim().ifEmpty { UNKNOWN_ARTIST }
        AlbumGroupKey(
            albumKey = albumTitle.lowercase(Locale.ROOT),
            artistKey = artistName.lowercase(Locale.ROOT)
        )
    }

    val albumTrackComparator = compareBy<CoreTrack>(
        { it.path.lowercase(Locale.ROOT) },
        { it.title.lowercase(Locale.ROOT) }
    )

    val entries = grouped.map { (key, groupTracks) ->
        val sortedTracks = groupTracks.sortedWith(albumTrackComparator)
        val firstTrack = sortedTracks.first()
        val displayTitle = firstTrack.album.trim().ifEmpty { UNKNOWN_ALBUM }
        val displayArtist = firstTrack.artist.trim().ifEmpty { UNKNOWN_ARTIST }
        val totalDurationMs = sortedTracks.sumOf { it.duration.coerceAtLeast(0L) }
        val albumId = "album:${key.albumKey.length}:${key.albumKey}:${key.artistKey.length}:${key.artistKey}"

        val album = Album(
            id = albumId,
            title = displayTitle,
            artist = displayArtist,
            songCount = sortedTracks.size,
            year = 0,
            duration = formatAlbumDuration(totalDurationMs),
            artwork = fallbackArtwork
        )
        album to sortedTracks
    }.sortedWith(
        compareBy<Pair<Album, List<CoreTrack>>>(
            { it.first.title.lowercase(Locale.ROOT) },
            { it.first.artist.lowercase(Locale.ROOT) }
        )
    )

    return AlbumLibraryResult(
        albums = entries.map { it.first },
        tracksByAlbumId = entries.associate { (album, albumTracks) -> album.id to albumTracks }
    )
}

internal fun formatAlbumDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}

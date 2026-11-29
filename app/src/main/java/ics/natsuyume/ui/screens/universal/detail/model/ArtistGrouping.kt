package ics.natsuyume.ui.screens.universal.detail.model

import androidx.annotation.DrawableRes
import ics.natsuyume.R
import ics.natsuyume.core.CoreTrack
import java.util.Locale

private const val UNKNOWN_ALBUM = "Unknown Album"
private const val UNKNOWN_ARTIST = "Unknown Artist"

data class ArtistLibraryResult(
    val artists: List<Artist>,
    val tracksByArtistId: Map<String, List<CoreTrack>>
)

fun groupTracksIntoArtists(
    tracks: List<CoreTrack>,
    @DrawableRes fallbackArtwork: Int = R.drawable.inorin
): ArtistLibraryResult {
    if (tracks.isEmpty()) {
        return ArtistLibraryResult(
            artists = emptyList(),
            tracksByArtistId = emptyMap()
        )
    }

    val deduplicated = tracks.distinctBy { it.path }

    val grouped = deduplicated.groupBy { track ->
        normalizedArtistName(track.artist)
    }

    val artistTrackComparator = compareBy<CoreTrack>(
        { normalizedAlbumName(it.album) },
        { it.path.lowercase(Locale.ROOT) },
        { it.title.lowercase(Locale.ROOT) }
    )

    val entries = grouped.map { (artistKey, groupTracks) ->
        val sortedTracks = groupTracks.sortedWith(artistTrackComparator)
        val displayName = sortedTracks.first().artist.trim().ifEmpty { UNKNOWN_ARTIST }
        val albumCount = sortedTracks.map { normalizedAlbumName(it.album) }.distinct().size
        val artistId = "artist:${artistKey.length}:$artistKey"

        val artist = Artist(
            id = artistId,
            name = displayName,
            albumCount = albumCount,
            artwork = fallbackArtwork
        )
        artist to sortedTracks
    }.sortedBy { it.first.name.lowercase(Locale.ROOT) }

    return ArtistLibraryResult(
        artists = entries.map { it.first },
        tracksByArtistId = entries.associate { (artist, artistTracks) -> artist.id to artistTracks }
    )
}

private fun normalizedArtistName(artist: String): String =
    artist.trim().ifEmpty { UNKNOWN_ARTIST }.lowercase(Locale.ROOT)

private fun normalizedAlbumName(album: String): String =
    album.trim().ifEmpty { UNKNOWN_ALBUM }.lowercase(Locale.ROOT)

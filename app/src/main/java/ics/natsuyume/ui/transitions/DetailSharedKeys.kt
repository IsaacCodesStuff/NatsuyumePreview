package ics.natsuyume.ui.transitions

import ics.natsuyume.ui.screens.universal.detail.model.Album
import ics.natsuyume.ui.screens.universal.detail.model.Artist
import ics.natsuyume.ui.screens.universal.detail.model.DetailContent
import ics.natsuyume.ui.screens.universal.detail.model.Playlist

object DetailSharedKeys {

    private fun namespace(content: DetailContent): String = when (content) {
        is Album -> "album-${content.id}"
        is Artist -> "artist-${content.id}"
        is Playlist -> "playlist-${content.id}"
    }

    fun artwork(content: DetailContent): String =
        namespace(content)

    fun title(content: DetailContent): String =
        "${namespace(content)}-title"

    fun subtitle(content: DetailContent): String =
        "${namespace(content)}-subtitle"

    fun metadata(content: DetailContent, metadataKey: String): String =
        "${namespace(content)}-metadata-$metadataKey"
}

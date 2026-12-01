package ics.natsuyume.ui.screens.universal.detail.model

data class Playlist(
    override val id: String,
    val name: String,
    val songCount: Int,
    val duration: String,
    override val artwork: Any? = null
) : DetailContent {
    override val title: String
        get() = name

    override val subtitle: String?
        get() = null

    override val metadata: List<DetailMetadata>
        get() = listOf(
            DetailMetadata(key = "song_count", text = "$songCount songs"),
            DetailMetadata(key = "duration", text = duration)
        )
}

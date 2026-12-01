package ics.natsuyume.ui.screens.universal.detail.model

data class Artist(
    override val id: String,
    val name: String,
    val albumCount: Int,
    override val artwork: Any? = null
) : DetailContent {
    override val title: String
        get() = name

    override val subtitle: String?
        get() = null

    override val metadata: List<DetailMetadata>
        get() = listOf(
            DetailMetadata(key = "album_count", text = "$albumCount albums")
        )
}

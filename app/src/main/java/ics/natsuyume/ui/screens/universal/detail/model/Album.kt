package ics.natsuyume.ui.screens.universal.detail.model

data class Album(
    override val id: String,
    override val title: String,
    val artist: String,
    val songCount: Int,
    val year: Int = 0,
    val duration: String,
    override val artwork: Any? = null
) : DetailContent {
    override val subtitle: String
        get() = artist

    override val metadata: List<DetailMetadata>
        get() = buildList {
            if (year > 0) {
                add(DetailMetadata(key = "year", text = "$year"))
            }
            add(DetailMetadata(key = "song_count", text = "$songCount songs"))
            add(DetailMetadata(key = "duration", text = duration))
        }
}
package ics.natsuyume.ui.screens.universal.detail.model

import androidx.annotation.DrawableRes

data class Album(
    val id: String,
    val title: String,
    val artist: String,
    val songCount: Int,
    val year: Int,
    val duration: String,
    @DrawableRes val artwork: Int
)
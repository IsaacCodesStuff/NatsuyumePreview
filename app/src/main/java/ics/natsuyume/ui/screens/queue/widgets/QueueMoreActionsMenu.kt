package ics.natsuyume.ui.screens.queue.widgets

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import ics.natsuyume.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QueueMoreActionsMenu(
    onShareSongsClick: () -> Unit,
    onExportM3uClick: () -> Unit,
    onSelectMultipleClick: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    FloatingActionButtonMenu(
        expanded = expanded,
        button = {
            IconButton(
                onClick = { expanded = !expanded }
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_more_vert_24),
                    contentDescription = "More queue actions"
                )
            }
        }
    ) {
        FloatingActionButtonMenuItem(
            onClick = {
                expanded = false
                onShareSongsClick()
            },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.baseline_share_24),
                    contentDescription = null
                )
            },
            text = { Text("Share songs") }
        )

        FloatingActionButtonMenuItem(
            onClick = {
                expanded = false
                onExportM3uClick()
            },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.baseline_ios_share_24),
                    contentDescription = null
                )
            },
            text = { Text("Export as .m3u") }
        )

        FloatingActionButtonMenuItem(
            onClick = {
                expanded = false
                onSelectMultipleClick()
            },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.baseline_playlist_add_check_24),
                    contentDescription = null
                )
            },
            text = { Text("Select multiple") }
        )
    }
}
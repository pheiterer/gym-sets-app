package com.example.wearostrainingmanagement.tile

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.example.wearostrainingmanagement.complication.RestComplicationService

/**
 * Buttons on the tile. They open the app with one of these as an extra, so
 * the app's timer does the work whether or not it was already running.
 */
enum class TileAction(val id: String) {
    /** Start the last block again: same sets, rest and muscles. */
    PLAY_LAST("play_last"),

    /** Pause a running rest, or resume a paused one. */
    TOGGLE("toggle"),

    SKIP("skip");

    companion object {
        const val EXTRA = "com.example.wearostrainingmanagement.TILE_ACTION"

        fun from(intent: Intent?): TileAction? =
            intent?.getStringExtra(EXTRA)?.let { id -> entries.firstOrNull { it.id == id } }
    }
}

/** Asks the tile and the complication to redraw from the latest status. */
object SurfaceUpdates {
    fun request(context: Context) {
        val app = context.applicationContext
        TileService.getUpdater(app).requestUpdate(RestTileService::class.java)
        ComplicationDataSourceUpdateRequester
            .create(app, ComponentName(app, RestComplicationService::class.java))
            .requestUpdateAll()
    }
}

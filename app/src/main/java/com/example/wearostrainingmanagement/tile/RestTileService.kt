package com.example.wearostrainingmanagement.tile

import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.example.wearostrainingmanagement.appContainer
import com.example.wearostrainingmanagement.presentation.MuscleUiState
import com.google.common.util.concurrent.ListenableFuture

/**
 * The rest-timer tile: what to train and Play when idle, a self-ticking
 * countdown while resting, and a short "done" card after the last set.
 */
class RestTileService : TileService() {

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest,
    ): ListenableFuture<TileBuilders.Tile> = immediate {
        val container = appContainer
        val muscles = container.muscleRepository.let { repo ->
            MuscleUiState(repo.today(), repo.histories.value, repo.plan.value)
        }
        val now = System.currentTimeMillis()
        val model = tileModelOf(
            status = container.workoutStatusRepository.status.value,
            lastBlock = container.workoutStatusRepository.lastBlock.value,
            muscles = muscles,
            nowEpochMillis = now,
        )
        val renderer = TileRenderer(this, requestParams.deviceConfiguration)
        val timeline = TimelineBuilders.Timeline.Builder()
        if (model is TileModel.Completed) {
            // Back to idle on its own after a few seconds, without another request.
            timeline.addTimelineEntry(
                TimelineBuilders.TimelineEntry.Builder()
                    .setLayout(LayoutElementBuilders.Layout.fromLayoutElement(renderer.layout(model)))
                    .setValidity(
                        TimelineBuilders.TimeInterval.Builder()
                            .setEndMillis(model.showUntilEpochMillis)
                            .build()
                    )
                    .build()
            )
            timeline.addTimelineEntry(
                TimelineBuilders.TimelineEntry.Builder()
                    .setLayout(LayoutElementBuilders.Layout.fromLayoutElement(renderer.layout(model.next)))
                    .setValidity(
                        TimelineBuilders.TimeInterval.Builder()
                            .setStartMillis(model.showUntilEpochMillis)
                            .build()
                    )
                    .build()
            )
        } else {
            timeline.addTimelineEntry(
                TimelineBuilders.TimelineEntry.Builder().setLayout(LayoutElementBuilders.Layout.fromLayoutElement(renderer.layout(model))).build()
            )
        }
        TileBuilders.Tile.Builder()
            .setResourcesVersion(TileRenderer.RESOURCES_VERSION)
            .setTileTimeline(timeline.build())
            .apply {
                // Some tile hosts (seen on a Xiaomi Watch 2) keep showing the
                // first entry; asking again when it ends brings back idle there too.
                if (model is TileModel.Completed) {
                    setFreshnessIntervalMillis((model.showUntilEpochMillis - now).coerceAtLeast(1_000L))
                }
            }
            .build()
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> = immediate { TileRenderer.resources() }

    private fun <T : Any> immediate(block: () -> T): ListenableFuture<T> =
        CallbackToFutureAdapter.getFuture { completer ->
            try {
                completer.set(block())
            } catch (e: Exception) {
                completer.setException(e)
            }
            "RestTileService"
        }
}

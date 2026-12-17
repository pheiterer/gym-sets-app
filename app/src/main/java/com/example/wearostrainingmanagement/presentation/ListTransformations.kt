package com.example.wearostrainingmanagement.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight

/*
 * Items in a TransformingLazyColumn have to opt in to the list's transformation.
 * Without it nothing shrinks near the round screen's top and bottom: full-width
 * text gets clipped by the circle, and the last item ends up half off screen.
 * M3 components take `transformation = SurfaceTransformation(spec)` plus
 * [transformedHeight]; plain content uses [transformingContent].
 */

/**
 * For plain text and rows: shrinks and fades them near the edges like the M3
 * components, and asks the list for the usual padding when they are first or last.
 */
@Composable
internal fun TransformingLazyColumnItemScope.transformingContent(
    spec: TransformationSpec,
): Modifier = Modifier
    .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
    .transformedHeight(this, spec)
    .graphicsLayer {
        with(spec) {
            applyContainerTransformation(scrollProgress)
            applyContentTransformation(scrollProgress)
        }
    }

package com.example.wearostrainingmanagement.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.CheckboxButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.data.muscles.BodyRegion
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup

/**
 * Step 1 of choosing a block's muscles: the main one, required.
 * Today's planned muscles (or, without a plan, suggested ones) come first
 * so the usual pick is one tap away.
 */
@Composable
fun MainMuscleScreen(
    state: MuscleUiState,
    selected: MuscleGroup?,
    onSelect: (MuscleGroup) -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.testTag("main_muscle_list")
        ) {
            item { Header(spec, R.string.main_muscle) }
            // Today's plan when there is one, otherwise the longest-waiting muscles.
            val first = state.pickFirst
            val planned = state.plannedToday.isNotEmpty()
            if (first.isNotEmpty()) {
                item { SubHeader(spec, if (planned) R.string.planned_today else R.string.suggested) }
                val prefix = if (planned) "planned" else "suggested"
                first.forEach { group ->
                    item(key = "${prefix}_${group.name}") {
                        MainMuscleOption(state, group, selected, onSelect, spec, tag = "${prefix}_${group.name}")
                    }
                }
            }
            BodyRegion.entries.forEach { region ->
                item { SubHeader(spec, region.label) }
                MuscleGroup.entries.filter { it.region == region }.forEach { group ->
                    item(key = group.name) {
                        MainMuscleOption(state, group, selected, onSelect, spec, tag = "main_${group.name}")
                    }
                }
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.MainMuscleOption(
    state: MuscleUiState,
    group: MuscleGroup,
    selected: MuscleGroup?,
    onSelect: (MuscleGroup) -> Unit,
    spec: TransformationSpec,
    tag: String,
) {
    val lastTrained = state.lastTrained(group)
    RadioButton(
        selected = group == selected,
        onSelect = { onSelect(group) },
        modifier = Modifier
            .fillMaxWidth()
            .transformedHeight(this, spec)
            .testTag(tag),
        transformation = SurfaceTransformation(spec),
        icon = { RecencyDot(lastTrained.recency) },
        label = { Text(stringResource(group.label)) },
        secondaryLabel = { Text(lastTrainedText(lastTrained)) }
    )
}

/** Step 2: other muscles the block also worked. They count as half sets. */
@Composable
fun SecondaryMusclesScreen(
    state: MuscleUiState,
    primary: MuscleGroup,
    selected: Set<MuscleGroup>,
    onToggle: (MuscleGroup) -> Unit,
    onDone: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.testTag("secondary_muscle_list")
        ) {
            item { Header(spec, R.string.also_worked) }
            // Done sits at the top: most blocks have no secondary muscle, so
            // it should be one tap away instead of at the end of the list.
            item {
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                        .testTag("targets_done"),
                    transformation = SurfaceTransformation(spec),
                    icon = { Icon(Icons.Filled.Check, contentDescription = null) },
                    label = { Text(stringResource(R.string.done)) }
                )
            }
            item { SubHeader(spec, R.string.optional) }
            secondaryOptions(state, primary, selected, onToggle, spec)
        }
    }
}

private fun TransformingLazyColumnScope.secondaryOptions(
    state: MuscleUiState,
    primary: MuscleGroup,
    selected: Set<MuscleGroup>,
    onToggle: (MuscleGroup) -> Unit,
    spec: TransformationSpec,
) {
    MuscleGroup.entries.filter { it != primary }.forEach { group ->
        item(key = group.name) {
            val lastTrained = state.lastTrained(group)
            CheckboxButton(
                checked = group in selected,
                onCheckedChange = { onToggle(group) },
                modifier = Modifier
                    .fillMaxWidth()
                    .transformedHeight(this, spec)
                    .testTag("secondary_${group.name}"),
                transformation = SurfaceTransformation(spec),
                icon = { RecencyDot(lastTrained.recency) },
                label = { Text(stringResource(group.label)) },
                secondaryLabel = { Text(lastTrainedText(lastTrained)) }
            )
        }
    }
}

@Composable
internal fun TransformingLazyColumnItemScope.Header(spec: TransformationSpec, @StringRes text: Int) {
    ListHeader(
        modifier = Modifier.transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec)
    ) { Text(stringResource(text)) }
}

@Composable
internal fun TransformingLazyColumnItemScope.SubHeader(spec: TransformationSpec, @StringRes text: Int) {
    ListSubHeader(
        modifier = Modifier.transformedHeight(this, spec),
        transformation = SurfaceTransformation(spec)
    ) { Text(stringResource(text)) }
}

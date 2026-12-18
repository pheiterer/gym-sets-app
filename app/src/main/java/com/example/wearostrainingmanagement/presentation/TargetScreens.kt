package com.example.wearostrainingmanagement.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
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
import androidx.wear.compose.material3.Text
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.data.muscles.BodyRegion
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup

/**
 * Step 1 of choosing a block's muscles: the main one, required.
 * Suggested muscles come first so the usual pick is one tap away.
 */
@Composable
fun MainMuscleScreen(
    state: MuscleUiState,
    selected: MuscleGroup?,
    onSelect: (MuscleGroup) -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item { ListHeader { Text(stringResource(R.string.main_muscle)) } }
            val suggested = state.suggested
            if (suggested.isNotEmpty()) {
                item { ListSubHeader { Text(stringResource(R.string.suggested)) } }
                suggested.forEach { group ->
                    item(key = "suggested_${group.name}") {
                        MainMuscleOption(state, group, selected, onSelect, tag = "suggested_${group.name}")
                    }
                }
            }
            BodyRegion.entries.forEach { region ->
                item { ListSubHeader { Text(stringResource(region.label)) } }
                MuscleGroup.entries.filter { it.region == region }.forEach { group ->
                    item(key = group.name) {
                        MainMuscleOption(state, group, selected, onSelect, tag = "main_${group.name}")
                    }
                }
            }
        }
    }
}

@Composable
private fun MainMuscleOption(
    state: MuscleUiState,
    group: MuscleGroup,
    selected: MuscleGroup?,
    onSelect: (MuscleGroup) -> Unit,
    tag: String,
) {
    val lastTrained = state.lastTrained(group)
    RadioButton(
        selected = group == selected,
        onSelect = { onSelect(group) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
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
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item { ListHeader { Text(stringResource(R.string.also_worked)) } }
            // Done sits at the top: most blocks have no secondary muscle, so
            // it should be one tap away instead of at the end of the list.
            item {
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("targets_done"),
                    icon = { Icon(Icons.Filled.Check, contentDescription = null) },
                    label = { Text(stringResource(R.string.done)) }
                )
            }
            item { ListSubHeader { Text(stringResource(R.string.optional)) } }
            secondaryOptions(state, primary, selected, onToggle)
        }
    }
}

private fun TransformingLazyColumnScope.secondaryOptions(
    state: MuscleUiState,
    primary: MuscleGroup,
    selected: Set<MuscleGroup>,
    onToggle: (MuscleGroup) -> Unit,
) {
    MuscleGroup.entries.filter { it != primary }.forEach { group ->
        item(key = group.name) {
            val lastTrained = state.lastTrained(group)
            CheckboxButton(
                checked = group in selected,
                onCheckedChange = { onToggle(group) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("secondary_${group.name}"),
                icon = { RecencyDot(lastTrained.recency) },
                label = { Text(stringResource(group.label)) },
                secondaryLabel = { Text(lastTrainedText(lastTrained)) }
            )
        }
    }
}

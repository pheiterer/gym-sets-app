package com.example.wearostrainingmanagement.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.CheckboxButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.example.wearostrainingmanagement.R
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup

/**
 * Shown on the first open of each day: pick the muscles to train today.
 * Overdue muscles come first. Done with nothing picked skips for today.
 */
@Composable
fun DailyPlanScreen(
    state: MuscleUiState,
    onDone: (List<MuscleGroup>) -> Unit,
) {
    // Names, so the picks survive process death.
    var picked by rememberSaveable { mutableStateOf(state.plannedToday.map { it.name }) }
    val options = state.planOptions
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.testTag("daily_plan_list")
        ) {
            item { Header(spec, R.string.train_today) }
            item {
                Button(
                    // Saved in list order, so the picker shows overdue muscles first too.
                    onClick = { onDone(options.filter { it.name in picked }) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec)
                        .testTag("plan_done"),
                    transformation = SurfaceTransformation(spec),
                    icon = { Icon(Icons.Filled.Check, contentDescription = null) },
                    label = {
                        Text(stringResource(if (picked.isEmpty()) R.string.skip_today else R.string.done))
                    }
                )
            }
            options.forEach { group ->
                item(key = group.name) {
                    val lastTrained = state.lastTrained(group)
                    CheckboxButton(
                        checked = group.name in picked,
                        onCheckedChange = { checked ->
                            picked = if (checked) picked + group.name else picked - group.name
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec)
                            .testTag("plan_${group.name}"),
                        transformation = SurfaceTransformation(spec),
                        icon = { RecencyDot(lastTrained.recency) },
                        label = { Text(stringResource(group.label)) },
                        secondaryLabel = { Text(lastTrainedText(lastTrained)) }
                    )
                }
            }
        }
    }
}

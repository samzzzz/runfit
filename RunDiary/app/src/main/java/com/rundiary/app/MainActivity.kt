package com.rundiary.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rundiary.app.data.RunRecord
import com.rundiary.app.ui.AppViewModel
import com.rundiary.app.ui.EditorScreen
import com.rundiary.app.ui.ListScreen
import com.rundiary.app.ui.theme.RunDiaryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RunDiaryTheme {
                AppRoot()
            }
        }
    }
}

private sealed interface Route {
    data object List : Route
    data class Editor(val record: RunRecord, val isEdit: Boolean) : Route
}

@Composable
private fun AppRoot(viewModel: AppViewModel = viewModel()) {
    var route by remember { mutableStateOf<Route>(Route.List) }

    when (val r = route) {
        Route.List -> ListScreen(
            viewModel = viewModel,
            onAdd = {
                route = Route.Editor(
                    record = RunRecord(dateTimeMillis = System.currentTimeMillis()),
                    isEdit = false,
                )
            },
            onEdit = { record -> route = Route.Editor(record = record, isEdit = true) },
        )

        is Route.Editor -> EditorScreen(
            record = r.record,
            isEdit = r.isEdit,
            viewModel = viewModel,
            onBack = { route = Route.List },
        )
    }
}

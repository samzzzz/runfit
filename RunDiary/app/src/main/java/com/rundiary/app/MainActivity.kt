package com.rundiary.app

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rundiary.app.data.RunRecord
import com.rundiary.app.ui.AppViewModel
import com.rundiary.app.ui.EditorScreen
import com.rundiary.app.ui.ListScreen
import com.rundiary.app.ui.theme.RunDiaryTheme
import kotlinx.coroutines.delay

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
    val context = LocalContext.current
    var exitArmed by remember { mutableStateOf(false) }

    // 首页：第一次返回只提示，2 秒内再返回才退出；编辑页：返回回首页
    BackHandler(enabled = route is Route.List) {
        if (exitArmed) {
            (context as? Activity)?.finish()
        } else {
            exitArmed = true
            Toast.makeText(context, "再按一次退出 RunFit", Toast.LENGTH_SHORT).show()
        }
    }
    BackHandler(enabled = route is Route.Editor) {
        route = Route.List
    }
    LaunchedEffect(exitArmed) {
        if (exitArmed) {
            delay(2_000)
            exitArmed = false
        }
    }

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

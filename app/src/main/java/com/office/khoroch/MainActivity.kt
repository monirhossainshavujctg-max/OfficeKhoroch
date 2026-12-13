package com.office.khoroch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scheme = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF2DD4BF))
            else lightColorScheme(primary = Color(0xFF0F766E))
            MaterialTheme(colorScheme = scheme) {
                val vm: AppVM = viewModel()
                val snack = remember { SnackbarHostState() }
                LaunchedEffect(vm.msg) { vm.msg?.let { snack.showSnackbar(it); vm.msg = null } }

                if (vm.user == null) {
                    Scaffold(snackbarHost = { SnackbarHost(snack) }) { p ->
                        Box(Modifier.padding(p).fillMaxSize()) { AuthScreen(vm) }
                    }
                } else {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snack) },
                        bottomBar = {
                            NavigationBar {
                                listOf("➕" to "যোগ", "📋" to "তালিকা", "📊" to "হিসাব", "⚙️" to "সেটিংস")
                                    .forEachIndexed { i, (icon, label) ->
                                        NavigationBarItem(
                                            selected = vm.tab == i,
                                            onClick = { vm.tab = i },
                                            icon = { Text(icon) },
                                            label = { Text(label) },
                                        )
                                    }
                            }
                        },
                    ) { p ->
                        Box(Modifier.padding(p).fillMaxSize()) {
                            when (vm.tab) {
                                0 -> AddScreen(vm)
                                1 -> ListScreen(vm)
                                2 -> SummaryScreen(vm)
                                else -> SettingsScreen(vm)
                            }
                        }
                    }
                }
            }
        }
    }
}

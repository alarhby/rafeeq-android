package com.rafeeq.shipping

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rafeeq.shipping.data.RafeeqViewModel
import com.rafeeq.shipping.ui.screens.AccountAdminScreen
import com.rafeeq.shipping.ui.screens.CreateShipmentScreen
import com.rafeeq.shipping.ui.screens.HomeScreen
import com.rafeeq.shipping.ui.screens.TrackShipmentScreen
import com.rafeeq.shipping.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                RafeeqTheme {
                    RafeeqRootApp()
                }
            }
        }
    }
}

private enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("الرئيسية", Icons.Outlined.Home),
    SEND("إرسال", Icons.Outlined.AddBox),
    TRACK("تتبع", Icons.Outlined.LocalShipping),
    ACCOUNT("حسابي", Icons.Outlined.Person)
}

@Composable
private fun RafeeqRootApp(vm: RafeeqViewModel = viewModel()) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var activeTab by remember { mutableStateOf(NavTab.HOME) }
    var trackTargetCode by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.initialize(context)
    }

    LaunchedEffect(vm.toastMessage) {
        val msg = vm.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.toastMessage = null
        }
    }

    Scaffold(
        containerColor = SurfaceBg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = CardWhite,
                tonalElevation = 0.dp
            ) {
                NavTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { activeTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldPrimary,
                            selectedTextColor = EmeraldPrimary,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                            indicatorColor = EmeraldSoft.copy(alpha = 0.6f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (activeTab) {
                NavTab.HOME -> HomeScreen(
                    vm = vm,
                    onGoToCreate = { activeTab = NavTab.SEND },
                    onGoToTrack = { code ->
                        trackTargetCode = code
                        activeTab = NavTab.TRACK
                    }
                )
                NavTab.SEND -> CreateShipmentScreen(
                    vm = vm,
                    onShipmentCreated = { code ->
                        trackTargetCode = code
                        activeTab = NavTab.TRACK
                    }
                )
                NavTab.TRACK -> TrackShipmentScreen(
                    vm = vm,
                    initialCode = trackTargetCode
                )
                NavTab.ACCOUNT -> AccountAdminScreen(vm = vm)
            }
        }
    }
}

package com.sky.publichelpline.livetracking

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import kotlinx.serialization.Serializable

@Serializable
data object RegisterKey

@Serializable
data class SearchKey(val myPhone: String)

@Serializable
data class MapKey(val myPhone: String, val otherPhone: String)

data class User(
    val name: String = "",
    val phone: String = ""
)


@OptIn(ExperimentalMaterial3Api::class)
@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
@Composable
fun Nav3LiveTrackingApp1() {
    val backStack = remember { mutableStateListOf<Any>(RegisterKey) }

    BackHandler { if (backStack.size > 1) backStack.removeLast() }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Live Tracking") }) }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                entryProvider = entryProvider {

                    entry<RegisterKey> {
                        RegisterScreen {
                            backStack.add(SearchKey(it))
                        }
                    }

                    entry<SearchKey> { key ->
                        SearchUserScreen(key.myPhone) {
                            backStack.add(
                                MapKey(key.myPhone, it.phone)
                            )
                        }
                    }

                    entry<MapKey> { key ->
                        LocationUpdater(key.myPhone)
                        TwoUserTrackingMap(
                            key.myPhone,
                            key.otherPhone
                        )
                    }
                }
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
@Composable
fun Nav3LiveTrackingApp() {
    val backStack = remember { mutableStateListOf<Any>(RegisterKey) }
    var myPhone by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (backStack.size > 1) backStack.removeLast()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Live Tracking") }) }
    ) { padding ->
        Box(Modifier.padding(padding)) {

            myPhone?.let {
                StartMyLocationUpdates(it)
            }

            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                entryProvider = entryProvider {

                    entry<RegisterKey> {
                        RegisterScreen {
                            myPhone = it
                            backStack.add(SearchKey(it))
                        }
                    }

                    entry<SearchKey> { key ->
                        SearchUserScreen(key.myPhone) {
                            backStack.add(
                                MapKey(key.myPhone, it.phone)
                            )
                        }
                    }

                    entry<MapKey> { key ->
                        TwoUserTrackingMap(
                            key.myPhone,
                            key.otherPhone
                        )
                    }
                }
            )
        }
    }
}





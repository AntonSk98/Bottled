package com.ansk98.bottled

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.room.Room
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.data.repository.RoomMonthlyBottleRepository
import com.ansk98.bottled.ui.bottle.OpenBottleScreen
import com.ansk98.bottled.ui.bottle.OpenBottleViewModel
import com.ansk98.bottled.ui.theme.BottledTheme

/** Hosts the local bottle database and the first-launch/open-bottle screen. */
class MainActivity : ComponentActivity() {
    private val viewModel: OpenBottleViewModel by viewModels {
        val database = Room.databaseBuilder(
            applicationContext,
            BottledDatabase::class.java,
            "bottled.db",
        ).build()
        OpenBottleViewModel.Factory(
            RoomMonthlyBottleRepository(database.monthlyBottleDao()),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BottledTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    OpenBottleScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}

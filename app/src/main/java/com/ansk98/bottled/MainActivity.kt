package com.ansk98.bottled

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.room.Room
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.data.repository.RoomCategoryRepository
import com.ansk98.bottled.data.repository.RoomMonthlyBottleRepository
import com.ansk98.bottled.data.repository.RoomTransactionRepository
import com.ansk98.bottled.ui.category.CategoryManagementScreen
import com.ansk98.bottled.ui.category.CategoryManagementViewModel
import com.ansk98.bottled.ui.bottle.OpenBottleScreen
import com.ansk98.bottled.ui.bottle.OpenBottleViewModel
import com.ansk98.bottled.ui.transaction.TransactionManagementViewModel
import com.ansk98.bottled.ui.theme.BottledTheme

/** Hosts local persistence and the bottle/category screens. */
class MainActivity : ComponentActivity() {
    private val database by lazy {
        Room.databaseBuilder(
            applicationContext,
            BottledDatabase::class.java,
            "bottled.db",
        ).addMigrations(BottledDatabase.MIGRATION_1_2, BottledDatabase.MIGRATION_2_3).build()
    }

    private val openBottleViewModel: OpenBottleViewModel by viewModels {
        OpenBottleViewModel.Factory(
            RoomMonthlyBottleRepository(database.monthlyBottleDao()),
        )
    }

    private val categoryManagementViewModel: CategoryManagementViewModel by viewModels {
        CategoryManagementViewModel.Factory(
            RoomCategoryRepository(database.categoryDao()),
        )
    }

    private val transactionManagementViewModel: TransactionManagementViewModel by viewModels {
        TransactionManagementViewModel.Factory(
            RoomTransactionRepository(database.transactionDao()),
            RoomCategoryRepository(database.categoryDao()),
            RoomMonthlyBottleRepository(database.monthlyBottleDao()),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BottledTheme {
                var selectedScreen by rememberSaveable { mutableIntStateOf(0) }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedScreen == 0,
                                onClick = { selectedScreen = 0 },
                                icon = {},
                                label = { Text(stringResource(R.string.navigation_bottle)) },
                            )
                            NavigationBarItem(
                                selected = selectedScreen == 1,
                                onClick = { selectedScreen = 1 },
                                icon = {},
                                label = { Text(stringResource(R.string.navigation_categories)) },
                            )
                        }
                    },
                ) { innerPadding ->
                    val contentModifier = Modifier.padding(innerPadding)
                    if (selectedScreen == 0) {
                        OpenBottleScreen(
                            viewModel = openBottleViewModel,
                            transactionViewModel = transactionManagementViewModel,
                            modifier = contentModifier,
                        )
                    } else {
                        CategoryManagementScreen(
                            viewModel = categoryManagementViewModel,
                            modifier = contentModifier,
                        )
                    }
                }
            }
        }
    }
}

package com.ansk98.bottled

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.viewModels
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.background
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.room.Room
import com.ansk98.bottled.data.local.BottledDatabase
import com.ansk98.bottled.data.repository.RoomCategoryRepository
import com.ansk98.bottled.data.repository.RoomMonthlyBottleRepository
import com.ansk98.bottled.data.repository.RoomTransactionRepository
import com.ansk98.bottled.data.repository.RoomTransactionTemplateRepository
import com.ansk98.bottled.ui.category.CategoryManagementScreen
import com.ansk98.bottled.ui.category.CategoryManagementViewModel
import com.ansk98.bottled.ui.bottle.OpenBottleScreen
import com.ansk98.bottled.ui.bottle.OpenBottleViewModel
import com.ansk98.bottled.ui.BottledIcon
import com.ansk98.bottled.ui.BottledIconType
import com.ansk98.bottled.ui.shelf.ShelfScreen
import com.ansk98.bottled.ui.shelf.ShelfViewModel
import com.ansk98.bottled.ui.transaction.TransactionManagementViewModel
import com.ansk98.bottled.ui.template.TemplateManagementScreen
import com.ansk98.bottled.ui.template.TemplateManagementViewModel
import com.ansk98.bottled.ui.theme.BottledTheme
import com.ansk98.bottled.ui.introduction.BOTTLED_DATABASE_NAME
import com.ansk98.bottled.ui.introduction.IntroductionCompletion
import com.ansk98.bottled.ui.introduction.IntroductionScreen

/** Hosts local persistence and the bottle/category screens. */
class MainActivity : ComponentActivity() {
    private val database by lazy {
        Room.databaseBuilder(
            applicationContext,
            BottledDatabase::class.java,
            BOTTLED_DATABASE_NAME,
        ).addMigrations(
            BottledDatabase.MIGRATION_1_2,
            BottledDatabase.MIGRATION_2_3,
            BottledDatabase.MIGRATION_3_4,
            BottledDatabase.MIGRATION_4_5,
            BottledDatabase.MIGRATION_5_6,
        ).build()
    }

    private val openBottleViewModel: OpenBottleViewModel by viewModels {
        OpenBottleViewModel.Factory(
            RoomMonthlyBottleRepository(database.monthlyBottleDao(), database.transactionDao()),
        )
    }

    private val categoryManagementViewModel: CategoryManagementViewModel by viewModels {
        CategoryManagementViewModel.Factory(
            RoomCategoryRepository(database.categoryDao()),
        )
    }

    private val shelfViewModel: ShelfViewModel by viewModels {
        ShelfViewModel.Factory(
            RoomMonthlyBottleRepository(database.monthlyBottleDao(), database.transactionDao()),
            RoomTransactionRepository(database.transactionDao()),
        )
    }

    private val transactionManagementViewModel: TransactionManagementViewModel by viewModels {
        TransactionManagementViewModel.Factory(
            RoomTransactionRepository(database.transactionDao()),
            RoomCategoryRepository(database.categoryDao()),
            RoomMonthlyBottleRepository(database.monthlyBottleDao(), database.transactionDao()),
            openBottleViewModel.selectedBottleId,
        )
    }

    private val templateManagementViewModel: TemplateManagementViewModel by viewModels {
        TemplateManagementViewModel.Factory(
            RoomTransactionTemplateRepository(database.transactionTemplateDao()),
            RoomCategoryRepository(database.categoryDao()),
            RoomMonthlyBottleRepository(database.monthlyBottleDao(), database.transactionDao()),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent {
            BottledTheme {
                val introductionCompletion = remember { IntroductionCompletion(applicationContext) }
                var showIntroduction by remember { mutableStateOf(introductionCompletion.isRequired()) }
                if (showIntroduction) {
                    IntroductionScreen(
                        onComplete = {
                            introductionCompletion.complete().also { saved ->
                                if (saved) showIntroduction = false
                            }
                        },
                        onExit = { finish() },
                    )
                } else {
                    val locale = LocalConfiguration.current.locales[0]
                    var selectedScreen by rememberSaveable { mutableIntStateOf(0) }
                    var showCategoryManagement by rememberSaveable { mutableStateOf(false) }
                    var showTemplateManagement by rememberSaveable { mutableStateOf(false) }
                    val screenStateHolder = rememberSaveableStateHolder()
                    BackHandler {
                        if (showCategoryManagement || showTemplateManagement || selectedScreen != 0) {
                            showCategoryManagement = false
                            showTemplateManagement = false
                            selectedScreen = 0
                        } else {
                            this@MainActivity.finish()
                        }
                    }
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            Column {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                )
                                NavigationBar(
                                    modifier = Modifier.fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                        .wrapContentWidth(Alignment.CenterHorizontally)
                                        .widthIn(max = 640.dp).fillMaxWidth(),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    tonalElevation = 0.dp,
                                ) {
                                    NavigationBarItem(
                                        selected = selectedScreen == 0,
                                        onClick = {
                                            selectedScreen = 0
                                            showCategoryManagement = false
                                            showTemplateManagement = false
                                        },
                                        icon = {
                                            BottledIcon(
                                                BottledIconType.BOTTLE,
                                                tint = if (selectedScreen == 0) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        },
                                        label = { Text(stringResource(R.string.navigation_bottle)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    )
                                    NavigationBarItem(
                                        selected = selectedScreen == 1,
                                        onClick = {
                                            selectedScreen = 1
                                            showCategoryManagement = false
                                            showTemplateManagement = false
                                        },
                                        icon = {
                                            BottledIcon(
                                                BottledIconType.SHELF,
                                                tint = if (selectedScreen == 1) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        },
                                        label = { Text(stringResource(R.string.navigation_shelf)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        val contentModifier = Modifier.padding(innerPadding)
                        if (showTemplateManagement) {
                            TemplateManagementScreen(
                                viewModel = templateManagementViewModel,
                                modifier = contentModifier.consumeWindowInsets(innerPadding),
                            )
                        } else if (showCategoryManagement) {
                            CategoryManagementScreen(
                                viewModel = categoryManagementViewModel,
                                modifier = contentModifier,
                            )
                        } else if (selectedScreen == 0) {
                            screenStateHolder.SaveableStateProvider("bottle") {
                                OpenBottleScreen(
                                    viewModel = openBottleViewModel,
                                    transactionViewModel = transactionManagementViewModel,
                                    onManageCategories = {
                                        selectedScreen = 0
                                        showCategoryManagement = true
                                    },
                                    onManageTemplates = {
                                        selectedScreen = 0
                                        showTemplateManagement = true
                                    },
                                    modifier = contentModifier,
                                )
                            }
                        } else {
                            ShelfScreen(
                                viewModel = shelfViewModel,
                                locale = locale,
                                onBottleSelected = { bottle ->
                                    openBottleViewModel.selectBottleFromShelf(bottle)
                                    selectedScreen = 0
                                    showCategoryManagement = false
                                },
                                modifier = contentModifier,
                            )
                        }
                    }
                }
            }
        }
    }
}

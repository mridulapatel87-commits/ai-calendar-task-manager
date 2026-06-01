package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AddEventDialog
import com.example.ui.components.AddTaskDialog
import com.example.ui.components.AlarmRingingDialog
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.*
import com.example.ui.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AppViewModel = viewModel()
            val darkThemeOverride by viewModel.darkThemeOverride.collectAsStateWithLifecycle()
            
            // Choose current theme (auto system fallback or manual override)
            val useDarkTheme = when (darkThemeOverride) {
                null -> isSystemInDarkTheme()
                else -> darkThemeOverride == true
            }

            MyApplicationTheme(darkTheme = useDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppShell(viewModel = viewModel, isDarkTheme = useDarkTheme)
                }
            }
        }
    }
}

enum class ProductivityTab(val route: String) {
    DASHBOARD("dashboard"),
    CALENDAR("calendar"),
    TASKS("tasks"),
    AI_ASSISTANT("assistant")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    viewModel: AppViewModel,
    isDarkTheme: Boolean
) {
    var activeTab by remember { mutableStateOf(ProductivityTab.DASHBOARD) }
    
    // Modal Dialogue display triggers
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddEventDialog by remember { mutableStateOf(false) }

    val userEmail = "mridulapatel87@gmail.com" // Personalised email extracted from metadata context

    // Selected Date
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(NeonViolet, NeonFuchsia))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.OfflineBolt,
                                contentDescription = "Logo icon",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Aero",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            letterSpacing = (-0.5).sp
                        )
                    }
                },
                actions = {
                    val angle by animateFloatAsState(
                        targetValue = if (isDarkTheme) 180f else 0f,
                        animationSpec = tween(400), label = "RotationTheme"
                    )

                    IconButton(
                        onClick = { viewModel.toggleTheme() },
                        modifier = Modifier
                            .testTag("theme_toggle_button")
                            .rotate(angle)
                    ) {
                        Crossfade(targetState = isDarkTheme, label = "ThemeIcon") { dark ->
                            if (dark) {
                                Icon(
                                    imageVector = Icons.Default.LightMode,
                                    contentDescription = "Switch to Light Mode",
                                    tint = NeonFuchsia
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.DarkMode,
                                    contentDescription = "Switch to Dark Mode",
                                    tint = NeonViolet
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .testTag("bottom_nav_bar")
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(64.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            ) {
                // Dashboard Tab
                NavigationBarItem(
                    selected = activeTab == ProductivityTab.DASHBOARD,
                    onClick = { activeTab = ProductivityTab.DASHBOARD },
                    label = {
                        Text(
                            text = "Feed",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = if (activeTab == ProductivityTab.DASHBOARD) Icons.Default.Dashboard else Icons.Outlined.Dashboard,
                            contentDescription = "Home"
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NeonViolet,
                        selectedTextColor = NeonViolet,
                        indicatorColor = NeonViolet.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.testTag("nav_tab_dashboard")
                )

                // Calendar Tab
                NavigationBarItem(
                    selected = activeTab == ProductivityTab.CALENDAR,
                    onClick = { activeTab = ProductivityTab.CALENDAR },
                    label = {
                        Text(
                            text = "Timeline",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = if (activeTab == ProductivityTab.CALENDAR) Icons.Default.CalendarMonth else Icons.Outlined.CalendarMonth,
                            contentDescription = "Calendar"
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NeonViolet,
                        selectedTextColor = NeonViolet,
                        indicatorColor = NeonViolet.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.testTag("nav_tab_calendar")
                )

                // Tasks Tab
                NavigationBarItem(
                    selected = activeTab == ProductivityTab.TASKS,
                    onClick = { activeTab = ProductivityTab.TASKS },
                    label = {
                        Text(
                            text = "Quests",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = if (activeTab == ProductivityTab.TASKS) Icons.Default.FormatListBulleted else Icons.Outlined.FormatListBulleted,
                            contentDescription = "Tasks"
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NeonViolet,
                        selectedTextColor = NeonViolet,
                        indicatorColor = NeonViolet.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.testTag("nav_tab_tasks")
                )

                // AI Assistant Tab
                NavigationBarItem(
                    selected = activeTab == ProductivityTab.AI_ASSISTANT,
                    onClick = { activeTab = ProductivityTab.AI_ASSISTANT },
                    label = {
                        Text(
                            text = "Aero AI",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Assistant"
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NeonViolet,
                        selectedTextColor = NeonViolet,
                        indicatorColor = NeonViolet.copy(alpha = 0.1f)
                    ),
                    modifier = Modifier.testTag("nav_tab_assistant")
                )
            }
        },
        floatingActionButton = {
            // Intently morph the FAB action and appearance dynamically
            // Under Calendar screen, FAB schedules calendar hours, otherwise it creates tasks/quests
            val isCalendar = activeTab == ProductivityTab.CALENDAR

            FloatingActionButton(
                onClick = {
                    if (isCalendar) {
                        showAddEventDialog = true
                    } else {
                        showAddTaskDialog = true
                    }
                },
                shape = CircleShape,
                containerColor = Color.Transparent,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .size(56.dp)
                    .shadow(elevation = 12.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(NeonViolet, NeonFuchsia)
                        )
                    )
                    .testTag(if (isCalendar) "add_event_fab" else "add_task_fab")
            ) {
                Crossfade(targetState = isCalendar, label = "FabIcon") { isCal ->
                    Icon(
                        imageVector = if (isCal) Icons.Default.Event else Icons.Default.Add,
                        contentDescription = "Create Item",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        // Slide / fade screen content presentation
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = activeTab,
                animationSpec = tween(250), label = "ScreenTransition"
            ) { tab ->
                when (tab) {
                    ProductivityTab.DASHBOARD -> DashboardScreen(
                        viewModel = viewModel,
                        userEmail = userEmail,
                        onAddTaskClick = { showAddTaskDialog = true },
                        onAddEventClick = { showAddEventDialog = true }
                    )
                    ProductivityTab.CALENDAR -> CalendarScreen(
                        viewModel = viewModel,
                        onAddEventClick = { showAddEventDialog = true }
                    )
                    ProductivityTab.TASKS -> TasksScreen(
                        viewModel = viewModel
                    )
                    ProductivityTab.AI_ASSISTANT -> AssistantScreen(
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    // Modal Dialog implementations
    if (showAddTaskDialog) {
        AddTaskDialog(
            selectedDate = selectedDate,
            onDismiss = { showAddTaskDialog = false },
            onSave = { title, desc, priority, category, isRecurring, recurrence, colorHex, notes, attachments ->
                viewModel.addTask(title, desc, selectedDate, priority, category, isRecurring, recurrence, colorHex, notes, attachments)
                showAddTaskDialog = false
            }
        )
    }

    if (showAddEventDialog) {
        AddEventDialog(
            selectedDate = selectedDate,
            onDismiss = { showAddEventDialog = false },
            onSave = { title, desc, startTime, endTime, colorHex ->
                viewModel.addEvent(title, desc, selectedDate, startTime, endTime, colorHex)
                showAddEventDialog = false
            }
        )
    }

    // Full-screen Intelligent Alarm Alert Tone & Ringing Overlay
    val ringingAlarm by viewModel.ringingAlarm.collectAsStateWithLifecycle()
    if (ringingAlarm != null) {
        AlarmRingingDialog(
            alarm = ringingAlarm!!,
            onDismiss = { viewModel.dismissAlarm() }
        )
    }
}

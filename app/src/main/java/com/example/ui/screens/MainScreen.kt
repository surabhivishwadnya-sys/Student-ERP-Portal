package com.example.ui.screens

import android.annotation.SuppressLint
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.Student
import com.example.data.TimetableEntry
import com.example.data.EventPoster
import coil.compose.AsyncImage
import com.example.utils.PdfExporter
import java.io.File


import com.example.viewmodel.MainTab
import com.example.viewmodel.SubjectRecord
import com.example.ui.theme.SdmBackground
import com.example.ui.theme.SdmPrimary
import com.example.ui.theme.SdmSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    student: Student,
    timetableList: List<TimetableEntry>,
    eventPosters: List<EventPoster>,
    subjectRecords: List<SubjectRecord>,

    currentTab: MainTab,
    isLoading: Boolean,
    isOffline: Boolean,
    syncFailed: Boolean,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onTabSelected: (MainTab) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayDate = remember {
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date())
    }

    // Dynamic timer for Real-time Display
    var currentTime by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date())
            delay(1000)
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showDownloadOptions by remember { mutableStateOf(false) }
    var generatedPdfFile by remember { mutableStateOf<File?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(310.dp)
            ) {
                // Drawer Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(SdmPrimary, SdmSecondary)
                            )
                        )
                        .padding(vertical = 28.dp, horizontal = 20.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = student.name.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Black
                                )
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = student.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                            Text(
                                text = student.usn,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = "Sem ${student.semester} • ${student.branch}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White.copy(alpha = 0.7f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val corePortals = listOf(
                        Triple(MainTab.Dashboard, "Dashboard", Icons.Default.Home),
                        Triple(MainTab.Attendance, "Attendance", Icons.Default.BarChart),
                        Triple(MainTab.CieMarks, "CIE Marks", Icons.Default.Assignment),
                        Triple(MainTab.SemesterResults, "Semester Results", Icons.Default.School),
                        Triple(MainTab.Timetable, "Class Timetable", Icons.Default.CalendarToday)
                    )

                    val actionPortals = listOf(
                        Triple(MainTab.Profile, "Student Profile", Icons.Default.Person),
                        Triple(MainTab.Search, "Search Portal", Icons.Default.Search),
                        Triple(MainTab.Notifications, "Notifications", Icons.Default.Notifications)
                    )

                    val preferencePortals = listOf(
                        Triple(MainTab.Settings, "Settings & About", Icons.Default.Settings)
                    )

                    item {
                        Text(
                            text = "ACADEMICS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.Gray,
                                fontWeight = FontWeight.Black
                            ),
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp)
                        )
                    }

                    items(corePortals) { (tab, label, icon) ->
                        DrawerItemRow(
                            isSelected = currentTab == tab,
                            label = label,
                            icon = icon,
                            onClick = {
                                onTabSelected(tab)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Text(
                            text = "PORTALS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.Gray,
                                fontWeight = FontWeight.Black
                            ),
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp)
                        )
                    }

                    items(actionPortals) { (tab, label, icon) ->
                        DrawerItemRow(
                            isSelected = currentTab == tab,
                            label = label,
                            icon = icon,
                            onClick = {
                                onTabSelected(tab)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    item {
                        DrawerItemRow(
                            isSelected = showDownloadOptions,
                            label = "Download Reports",
                            icon = Icons.Default.Download,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showDownloadOptions = true
                            }
                        )
                    }

                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Text(
                            text = "PREFERENCES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.Gray,
                                fontWeight = FontWeight.Black
                            ),
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp)
                        )
                    }

                    items(preferencePortals) { (tab, label, icon) ->
                        DrawerItemRow(
                            isSelected = currentTab == tab,
                            label = label,
                            icon = icon,
                            onClick = {
                                onTabSelected(tab)
                                scope.launch { drawerState.close() }
                            }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    scope.launch { drawerState.close() }
                                    onLogout()
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = "Logout",
                                tint = SdmSecondary
                            )
                            Text(
                                text = "Sign Out",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = SdmSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("menu_drawer_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open Drawer Menu",
                                tint = SdmPrimary
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_sdmcet_logo),
                                contentDescription = "SDMCET Logo",
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("college_logo_app_bar"),
                                contentScale = ContentScale.Fit
                            )
                            Text(
                                text = "SDMCET",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = SdmPrimary,
                                    letterSpacing = 0.5.sp
                                )
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("refresh_action_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sync Data",
                                tint = SdmPrimary
                            )
                        }
                        IconButton(
                            onClick = { showDownloadOptions = true },
                            modifier = Modifier.testTag("download_action_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = "Download Documents",
                                tint = SdmPrimary
                            )
                        }
                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier.testTag("logout_action_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = "Logout",
                                tint = SdmSecondary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White,
                        titleContentColor = SdmPrimary
                    ),
                    modifier = Modifier.shadow(2.dp)
                )
            },
            bottomBar = {
                // Material Design 3 Bottom Navigation Bar with 24dp Rounded Top Corners
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .testTag("bottom_navigation_bar"),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = Color.White,
                    tonalElevation = 8.dp
                ) {
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 0.dp,
                        modifier = Modifier.height(80.dp)
                    ) {
                        val items = listOf(
                            NavigationItemData(MainTab.Dashboard, "Dashboard", Icons.Default.Home, "tab_dashboard"),
                            NavigationItemData(MainTab.Attendance, "Attendance", Icons.Default.BarChart, "tab_attendance"),
                            NavigationItemData(MainTab.CieMarks, "CIE Marks", Icons.Default.Assignment, "tab_cie"),
                            NavigationItemData(MainTab.Timetable, "Timetable", Icons.Default.CalendarToday, "tab_timetable"),
                            NavigationItemData(MainTab.SemesterResults, "Results", Icons.Default.School, "tab_results")
                        )

                        items.forEach { item ->
                            val isSelected = currentTab == item.tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { onTabSelected(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 9.5.sp
                                        )
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color(0xFF8B1E2D), // Text color remains White on active or SdmSecondary
                                    indicatorColor = Color(0xFF8B1E2D), // Selected Pill Background as requested
                                    unselectedIconColor = Color(0xFF1E3A8A), // Unselected icon color as requested
                                    unselectedTextColor = Color(0xFF6B7280)  // Unselected text color as requested
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            },
            modifier = modifier
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .background(SdmBackground)
            ) {
                // Offline/Synchronisation Notification Banner
                if (isOffline) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF59E0B))
                            .padding(vertical = 4.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WifiOff,
                                contentDescription = "Offline Mode",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Offline Mode • Displaying locally cached data",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                if (syncFailed) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEE2E2)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Unable to load latest data. Check internet connection.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color(0xFF991B1B),
                                    fontWeight = FontWeight.Bold
                                ),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B1E2D)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Retry Sync", color = Color.White)
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (isLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = SdmPrimary)
                        }
                    } else {
                        Crossfade(
                            targetState = currentTab,
                            label = "MainTabCrossfade"
                        ) { tab ->
                            when (tab) {
                                MainTab.Dashboard -> DashboardView(
                                    student = student,
                                    todayDate = todayDate,
                                    timeTicker = currentTime,
                                    onNavigateToTab = onTabSelected,
                                    subjectRecords = subjectRecords,
                                    eventPosters = eventPosters
                                )
                                MainTab.Attendance -> AttendanceView(
                                    student = student,
                                    subjectRecords = subjectRecords
                                )
                                MainTab.CieMarks -> CieMarksView(
                                    student = student,
                                    subjectRecords = subjectRecords
                                )
                                MainTab.Timetable -> TimetableView(
                                    timetableList = timetableList
                                )
                                MainTab.SemesterResults -> SemesterResultsView(
                                    student = student
                                )
                                MainTab.Profile -> StudentProfileView(
                                    student = student
                                )
                                MainTab.Search -> SearchPortalView(
                                    student = student,
                                    timetableList = timetableList,
                                    subjectRecords = subjectRecords
                                )
                                MainTab.Settings -> SettingsView(
                                    isDarkMode = isDarkMode,
                                    onToggleDarkMode = onToggleDarkMode
                                )
                                MainTab.Notifications -> NotificationsView(
                                    student = student,
                                    subjectRecords = subjectRecords,
                                    eventPosters = eventPosters
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Download Options Dialog
    if (showDownloadOptions) {
        Dialog(onDismissRequest = { showDownloadOptions = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .testTag("download_options_dialog"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = SdmPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "Download Reports",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = SdmSecondary
                                )
                            )
                        }
                        IconButton(onClick = { showDownloadOptions = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.Gray
                            )
                        }
                    }

                    Text(
                        text = "Select an academic report to generate a professional PDF document saved to your device Downloads folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )

                    // List of options
                    val options = listOf(
                        DownloadOption("cie", "CIE Report", "Subject-wise Internal Assessment Marks", Icons.Default.Assignment),
                        DownloadOption("attendance", "Attendance Report", "Subject-wise Attendance", Icons.Default.AssignmentTurnedIn),
                        DownloadOption("results", "Semester Results", "Subject-wise Results with Grades, Credits, SGPA & CGPA", Icons.Default.EmojiEvents),
                        DownloadOption("timetable", "Timetable", "Weekly Class Timetable", Icons.Default.DateRange),
                        DownloadOption("profile", "Student Profile", "Student Personal Information", Icons.Default.AccountCircle),
                        DownloadOption("complete", "Complete Academic Report", "Includes all the above sections in a single PDF", Icons.Default.Description)
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.heightIn(max = 380.dp)
                    ) {
                        items(options) { opt ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showDownloadOptions = false
                                        val file = PdfExporter.generatePdf(context, student, timetableList, opt.id)
                                        if (file != null) {
                                            generatedPdfFile = file
                                            showSuccessDialog = true
                                        }
                                    }
                                    .testTag("download_option_${opt.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(SdmPrimary.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = opt.icon,
                                            contentDescription = null,
                                            tint = SdmPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = opt.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = SdmSecondary
                                            )
                                        )
                                        Text(
                                            text = opt.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.LightGray,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Success Dialog
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text(
                    text = "PDF Downloaded Successfully",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "The academic report has been successfully generated and saved to your device's Downloads folder.\n\nFile Name: ${generatedPdfFile?.name}",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            generatedPdfFile?.let { file ->
                                PdfExporter.openPdf(context, file)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("open_pdf_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SdmPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open")
                    }

                    OutlinedButton(
                        onClick = {
                            generatedPdfFile?.let { file ->
                                PdfExporter.sharePdf(context, file)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("share_pdf_button"),
                        border = BorderStroke(1.dp, SdmPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SdmPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSuccessDialog = false },
                    modifier = Modifier.fillMaxWidth().testTag("close_success_button")
                ) {
                    Text("Close", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White
        )
    }
}

data class DownloadOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

data class NavigationItemData(
    val tab: MainTab,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

// ---------------------------------------------------------------------------------
// 1. DASHBOARD VIEW (With visual richness, Quick actions & Alerts)
// ---------------------------------------------------------------------------------
@Composable
fun DashboardView(
    student: Student,
    todayDate: String,
    timeTicker: String,
    onNavigateToTab: (MainTab) -> Unit,
    subjectRecords: List<SubjectRecord>,
    eventPosters: List<EventPoster>
) {
    var selectedPosterForFullScreen by remember { mutableStateOf<EventPoster?>(null) }

    // Full Screen Poster Dialog
    selectedPosterForFullScreen?.let { poster ->
        Dialog(
            onDismissRequest = { selectedPosterForFullScreen = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { selectedPosterForFullScreen = null }
                    .background(Color.Black.copy(alpha = 0.95f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        IconButton(
                            onClick = { selectedPosterForFullScreen = null },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.White
                            )
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .aspectRatio(4f / 6f)
                            .clip(RoundedCornerShape(16.dp)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        AsyncImage(
                            model = poster.imageUrl,
                            contentDescription = poster.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = poster.name,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = poster.date,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.8f)
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_view_list"),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Welcome Card with Premium Gradient & Wave details
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_welcome_card"),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(SdmPrimary, Color(0xFF1E40AF), Color(0xFF0F172A))
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Welcome back,",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                )
                                Text(
                                    text = student.name,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            // Initials Avatar
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = student.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                        }

                        // Vertical Information Split - Show one by one below student name
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "USN ID:",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                )
                                Text(
                                    text = student.usn,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 1.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Semester:",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                )
                                Text(
                                    text = "Sem ${student.semester}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 1.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Branch:",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                )
                                Text(
                                    text = "ECE",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false).padding(start = 16.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                        }

                        // Day and Time Ticker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = todayDate,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = timeTicker,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = SdmSecondary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    }
                }
            }
        }

        // Quick Overview Academic Stats Card Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Attendance Card Clickable
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(MainTab.Attendance) }
                        .testTag("dashboard_att_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = "Attendance",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Attendance",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                        )
                        Text(
                            text = student.attendance,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = SdmPrimary
                            )
                        )
                        Text(
                            text = "Overall Presence",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray)
                        )
                    }
                }

                // CIE Average Card
                val avgCie = subjectRecords.map { it.cie }.average()
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigateToTab(MainTab.CieMarks) }
                        .testTag("dashboard_cie_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "CIE Marks",
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Average CIE",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                        )
                        Text(
                            text = String.format("%.1f/50", avgCie),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = SdmPrimary
                            )
                        )
                        Text(
                            text = "Coursework Marks",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray)
                        )
                    }
                }
            }
        }

        // Quick Navigation Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Quick Portals",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = SdmPrimary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf(
                        Triple("Timetable", Icons.Default.CalendarToday, MainTab.Timetable),
                        Triple("Semester Results", Icons.Default.School, MainTab.SemesterResults)
                    ).forEach { (label, icon, tab) ->
                        Button(
                            onClick = { onNavigateToTab(tab) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SdmPrimary),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(16.dp))
                                Text(text = label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }

        // Academic Announcements & Bulletin Board
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("announcements_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = "Announcements",
                                tint = SdmSecondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "College Notice Board",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SdmPrimary
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFFEF3C7), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "LATEST",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFFD97706),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    val allNotices = eventPosters.map { poster ->
                        "${poster.name} - Scheduled on ${poster.date}."
                    }

                    if (allNotices.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(Color.Gray, CircleShape)
                            )
                            Text(
                                text = "No active notices on the notice board.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color.Gray,
                                    lineHeight = 18.sp
                                )
                            )
                        }
                    } else {
                        allNotices.forEachIndexed { idx, notice ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .size(6.dp)
                                        .background(SdmSecondary, CircleShape)
                                )
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.DarkGray,
                                        lineHeight = 18.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------
// 2. ATTENDANCE TRACKER (With circular gauges and shortage alert warning card)
// ---------------------------------------------------------------------------------
@Composable
fun AttendanceView(
    student: Student,
    subjectRecords: List<SubjectRecord>
) {
    val overallPercent = student.attendance.replace("%", "").trim().toIntOrNull() ?: 85
    val isLowAttendance = overallPercent < 75

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("attendance_view_list"),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Attendance Overview Gauge Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("attendance_overview_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = "Overall Attendance Summary",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = SdmPrimary
                        )
                    )

                    // Beautiful Large Circular Progress Gauge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(140.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = overallPercent / 100f,
                            modifier = Modifier.size(140.dp),
                            color = if (isLowAttendance) Color(0xFFEF4444) else Color(0xFF10B981),
                            strokeWidth = 12.dp,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${overallPercent}%",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isLowAttendance) Color(0xFFEF4444) else Color(0xFF10B981)
                                )
                            )
                            Text(
                                text = if (isLowAttendance) "SHORTAGE" else "ELIGIBLE",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isLowAttendance) Color(0xFFEF4444) else Color(0xFF10B981)
                                )
                            )
                        }
                    }

                    // Warning / Eligibility Status Card (displaying shortage subjects)
                    val shortageSubjects = subjectRecords.filter { it.attendance < 75 }
                    if (shortageSubjects.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Warning",
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Attendance Shortage in ${shortageSubjects.size} Subject${if (shortageSubjects.size > 1) "s" else ""}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color(0xFF991B1B),
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                shortageSubjects.forEach { sub ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sub.name,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = Color(0xFF7F1D1D),
                                                fontWeight = FontWeight.Medium
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${sub.attendance}%",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = Color(0xFFEF4444),
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                            border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Eligible",
                                    tint = Color(0xFF10B981)
                                )
                                Text(
                                    text = "Excellent! Your attendance satisfies the academic criteria (>75%) required for SDMCET examinations.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color(0xFF065F46),
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 16.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Title
        item {
            Text(
                text = "Course-Wise Presence (6 Subjects)",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = SdmPrimary
                ),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Subject cards
        items(subjectRecords) { record ->
            val ruleColor = if (record.attendance >= 75) {
                Color(0xFF10B981) // Green
            } else {
                Color(0xFFEF4444) // Red
            }

            val ruleStatus = if (record.attendance >= 75) {
                "Satisfactory"
            } else {
                "Shortage Alert"
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("attendance_item_${record.code}"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SdmPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                              )
                            Text(
                                text = "Code: ${record.code}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(ruleColor.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${record.attendance}%",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = ruleColor,
                                    fontWeight = FontWeight.Black
                                )
                            )
                        }
                    }

                    // Dynamic Progress Bar reflecting status color
                    LinearProgressIndicator(
                        progress = record.attendance / 100f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = ruleColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (record.attendance >= 75) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = ruleStatus,
                                tint = ruleColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Status: $ruleStatus",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = ruleColor
                                )
                            )
                        }

                        Text(
                            text = "Lec: ${((45 * record.attendance) / 100)} / 45 Hrs",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------
// 3. CIE MARKS CALCULATOR & PERFORMANCE DISPLAY
// ---------------------------------------------------------------------------------
@Composable
fun CieMarksView(
    student: Student,
    subjectRecords: List<SubjectRecord>
) {
    val averageCie = subjectRecords.map { it.cie }.average()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cie_marks_view_list"),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Average CIE Progress Tracker
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cie_overview_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Row(
                    modifier = Modifier.padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(90.dp)
                            .background(SdmPrimary.copy(alpha = 0.08f), CircleShape)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format("%.1f", averageCie),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    color = SdmPrimary
                                )
                            )
                            Text(
                                text = "/ 50",
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Average Continuous Internal Evaluation (CIE)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = SdmPrimary
                            )
                        )
                        Text(
                            text = "Based on Best 2 IA tests + Classroom CTA marks",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray)
                        )
                        
                        val statusText = when {
                            averageCie >= 40 -> "EXCELLENT"
                            averageCie >= 20 -> "SATISFACTORY"
                            else -> "NEEDS ACCELERATED EFFORT"
                        }
                        val statusColor = when {
                            averageCie >= 40 -> Color(0xFF10B981)
                            averageCie >= 20 -> Color(0xFFF59E0B)
                            else -> Color(0xFFEF4444)
                        }

                        Box(
                            modifier = Modifier
                                .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = statusColor,
                                    fontWeight = FontWeight.Black
                                )
                            )
                        }
                    }
                }
            }
        }

        // Section Title
        item {
            Text(
                text = "Subject-Wise Academic Performance (6 Subjects)",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = SdmPrimary
                ),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Subject Cards with dynamic IA highlighting
        items(subjectRecords) { record ->
            val iaScores = listOf(
                "IA1" to record.ia1,
                "IA2" to record.ia2,
                "IA3" to record.ia3
            )

            // Determine the indices of the best 2 IA scores (excluding Absents which are -1)
            val indexedScores = listOf(0 to record.ia1, 1 to record.ia2, 2 to record.ia3)
            val sortedByScore = indexedScores.sortedByDescending { it.second }
            val bestTwoIndices = sortedByScore.take(2).map { it.first }.toSet()

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cie_item_${record.code}"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Title and CIE total score
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SdmPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Code: ${record.code}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray
                                )
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${record.cie} / 50",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = if (record.cie < 25) Color(0xFFEF4444) else SdmPrimary
                                )
                            )
                            Text(
                                text = "CIE TOTAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    // Individual Component Marks display side-by-side
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        iaScores.forEachIndexed { index, (label, score) ->
                            val isSelected = index in bestTwoIndices
                            val bgColor = if (isSelected) {
                                if (score == -1) Color(0xFFFEE2E2) else Color(0xFFD1FAE5) // Beautiful light green box for selected
                            } else {
                                if (score == -1) Color(0xFFFEE2E2).copy(alpha = 0.4f) else Color(0xFFF3F4F6).copy(alpha = 0.4f) // Low opacity box
                            }
                            
                            val txtColor = if (isSelected) {
                                if (score == -1) Color(0xFFEF4444) else Color(0xFF065F46) // Dark green text
                            } else {
                                if (score == -1) Color(0xFFEF4444).copy(alpha = 0.4f) else Color.DarkGray.copy(alpha = 0.4f) // Low opacity text
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(bgColor, RoundedCornerShape(12.dp))
                                    .border(1.dp, txtColor.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = txtColor.copy(alpha = 0.8f),
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = if (score == -1) "AB" else "$score",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = txtColor,
                                            fontWeight = FontWeight.Black
                                        )
                                    )
                                }
                            }
                        }

                        // Classroom CTA Mark Component Box (White background, Black text)
                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .background(Color.White, RoundedCornerShape(12.dp))
                                .border(1.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "CTA",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "${record.cta}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = Color.Black,
                                        fontWeight = FontWeight.Black
                                    )
                                )
                            }
                        }
                    }

                    // Best of Two and Grade projection metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Best 2 IA: ${record.bestTwoIa}/40",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                        )

                        val gradeProj = when {
                            record.cie >= 45 -> "O (Outstanding)"
                            record.cie >= 40 -> "A (Excellent)"
                            record.cie >= 35 -> "B (Very Good)"
                            record.cie >= 30 -> "C (Good)"
                            record.cie >= 20 -> "Eligible"
                            else -> "Ineligible (<20)"
                        }
                        Text(
                            text = "Grade: $gradeProj",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Black,
                                color = if (record.cie < 20) Color(0xFFEF4444) else SdmPrimary
                            )
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------
// 4. TIMETABLE VIEW (Professional Scheduler with dynamic time highlights)
// ---------------------------------------------------------------------------------
@Composable
fun TimetableView(
    timetableList: List<TimetableEntry>
) {
    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    
    // Automatically match today's day
    val todayDay = remember {
        val d = SimpleDateFormat("EEEE", Locale.getDefault()).format(Date())
        if (days.contains(d)) d else "Monday"
    }

    val actualDayOfWeek = remember {
        SimpleDateFormat("EEEE", Locale.getDefault()).format(Date())
    }

    var liveDateTime by remember {
        mutableStateOf(SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault()).format(Date()))
    }

    LaunchedEffect(Unit) {
        while (true) {
            liveDateTime = SimpleDateFormat("dd MMMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
            delay(1000)
        }
    }

    var selectedDay by remember { mutableStateOf(todayDay) }
    var selectedLectureForDialog by remember { mutableStateOf<TimetableEntry?>(null) }

    // Dynamic timer ticker to re-evaluate lecture progress highlights automatically every 30 seconds
    var timeTrigger by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30000)
            timeTrigger++
        }
    }

    // Modal dialog showing fully styled complete details of the selected lecture
    selectedLectureForDialog?.let { lecture ->
        Dialog(onDismissRequest = { selectedLectureForDialog = null }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lecture Details",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = SdmPrimary
                            )
                        )
                        IconButton(onClick = { selectedLectureForDialog = null }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DetailRow(icon = Icons.Default.Book, label = "Subject", value = lecture.subject)
                        DetailRow(icon = Icons.Default.Numbers, label = "Subject Code", value = lecture.subjectCode)
                        DetailRow(icon = Icons.Default.Person, label = "Faculty Member", value = lecture.faculty)
                        DetailRow(icon = Icons.Default.Mail, label = "Faculty Email", value = lecture.facultyEmail)
                        DetailRow(icon = Icons.Default.CreditCard, label = "Course Credits", value = "${lecture.credits} Credits")
                        DetailRow(icon = Icons.Default.MeetingRoom, label = "Classroom Room", value = lecture.room)
                        DetailRow(icon = Icons.Default.MeetingRoom, label = "Faculty Cabin No.", value = lecture.cabinNumber)
                        DetailRow(icon = Icons.Default.Timer, label = "Lecture Timing", value = "${lecture.time} (${lecture.lectureType})")
                    }

                    Button(
                        onClick = { selectedLectureForDialog = null },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SdmPrimary)
                    ) {
                        Text("Dismiss", color = Color.White)
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Live Date & Time header banner at the top
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(SdmPrimary.copy(alpha = 0.08f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Today, contentDescription = "Schedule", tint = SdmPrimary)
                }
                Column {
                    Text(
                        text = "Today is $actualDayOfWeek",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = SdmPrimary
                        )
                    )
                    Text(
                        text = liveDateTime,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        // Vertical Days Timetable grouped by day with no horizontal scrolling
        if (timetableList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EventNote,
                        contentDescription = "No Data",
                        tint = SdmPrimary.copy(alpha = 0.3f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Timetable Data Found",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = SdmPrimary
                        )
                    )
                    Text(
                        text = "Your academic timetable is currently empty or loading. Please make sure the sheet contains correct data and try again.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("timetable_lectures_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                days.forEach { dayName ->
                    // Day Header Card
                    item(key = "day_card_header_$dayName") {
                        val lecturesForDay = timetableList.filter { it.day.equals(dayName, ignoreCase = true) }
                        val isSelected = selectedDay.equals(dayName, ignoreCase = true)
                        
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    selectedDay = if (isSelected) "" else dayName 
                                }
                                .testTag("day_card_$dayName"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) SdmPrimary else Color.White
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
                            border = if (isSelected) null else BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(
                                                if (isSelected) Color.White.copy(alpha = 0.2f) else SdmPrimary.copy(alpha = 0.08f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                color = if (isSelected) Color.White else SdmPrimary
                                            )
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = dayName.uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Black,
                                                color = if (isSelected) Color.White else SdmPrimary
                                            )
                                        )
                                        if (dayName.equals(actualDayOfWeek, ignoreCase = true)) {
                                            Text(
                                                text = "TODAY",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else SdmSecondary,
                                                    fontWeight = FontWeight.Black
                                                )
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (isSelected) Color.White.copy(alpha = 0.2f) else SdmPrimary.copy(alpha = 0.08f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (dayName.equals("Sunday", ignoreCase = true)) "Holiday" else "${lecturesForDay.size} Lecs",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (isSelected) Color.White else SdmPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Expand",
                                        tint = if (isSelected) Color.White else Color.Gray
                                    )
                                }
                            }
                        }
                    }

                    // If expanded, show lectures or Sunday Holiday card
                    if (selectedDay.equals(dayName, ignoreCase = true)) {
                        if (dayName.equals("Sunday", ignoreCase = true)) {
                            item(key = "sunday_holiday_section") {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .background(Color.White, RoundedCornerShape(20.dp))
                                        .border(1.dp, Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                                        .padding(24.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .background(Color(0xFFFEF3C7), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "🎉",
                                            style = MaterialTheme.typography.headlineLarge
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Happy Sunday!",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Black,
                                            color = SdmPrimary
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Holiday! Enjoy!",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SdmSecondary
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "No academic lectures are scheduled for today. Rejuvenate, relax, and prepare for the upcoming week ahead!",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color.Gray,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 16.sp
                                        )
                                    )
                                }
                            }
                        } else {
                            val lecturesForDay = timetableList.filter { it.day.equals(dayName, ignoreCase = true) }
                            if (lecturesForDay.isEmpty()) {
                                item(key = "empty_lectures_info_$dayName") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No lectures scheduled for $dayName",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = Color.Gray,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            } else {
                                items(lecturesForDay, key = { "${it.day}_${it.subject}_${it.time}" }) { lecture ->
                                    val isTodaySelected = dayName.equals(actualDayOfWeek, ignoreCase = true)
                                    val status = getLectureStatus(lecture.time, isTodaySelected, timeTrigger)

                                    val border = when (status) {
                                        LectureStatus.Current -> BorderStroke(2.dp, Color(0xFF10B981))
                                        LectureStatus.Upcoming -> BorderStroke(1.5.dp, Color(0xFF3B82F6))
                                        else -> null
                                    }

                                    val alpha = if (status == LectureStatus.Completed) 0.55f else 1.0f
                                    val cardBg = if (status == LectureStatus.Current) Color(0xFFF0FDF4) else Color.White

                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .alpha(alpha)
                                            .clickable { selectedLectureForDialog = lecture }
                                            .testTag("lecture_card_${lecture.subject}"),
                                        shape = RoundedCornerShape(20.dp),
                                        colors = CardDefaults.cardColors(containerColor = cardBg),
                                        border = border,
                                        elevation = CardDefaults.cardElevation(defaultElevation = if (status == LectureStatus.Current) 4.dp else 1.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(18.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 95.dp, height = 56.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (status == LectureStatus.Current) Color(0xFFD1FAE5)
                                                        else SdmPrimary.copy(alpha = 0.06f)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    val times = lecture.time.split("-")
                                                    Text(
                                                        text = times.getOrNull(0)?.trim() ?: lecture.time,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = if (status == LectureStatus.Current) Color(0xFF065F46) else SdmPrimary,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 10.sp
                                                        )
                                                    )
                                                    Text(
                                                        text = "to",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = Color.Gray,
                                                            fontSize = 8.sp
                                                        )
                                                    )
                                                    Text(
                                                        text = times.getOrNull(1)?.trim() ?: "",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = if (status == LectureStatus.Current) Color(0xFF065F46) else SdmPrimary,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 10.sp
                                                        )
                                                    )
                                                }
                                            }

                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = lecture.subject,
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = SdmPrimary
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .background(
                                                                color = if (lecture.lectureType.contains("Lab", true)) Color(0xFFFAF5FF) else Color(0xFFEFF6FF),
                                                                shape = RoundedCornerShape(6.dp)
                                                            )
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = if (lecture.lectureType.contains("Lab", true)) "LAB" else "THEORY",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                color = if (lecture.lectureType.contains("Lab", true)) Color(0xFF8B5CF6) else Color(0xFF2563EB),
                                                                fontWeight = FontWeight.Black,
                                                                fontSize = 8.sp
                                                            )
                                                        )
                                                    }
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Place,
                                                            contentDescription = "Room",
                                                            tint = SdmSecondary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = lecture.room,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                color = SdmSecondary,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        )
                                                    }

                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Person,
                                                            contentDescription = "Faculty",
                                                            tint = Color.Gray,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = lecture.faculty,
                                                            style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class LectureStatus {
    Completed,
    Current,
    Upcoming
}

private fun getLectureStatus(timeRange: String, isToday: Boolean, trigger: Int): LectureStatus {
    if (!isToday) return LectureStatus.Upcoming
    try {
        val parts = timeRange.split("-")
        if (parts.size < 2) return LectureStatus.Upcoming

        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val nowStr = sdf.format(Date())
        val nowTime = sdf.parse(nowStr)

        val startTime = sdf.parse(parts[0].trim())
        val endTime = sdf.parse(parts[1].trim())

        if (nowTime != null && startTime != null && endTime != null) {
            return when {
                nowTime.before(startTime) -> LectureStatus.Upcoming
                nowTime.after(endTime) -> LectureStatus.Completed
                else -> LectureStatus.Current
            }
        }
    } catch (e: Exception) {
        // Fallback
    }
    return LectureStatus.Upcoming
}

@Composable
fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = SdmPrimary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray, fontWeight = FontWeight.Bold))
            Text(text = value, style = MaterialTheme.typography.bodyMedium.copy(color = SdmPrimary, fontWeight = FontWeight.Bold))
        }
    }
}

// ---------------------------------------------------------------------------------
// 5. SEMESTER RESULTS & GRADUATION PROGRESSION VIEW
// ---------------------------------------------------------------------------------
data class SemesterResultRecord(
    val name: String,
    val code: String,
    val credits: Int,
    val cie: Int,
    val see: Int,
    val overrideTotal: Double? = null,
    val overrideGrade: String? = null,
    val overrideGradePoint: Double? = null
) {
    val isEligible: Boolean get() = cie >= 20
    val convertedSee: Int get() = if (isEligible) (see * 0.5f).toInt() else 0
    val total: Int get() = overrideTotal?.toInt() ?: if (isEligible) cie + convertedSee else 0
    val grade: String get() {
        if (!overrideGrade.isNullOrBlank()) return overrideGrade
        if (!isEligible) return "NE"
        return when (total) {
            in 90..100 -> "O"
            in 80..89 -> "A+"
            in 70..79 -> "A"
            in 60..69 -> "B+"
            in 50..59 -> "B"
            in 40..49 -> "C"
            else -> "F"
        }
    }
    val gradePoint: Int get() {
        if (overrideGradePoint != null && overrideGradePoint >= 0.0) return overrideGradePoint.toInt()
        if (!isEligible) return 0
        return when (total) {
            in 90..100 -> 10
            in 80..89 -> 9
            in 70..79 -> 8
            in 60..69 -> 7
            in 50..59 -> 6
            in 40..49 -> 5
            else -> 0
        }
    }
    val creditPoints: Int get() = gradePoint * credits
    val resultStatus: String get() {
        if (grade == "NE" || grade == "NOT ELIGIBLE") return "NOT ELIGIBLE"
        return if (gradePoint >= 5) "PASS" else "FAIL"
    }
}

private fun getSemesterResultsForStudent(student: Student): List<SemesterResultRecord> {
    return student.subjectMarks.map { sub ->
        SemesterResultRecord(
            name = sub.subjectName,
            code = sub.subjectCode,
            credits = sub.credits,
            cie = sub.cieTotal,
            see = sub.see,
            overrideTotal = sub.total,
            overrideGrade = sub.grade,
            overrideGradePoint = sub.gp
        )
    }
}

@Composable
fun SemesterResultsView(student: Student) {
    val results = remember(student) { getSemesterResultsForStudent(student) }
    var showSgpaHistoryDialog by remember { mutableStateOf(false) }

    // Summary calculation
    val totalCredits = results.sumOf { it.credits }.coerceAtLeast(1)
    val creditsEarned = results.filter { it.gradePoint >= 5 }.sumOf { it.credits }
    val totalCreditPoints = results.sumOf { it.creditPoints }
    val sgpa = totalCreditPoints.toDouble() / totalCredits

    val sgpaFromSheet = student.sgpaList.lastOrNull() ?: sgpa
    val formattedSgpa = String.format(Locale.US, "%.2f", sgpaFromSheet)
    val cgpaFromSheet = student.cgpa
    val formattedCgpa = String.format(Locale.US, "%.2f", cgpaFromSheet)

    // Determine overall status based on failed/not eligible subjects count
    val failedSubjectsCount = results.count { !it.isEligible || it.grade == "F" || it.grade == "NE" }
    val overallStatusText = if (failedSubjectsCount == 0) {
        "PASS"
    } else {
        "FAILED IN $failedSubjectsCount SUBJECT${if (failedSubjectsCount > 1) "S" else ""}"
    }

    val overallColor = if (failedSubjectsCount == 0) {
        Color(0xFF16A34A) // Green
    } else {
        Color.Red
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("semester_results_view_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary Cards - Display four beautiful cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Academic Semester Term Summary",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, color = SdmPrimary)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Card 1: Total Credits
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Total Credits", style = MaterialTheme.typography.labelSmall, color = Color.Gray, textAlign = TextAlign.Center, maxLines = 1)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("$totalCredits", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                        }
                    }

                    // Card 2: Credits Earned
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Credits Earned", style = MaterialTheme.typography.labelSmall, color = Color.Gray, textAlign = TextAlign.Center, maxLines = 1)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("$creditsEarned", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, color = SdmPrimary))
                        }
                    }

                    // Card 3: Total Credit Points
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Total Cr Points", style = MaterialTheme.typography.labelSmall, color = Color.Gray, textAlign = TextAlign.Center, maxLines = 1)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("$totalCreditPoints", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                        }
                    }
                }

                // Row for SGPA and CGPA side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // SGPA Card (half-width)
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                        border = BorderStroke(1.5.dp, Color(0xFFF59E0B)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SGPA",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB45309)
                                )
                            )
                            Text(
                                text = formattedSgpa,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFB45309)
                                )
                            )
                        }
                    }

                    // CGPA Card (half-width, clickable)
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showSgpaHistoryDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)),
                        border = BorderStroke(1.5.dp, Color(0xFF10B981)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "CGPA",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF047857)
                                    )
                                )
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Show history",
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = formattedCgpa,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF047857)
                                )
                            )
                        }
                    }
                }
            }
        }

        // Overall Result Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (failedSubjectsCount == 0) Color(0xFFF0FDF4) else Color(0xFFFEF2F2)
                ),
                border = BorderStroke(1.dp, overallColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Term Status",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    )
                    Box(
                        modifier = Modifier
                            .background(overallColor, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = overallStatusText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Card list for the six subjects
        item {
            Text(
                text = "Subject-wise Grading Ledger",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, color = SdmPrimary)
            )
        }

        items(results) { res ->
            val isEligible = res.isEligible
            val cardBg = if (!isEligible) Color(0xFFFFF7ED) else MaterialTheme.colorScheme.surface
            val cardBorder = if (!isEligible) BorderStroke(2.dp, Color(0xFFF97316)) else BorderStroke(1.dp, Color.LightGray)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("result_subject_card_${res.code}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = cardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = if (!isEligible) 4.dp else 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = res.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "Code: ${res.code}  •  Credits: ${res.credits}",
                                style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray, fontWeight = FontWeight.Bold)
                            )
                        }

                        // Badge
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (!isEligible) Color(0xFFEA580C) else if (res.grade == "F") Color.Red else Color(0xFF16A34A),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (!isEligible) "NOT ELIGIBLE" else if (res.grade == "F") "FAIL" else "PASS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Black
                                )
                            )
                        }
                    }

                    HorizontalDivider()

                    if (!isEligible) {
                        // Eligibility warning
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFFEDD5), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = "Eligibility shortfall", tint = Color(0xFFEA580C))
                            Column {
                                Text(
                                    text = "NOT ELIGIBLE FOR SEE",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color(0xFFC2410C),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                                Text(
                                    text = "CIE Marks are ${res.cie}/50 (Minimum 20 Required)",
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF9A3412))
                                )
                            }
                        }

                        // Grid holding basic outputs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ResultValueCell("CIE Marks", "${res.cie}/50", highlightColor = Color(0xFFEA580C))
                            ResultValueCell("Grade", "NE", highlightColor = Color(0xFFEA580C))
                            ResultValueCell("Grade Point", "0")
                            ResultValueCell("Credit Points", "0")
                        }
                    } else {
                        // Full layout
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ResultValueCell("CIE (Out of 50)", "${res.cie}")
                                ResultValueCell("SEE (Out of 100)", "${res.see}")
                                ResultValueCell("Converted SEE (Out of 50)", "${res.convertedSee}")
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ResultValueCell("Total (Out of 100)", "${res.total}", highlightColor = SdmPrimary)
                                ResultValueCell("Grade", res.grade, highlightColor = SdmSecondary)
                                ResultValueCell("Grade Point", "${res.gradePoint}")
                                ResultValueCell("Credit Points", "${res.creditPoints}")
                            }
                        }
                    }
                }
            }
        }

        // Line Graph of SGPA Trend
        item {
            Spacer(modifier = Modifier.height(16.dp))
            SgpaLineGraph(sgpaList = student.sgpaList)
        }

        // Card 5: Overall CGPA at the end
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Cumulative Graduation Performance",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, color = SdmPrimary)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFECFDF5)), // Light emerald green
                border = BorderStroke(1.5.dp, Color(0xFF10B981)), // Emerald border
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Overall CGPA",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857)
                            )
                        )
                        Text(
                            text = "Cumulative Grade Point Average",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF059669)
                            )
                        )
                    }
                    Text(
                        text = formattedCgpa,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF047857)
                        )
                    )
                }
            }
        }
    }

    if (showSgpaHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showSgpaHistoryDialog = false },
            title = {
                Text(
                    text = "Semester-wise SGPA History",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = SdmPrimary)
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (student.sgpaList.isEmpty()) {
                        Text(
                            text = "No prior SGPA history found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray
                        )
                    } else {
                        student.sgpaList.forEachIndexed { idx, value ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF3F4F6), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TrendingUp,
                                        contentDescription = null,
                                        tint = SdmPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Semester ${idx + 1}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "%.2f", value),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        color = SdmPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSgpaHistoryDialog = false }) {
                    Text("Close", color = SdmPrimary)
                }
            }
        )
    }
}

@Composable
fun SgpaLineGraph(sgpaList: List<Double>, modifier: Modifier = Modifier) {
    if (sgpaList.isEmpty()) {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No SGPA historical data available.", style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray))
            }
        }
        return
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "SGPA Progression Trend",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = SdmPrimary)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(top = 16.dp, bottom = 8.dp)
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height

                    val paddingLeft = 60f
                    val paddingRight = 60f
                    val paddingTop = 40f
                    val paddingBottom = 50f

                    val chartWidth = width - paddingLeft - paddingRight
                    val chartHeight = height - paddingTop - paddingBottom

                    val minVal = 4.0
                    val maxVal = 10.0
                    val valRange = maxVal - minVal

                    // Draw baseline axes / grid lines
                    val gridLines = 3
                    for (i in 0..gridLines) {
                        val y = paddingTop + chartHeight * (1f - i.toFloat() / gridLines)
                        val gridVal = minVal + valRange * (i.toFloat() / gridLines)
                        
                        drawLine(
                            color = Color.LightGray.copy(alpha = 0.4f),
                            start = androidx.compose.ui.geometry.Offset(paddingLeft, y),
                            end = androidx.compose.ui.geometry.Offset(width - paddingRight, y),
                            strokeWidth = 2f
                        )
                        
                        drawContext.canvas.nativeCanvas.drawText(
                            String.format(Locale.US, "%.1f", gridVal),
                            10f,
                            y + 8f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.GRAY
                                textSize = 24f
                                isAntiAlias = true
                            }
                        )
                    }

                    // Compute points
                    val points = sgpaList.mapIndexed { idx, sgpa ->
                        val x = paddingLeft + chartWidth * (idx.toFloat() / (sgpaList.size - 1).coerceAtLeast(1))
                        val clampedSgpa = sgpa.coerceIn(minVal, maxVal)
                        val y = paddingTop + chartHeight * (1f - (clampedSgpa - minVal).toFloat() / valRange.toFloat())
                        androidx.compose.ui.geometry.Offset(x, y)
                    }

                    // Draw gradient fill under the curve
                    val fillPath = androidx.compose.ui.graphics.Path().apply {
                        if (points.isNotEmpty()) {
                            moveTo(points.first().x, height - paddingBottom)
                            for (point in points) {
                                lineTo(point.x, point.y)
                            }
                            lineTo(points.last().x, height - paddingBottom)
                            close()
                        }
                    }
                    drawPath(
                        path = fillPath,
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(
                                SdmSecondary.copy(alpha = 0.3f),
                                SdmSecondary.copy(alpha = 0.0f)
                            ),
                            startY = paddingTop,
                            endY = height - paddingBottom
                        )
                    )

                    // Draw lines between points
                    for (i in 0 until points.size - 1) {
                        drawLine(
                            color = SdmSecondary,
                            start = points[i],
                            end = points[i+1],
                            strokeWidth = 6f,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }

                    // Draw nodes/points and SGPA labels
                    points.forEachIndexed { idx, point ->
                        drawCircle(
                            color = SdmPrimary,
                            radius = 12f,
                            center = point
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 6f,
                            center = point
                        )

                        // Label text for Semester
                        val semText = "Sem ${idx + 1}"
                        drawContext.canvas.nativeCanvas.drawText(
                            semText,
                            point.x - 30f,
                            height - 10f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.DKGRAY
                                textSize = 24f
                                isFakeBoldText = true
                                isAntiAlias = true
                            }
                        )

                        // Label text for SGPA above node
                        val sgpaText = String.format(Locale.US, "%.2f", sgpaList[idx])
                        drawContext.canvas.nativeCanvas.drawText(
                            sgpaText,
                            point.x - 35f,
                            point.y - 20f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.BLACK
                                textSize = 26f
                                isFakeBoldText = true
                                isAntiAlias = true
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResultValueCell(label: String, value: String, highlightColor: Color? = null) {
    Column(
        modifier = Modifier.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray, fontSize = 9.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Black,
                color = highlightColor ?: Color.DarkGray
            )
        )
    }
}

@Composable
fun StudentProfileView(student: Student) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_profile_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(SdmPrimary, SdmSecondary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = student.name.take(1).uppercase(),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 40.sp
                        )
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = SdmPrimary
                        )
                    )
                    Text(
                        text = "USN: ${student.usn}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = SdmSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Official ERP Ledger Details",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = SdmPrimary
                    )
                )
                HorizontalDivider()

                ProfileDetailRow(Icons.Default.Badge, "Roll Number", student.rollNo)
                ProfileDetailRow(Icons.Default.School, "Branch / Department", student.branch)
                ProfileDetailRow(Icons.Default.Class, "Current Semester", "Semester ${student.semester}")
                ProfileDetailRow(Icons.Default.Cake, "Date of Birth", student.dob)
                ProfileDetailRow(Icons.Default.Email, "Email Address", student.email)
                ProfileDetailRow(Icons.Default.Phone, "Mobile Phone", student.phone)
            }
        }
    }
}

@Composable
fun ProfileDetailRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(SdmPrimary.copy(alpha = 0.08f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = SdmPrimary, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = Color.Gray, fontWeight = FontWeight.Bold)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
fun SearchPortalView(
    student: Student,
    timetableList: List<TimetableEntry>,
    subjectRecords: List<SubjectRecord>
) {
    var query by remember { mutableStateOf("") }
    val results = remember(student) { getSemesterResultsForStudent(student) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search subjects, code, faculty, or day...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_text_input"),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                disabledContainerColor = Color.White
            )
        )

        if (query.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search placeholder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Type to search...",
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray)
                    )
                }
            }
        } else {
            val q = query.trim().lowercase()

            val matchedTimetable = timetableList.filter {
                it.subject.lowercase().contains(q) ||
                it.subjectCode.lowercase().contains(q) ||
                it.faculty.lowercase().contains(q) ||
                it.day.lowercase().contains(q) ||
                it.room.lowercase().contains(q)
            }

            val matchedResults = results.filter {
                it.name.lowercase().contains(q) ||
                it.code.lowercase().contains(q)
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("search_results_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (matchedResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "Semester Results Match",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = SdmSecondary
                            )
                        )
                    }
                    items(matchedResults) { res ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_result_card_${res.code}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (res.cie < 20) Color(0xFFFFF7ED) else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, if (res.cie < 20) Color(0xFFF97316) else Color.LightGray)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(res.name, fontWeight = FontWeight.Bold)
                                Text("Code: ${res.code} | Credits: ${res.credits}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("CIE Marks: ${res.cie}/50", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = if (res.cie < 20) "NOT ELIGIBLE" else "Grade: ${res.grade} | Status: ${res.resultStatus}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = if (res.cie < 20) Color(0xFFEA580C) else if (res.grade == "F") Color.Red else Color(0xFF16A34A),
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                if (matchedTimetable.isNotEmpty()) {
                    item {
                        Text(
                            text = "Timetable Matches",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = SdmPrimary
                            )
                        )
                    }
                    items(matchedTimetable) { tt ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, Color.LightGray)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(tt.subject, fontWeight = FontWeight.Bold)
                                Text("Day: ${tt.day} | Time: ${tt.time}", style = MaterialTheme.typography.bodySmall)
                                Text("Faculty: ${tt.faculty} | Room: ${tt.room}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                    }
                }

                if (matchedTimetable.isEmpty() && matchedResults.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "No match",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No matching records found.", color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsView(
    student: Student,
    subjectRecords: List<SubjectRecord>,
    eventPosters: List<EventPoster>
) {
    var selectedPosterForFullScreen by remember { mutableStateOf<EventPoster?>(null) }

    // Full Screen Poster Dialog
    selectedPosterForFullScreen?.let { poster ->
        Dialog(
            onDismissRequest = { selectedPosterForFullScreen = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { selectedPosterForFullScreen = null }
                    .background(Color.Black.copy(alpha = 0.95f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        IconButton(
                            onClick = { selectedPosterForFullScreen = null },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.White
                            )
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .aspectRatio(4f / 6f)
                            .clip(RoundedCornerShape(16.dp)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        AsyncImage(
                            model = poster.imageUrl,
                            contentDescription = poster.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = poster.name,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = poster.date,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.8f)
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    val lowAttendanceSubjects = subjectRecords.filter { it.attendance < 75 }
    val isOverallAttendanceLow = (student.attendance.replace("%", "").trim().toIntOrNull() ?: 85) < 75

    val notifications = remember(student, subjectRecords) {
        mutableListOf<NotificationItem>().apply {
            if (isOverallAttendanceLow) {
                add(
                    NotificationItem(
                        title = "Critical Attendance Warning",
                        message = "Your overall attendance is ${student.attendance}, which is below the mandatory 75% threshold.",
                        type = NotificationType.Alert
                    )
                )
            }
            lowAttendanceSubjects.forEach { sub ->
                add(
                    NotificationItem(
                        title = "Low Attendance: ${sub.name}",
                        message = "Your attendance in ${sub.name} is ${sub.attendance}%. Please attend classes regularly to avoid SEE shortage.",
                        type = NotificationType.Warning
                    )
                )
            }

            add(
                NotificationItem(
                    title = "New CIE Marks Uploaded",
                    message = "CIE Marks for Digital Signal Processing (18EC61) have been uploaded for Review.",
                    type = NotificationType.Info
                )
            )

            add(
                NotificationItem(
                    title = "Academic Timetable Updated",
                    message = "Academic Timetable for Semester 6 has been refreshed with class room details.",
                    type = NotificationType.Info
                )
            )

            add(
                NotificationItem(
                    title = "Semester Results Published",
                    message = "SDMCET Semester End Examination (SEE) results are now live! Go to the Results page to view your SGPA.",
                    type = NotificationType.Success
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("notifications_list_view"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section header for Academic Notifications
        item {
            Text(
                text = "Academic Notifications",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = SdmPrimary
                ),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        items(notifications) { item ->
            val cardBg = when (item.type) {
                NotificationType.Alert -> Color(0xFFFEF2F2)
                NotificationType.Warning -> Color(0xFFFFF7ED)
                NotificationType.Success -> Color(0xFFF0FDF4)
                NotificationType.Info -> Color(0xFFEFF6FF)
            }
            val borderStroke = when (item.type) {
                NotificationType.Alert -> BorderStroke(1.dp, Color.Red)
                NotificationType.Warning -> BorderStroke(1.dp, Color(0xFFF97316))
                NotificationType.Success -> BorderStroke(1.dp, Color(0xFF22C55E))
                NotificationType.Info -> BorderStroke(1.dp, Color(0xFF3B82F6))
            }
            val titleColor = when (item.type) {
                NotificationType.Alert -> Color.Red
                NotificationType.Warning -> Color(0xFFC2410C)
                NotificationType.Success -> Color(0xFF15803D)
                NotificationType.Info -> Color(0xFF1D4ED8)
            }
            val icon = when (item.type) {
                NotificationType.Alert -> Icons.Default.Warning
                NotificationType.Warning -> Icons.Default.Warning
                NotificationType.Success -> Icons.Default.CheckCircle
                NotificationType.Info -> Icons.Default.Info
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = borderStroke
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Notification type icon",
                        tint = titleColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            )
                        )
                        Text(
                            text = item.message,
                            style = MaterialTheme.typography.bodyMedium.copy(color = Color.DarkGray)
                        )
                    }
                }
            }
        }

        // Section header for Event Posters
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Upcoming Event Posters",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = SdmPrimary
                ),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (eventPosters.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.5f))
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No active event posters registered in Google Sheets.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(eventPosters) { poster ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedPosterForFullScreen = poster }
                        .testTag("event_poster_card_${poster.name.replace(" ", "_")}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column {
                        // Event Poster Image
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 6f)
                                .background(Color(0xFFF3F4F6))
                        ) {
                            AsyncImage(
                                model = poster.imageUrl,
                                contentDescription = "Poster for ${poster.name}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                              )
                        }

                        // Event Details
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = poster.name,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SdmPrimary
                                )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Event,
                                    contentDescription = "Event Date",
                                    tint = SdmSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = poster.date,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color.Gray,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class NotificationType {
    Alert, Warning, Success, Info
}

data class NotificationItem(
    val title: String,
    val message: String,
    val type: NotificationType
)

@Composable
fun SettingsView(
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Default.Brightness4 else Icons.Default.Brightness7,
                        contentDescription = "Theme Icon",
                        tint = SdmPrimary
                    )
                    Column {
                        Text(
                            text = "Theme Preference",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (isDarkMode) "Dark Mode Enabled" else "Light Mode Enabled",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                        )
                    }
                }
                Switch(
                    checked = isDarkMode,
                    onCheckedChange = { onToggleDarkMode() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SdmPrimary
                    ),
                    modifier = Modifier.testTag("dark_mode_switch")
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "About icon",
                        tint = SdmSecondary
                    )
                    Text(
                        text = "About App",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                HorizontalDivider()
                Text(
                    text = "Student ERP Portal",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold, color = SdmPrimary)
                )
                Text(
                    text = "Developed for:\nSDM College of Engineering & Technology",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
                Text(
                    text = "UI Standard: Material Design 3\nVersion: 1.0 (Stable)",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Dev icon",
                        tint = SdmPrimary
                    )
                    Text(
                        text = "Developer Information",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                HorizontalDivider()
                Text(
                    text = "Surabhi R Vishwadnya",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Department of Electronics & Communication Engineering",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                )
            }
        }
    }
}

@Composable
fun DrawerItemRow(
    isSelected: Boolean,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val bg = if (isSelected) SdmPrimary.copy(alpha = 0.08f) else Color.Transparent
    val tint = if (isSelected) SdmPrimary else Color.DarkGray
    val weight = if (isSelected) FontWeight.Black else FontWeight.Bold

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = tint,
                fontWeight = weight
            )
        )
    }
}

data class SemesterHistory(
    val semNum: Int,
    val sgpa: Double,
    val credits: Int,
    val courses: List<CourseGrade>
)

data class CourseGrade(
    val name: String,
    val code: String,
    val grade: String
)

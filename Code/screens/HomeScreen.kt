@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: HomeViewModel, viewModelHistory: HistoryViewModel, viewModelSub: SubscriptionViewModel, navController: NavController) {
    val userData by viewModel.userData.collectAsState()
    val sessionsList by viewModelHistory.userSessions.collectAsState(initial = emptyList())
    val context = LocalContext.current
    var videoLink by remember { mutableStateOf("") }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var selectedOriginalLang by remember { mutableStateOf("English") }
    var selectedTargetLang by remember { mutableStateOf("Arabic") }
    var selectedGender by remember { mutableStateOf("Male") }
    var selectedTone by remember { mutableStateOf("Casual") }
    var isProcessing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModelSub.observeUserPlan()
    }

    Scaffold(
        topBar = {
            HomeTopBar(
                userData = userData,
                onProfileClick = { navController.navigate("profile") },
                onSettingsClick = { navController.navigate("profile") },
                onClickSearch = { navController.navigate("history") }
            )
        },
        bottomBar = { HomeBottomNavBar(navController = navController) },
        containerColor = DarkBg,
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            if (viewModel.isUploading) {
                AlertDialog(
                    onDismissRequest = {},
                    confirmButton = {},
                    title = {
                        Text(text = "Uploading Video...", fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${(viewModel.uploadProgress * 100).toInt()}%",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = viewModel.uploadSpeedText,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 14.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LinearProgressIndicator(
                                progress = viewModel.uploadProgress,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "${viewModel.uploadedSizeText} / ${viewModel.totalSizeText}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                )
            }

            Text(
                text = "Studio Workspace",
                color = PrimaryBlue,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Transform your content globally with AI precision.",
                color = TextGray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            UploadVideoSection(
                videoLink = videoLink,
                onLinkChange = { videoLink = it },
                selectedVideoUri = selectedVideoUri,
                onUriSelected = { selectedVideoUri = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            LanguageConfigSection(
                originalLang = selectedOriginalLang,
                onOriginalChange = { selectedOriginalLang = it },
                targetLang = selectedTargetLang,
                onTargetChange = { selectedTargetLang = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            VoicePersonaSection(
                selectedGender = selectedGender,
                onGenderChange = { selectedGender = it },
                selectedTone = selectedTone,
                onToneChange = { selectedTone = it }
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    isProcessing = true
                    viewModel.startVideoDubbingSession(
                        context = context,
                        videoLink = videoLink,
                        videoUri = selectedVideoUri,
                        originalLang = selectedOriginalLang,
                        targetLang = selectedTargetLang,
                        voiceGender = selectedGender,
                        voiceTone = selectedTone,
                        onSuccess = {
                            isProcessing = false
                            Toast.makeText(context, "Dubbing Started! Check Recent Sessions.", Toast.LENGTH_LONG).show()
                            videoLink = ""
                            selectedVideoUri = null
                        },
                        onError = { errorMsg ->
                            isProcessing = false
                            Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                shape = RoundedCornerShape(12.dp),
                enabled = !isProcessing
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(color = DarkBg, modifier = Modifier.size(28.dp))
                } else {
                    Text("START DUBBING PROCESS", color = DarkBg, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            RecentSessionsSection(
                sessions = sessionsList,
                viewModel = viewModel,
                onViewAllClick = { navController.navigate("history") }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun HomeTopBar(userData: UserModel, onProfileClick: () -> Unit, onSettingsClick: () -> Unit, onClickSearch: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBg)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.app_name),
            color = PrimaryBlue,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
        Row(verticalAlignment = Alignment.CenterVertically) {

            PointsBadge(userData.points)

            IconButton(onClick = { onClickSearch() }) {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryBlue, modifier = Modifier.size(24.dp))
            }

            Spacer(modifier = Modifier.width(8.dp))

            ProfileAvatarTopBar(
                base64Image = userData.photo,
                onClickListener = onProfileClick
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = TextGray, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
fun HomeBottomNavBar(navController: NavController) {

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    NavigationBar(
        containerColor = CardBg,
        contentColor = PrimaryBlue,
        tonalElevation = 0.dp,
        modifier = Modifier
            .border(width = 1.dp, color = BorderColor, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
    ) {

        val items = listOf(
            NavigationTabItem("home", "Home", Icons.Default.Home, Icons.Outlined.Home),
           NavigationTabItem("studio", "Studio", painterResource(R.drawable.studio)),
            NavigationTabItem("history", "History", painterResource(R.drawable.history)),
            NavigationTabItem("plan", "Pro", painterResource(R.drawable.pro))
        )

        items.forEach { item ->
            val isSelected = currentRoute == item.route

            NavigationBarItem(
                icon = {
                    if (item.vectorIcon != null) {
                        Icon(if (isSelected) item.vectorIcon else item.unselectedVectorIcon ?: item.vectorIcon, contentDescription = item.label)
                    } else if (item.painterIcon != null) {
                        Icon(item.painterIcon, contentDescription = item.label)
                    }
                },
                label = { Text(item.label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                selected = isSelected,
                onClick = {
                    if (currentRoute != item.route) {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryBlue,
                    selectedTextColor = PrimaryBlue,
                    unselectedIconColor = TextGray,
                    unselectedTextColor = TextGray,
                    indicatorColor = CardBgLight
                )
            )
        }
    }
}

data class NavigationTabItem(
    val route: String,
    val label: String,
    val vectorIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val unselectedVectorIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val painterIcon: androidx.compose.ui.graphics.painter.Painter? = null
) {
    constructor(route: String, label: String, vectorIcon: androidx.compose.ui.graphics.vector.ImageVector, unselectedVectorIcon: androidx.compose.ui.graphics.vector.ImageVector)
            : this(route, label, vectorIcon, unselectedVectorIcon, null)

    constructor(route: String, label: String, painterIcon: androidx.compose.ui.graphics.painter.Painter)
            : this(route, label, null, null, painterIcon)
}

@Composable
fun UploadVideoSection(
    videoLink: String,
    onLinkChange: (String) -> Unit,
    selectedVideoUri: Uri?,
    onUriSelected: (Uri?) -> Unit
) {
    val context = LocalContext.current

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->

        if (uri == null) return@rememberLauncherForActivityResult

        val mimeType = context.contentResolver.getType(uri)

        if (mimeType == "video/mp4") {
            onUriSelected(uri)
            Toast.makeText(
                context,
                "MP4 video selected successfully!",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                context,
                "Only MP4 videos are supported.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(64.dp).background(DarkBg, CircleShape).border(1.dp, PrimaryBlue.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.upload), contentDescription = "Upload", tint = PrimaryBlue, modifier = Modifier.size(32.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("Upload Video", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (selectedVideoUri != null) "Video Ready for Processing" else "Drag and drop MP4 or MOV files",
                color = if (selectedVideoUri != null) PrimaryBlue else TextGray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { videoPickerLauncher.launch("video/*") },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = if (selectedVideoUri != null) "CHANGE FILE" else "SELECT FILES", color = DarkBg, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = BorderColor)
                Text("OR PASTE LINK", color = TextGray, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.padding(horizontal = 12.dp))
                HorizontalDivider(modifier = Modifier.weight(1f), color = BorderColor)
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = videoLink,
                onValueChange = onLinkChange,
                placeholder = { Text("YouTube, TikTok, or Twitter", color = TextGray, fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = "Link", tint = TextGray) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = DarkBg, focusedContainerColor = DarkBg,
                    unfocusedBorderColor = BorderColor, focusedBorderColor = PrimaryBlue,
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                ),
                singleLine = true
            )
        }
    }
}

@Composable
fun LanguageConfigSection(
    originalLang: String,
    onOriginalChange: (String) -> Unit,
    targetLang: String,
    onTargetChange: (String) -> Unit
) {
    val allLanguages = listOf("English", "Arabic", "French", "Spanish", "German", "Italy")
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("LANGUAGE CONFIG", color = PrimaryBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text("Original Language", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            CustomDropdown(
                options = allLanguages,
                selectedOption = originalLang,
                onOptionSelected = { newOriginalLang ->
                    if (newOriginalLang == targetLang) {
                        onTargetChange(originalLang)
                    }
                    onOriginalChange(newOriginalLang)
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("Target Language", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(8.dp))
            CustomDropdown(
                options = allLanguages,
                selectedOption = targetLang,
                onOptionSelected = { newTargetLang ->
                    if (newTargetLang == originalLang) {
                        onOriginalChange(targetLang)
                    }
                    onTargetChange(newTargetLang)
                }
            )
        }
    }
}

@Composable
fun VoicePersonaSection(
    selectedGender: String,
    onGenderChange: (String) -> Unit,
    selectedTone: String,
    onToneChange: (String) -> Unit
) {
    val tones = listOf("Professional", "Casual", "Excited")

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CardBg), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, BorderColor)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("VOICE PERSONA", color = PrimaryBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
            Spacer(modifier = Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.weight(1f).height(56.dp).background(DarkBg, RoundedCornerShape(12.dp))
                        .border(if (selectedGender == "Male") 1.5.dp else 1.dp, if (selectedGender == "Male") PrimaryBlue else BorderColor, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp)).clickable { onGenderChange("Male") },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Male, contentDescription = "Male", tint = if (selectedGender == "Male") PrimaryBlue else TextGray, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Male", color = if (selectedGender == "Male") PrimaryBlue else TextGray, fontWeight = if (selectedGender == "Male") FontWeight.Bold else FontWeight.Medium)
                    }
                }
                Box(
                    modifier = Modifier.weight(1f).height(56.dp).background(DarkBg, RoundedCornerShape(12.dp))
                        .border(if (selectedGender == "Female") 1.5.dp else 1.dp, if (selectedGender == "Female") PrimaryBlue else BorderColor, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp)).clickable { onGenderChange("Female") },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Female, contentDescription = "Female", tint = if (selectedGender == "Female") PrimaryBlue else TextGray, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Female", color = if (selectedGender == "Female") PrimaryBlue else TextGray, fontWeight = if (selectedGender == "Female") FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text("Tone & Style", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tones.forEach { tone ->
                    ToneChip(text = tone, isSelected = selectedTone == tone, onClick = { onToneChange(tone) })
                }
            }
        }
    }
}

@Composable
fun CustomDropdown(
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .background(DarkBg, RoundedCornerShape(12.dp))
                .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(selectedOption, color = Color.White, fontSize = 14.sp)
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Drop",
                    tint = TextGray
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(CardBg).fillMaxWidth(0.9f)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, color = Color.White) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun ToneChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(
                color = if (isSelected) PrimaryBlue else DarkBg,
                shape = RoundedCornerShape(50)
            )
            .border(
                width = 1.dp,
                color = if (isSelected) PrimaryBlue else BorderColor,
                shape = RoundedCornerShape(50)
            )
            .clip(RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            color = if (isSelected) DarkBg else TextGray,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
@Composable
fun RecentSessionsSection(
    sessions: List<SessionModel>,
    viewModel: HomeViewModel,
    onViewAllClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Recent Sessions", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onViewAllClick() }
                    .padding(4.dp)
            ) {
                Text("View All", color = PrimaryBlue, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(16.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (sessions.isEmpty()) {
            Text(
                text = "No recent sessions yet. Start dubbing!",
                color = TextGray,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            sessions.take(2).forEach { session ->
                if (session.status == "PROCESSING") {
                    ProcessingSessionItem(session = session, viewModel = viewModel)
                } else {
                    SessionItem(session = session)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun SessionItem(session: SessionModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(Color(0xFF1E293B))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .background(DarkBg.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(session.status, color = PrimaryBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Icon(
                    Icons.Outlined.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.align(Alignment.Center).size(48.dp)
                )
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Text(session.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(session.formattedDate, color = TextGray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun ProcessingSessionItem(session: SessionModel, viewModel: HomeViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(Color.DarkGray),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val progressValue = viewModel.progress.coerceIn(0.01, 0.98)
                    val percent = (progressValue * 100).toInt()
                    Text("DUBBING $percent%", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    CircularProgressIndicator(
                        progress = { progressValue.toFloat() },
                        color = ProcessingBlue,
                        strokeWidth = 3.dp
                    )
                }
            }
            Column(modifier = Modifier.padding(16.dp)) {
                Text(session.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = {
                        viewModel.progress.coerceIn(0.0, 0.98).toFloat()
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                    color = PrimaryBlue,
                    trackColor = BorderColor
                )
            }
        }
    }
}

@Composable
fun PointsBadge(points: Long) {
    val formattedPoints = NumberFormat.getNumberInstance(Locale.US).format(points)

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .border(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                shape = RoundedCornerShape(50.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.MonetizationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(12.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = formattedPoints,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
    }
}
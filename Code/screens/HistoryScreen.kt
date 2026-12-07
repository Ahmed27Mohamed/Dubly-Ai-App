@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(navigator: NavController, viewModel: HistoryViewModel) {
    val sessionsList by viewModel.userSessions.collectAsState(initial = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }

    val filteredSessions = sessionsList.filter { session ->
        val matchesSearch = session.title.contains(searchQuery, ignoreCase = true)
        val matchesFilter = when (selectedFilter) {
            "Completed" -> session.status == "Completed"
            "Processing" -> session.status == "PROCESSING"
            else -> true
        }
        matchesSearch && matchesFilter
    }.sortedByDescending { it.timestamp }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .background(DarkBg)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text("Recent Projects", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Review and manage your localized content.", color = TextGray, fontSize = 15.sp)

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search projects...", color = TextGray, fontSize = 15.sp) },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Search",
                    tint = TextGray
                )
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = CardBg, focusedContainerColor = CardBg,
                unfocusedBorderColor = BorderColor, focusedBorderColor = PrimaryBlue,
                focusedTextColor = Color.White, unfocusedTextColor = Color.White
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChipItem(text = "All", isSelected = selectedFilter == "All") {
                selectedFilter = "All"
            }
            FilterChipItem(
                text = "Completed",
                isSelected = selectedFilter == "Completed"
            ) { selectedFilter = "Completed" }
            FilterChipItem(
                text = "Processing",
                isSelected = selectedFilter == "Processing"
            ) { selectedFilter = "Processing" }
        }

        Spacer(modifier = Modifier.height(20.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (filteredSessions.isEmpty()) {
                item {
                    Text(
                        text = "No projects found.",
                        color = TextGray,
                        modifier = Modifier
                            .padding(20.dp)
                            .fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            items(filteredSessions) { session ->
                ProjectCard(
                    session = session,
                    viewModel = viewModel,
                    onDelete = { viewModel.deleteSession(session.sessionId) }
                )
            }
        }
    }
}

@Composable
fun FilterChipItem(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(
                color = if (isSelected) Color.Transparent else CardBgLight,
                shape = RoundedCornerShape(50)
            )
            .border(
                width = 1.5.dp,
                color = if (isSelected) PrimaryBlue else Color.Transparent,
                shape = RoundedCornerShape(50)
            )
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isSelected) PrimaryBlue else Color.White,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun ProjectCard(session: SessionModel, viewModel: HistoryViewModel, onDelete: () -> Unit) {
    val context = LocalContext.current
    var expandedMenu by remember { mutableStateOf(false) }

    val lang = getLanguageCode(session.targetLang)

    val downloadUrl =
        "https://studio-ai-worker.work79948.workers.dev/api/download?id=${session.sessionId}&lang=$lang"

    val downloadFileName =
        "Dubbed_${session.sessionId}_${session.originalLang}_to_${session.targetLang}"

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                startVideoDownloadService(
                    context,
                    downloadUrl,
                    downloadFileName
                )
            } else {
                Toast.makeText(
                    context,
                    "Please enable notifications to track your download.",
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardBgLight),
                contentAlignment = Alignment.Center
            ) {
                if (session.status == "PROCESSING") {
                    val progress = viewModel.progress.coerceIn(0.01, 0.98)
                    CircularProgressIndicator(
                        progress = { progress.toFloat() },
                        color = PrimaryBlue,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Ready",
                        tint = TextGray,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (session.status == "PROCESSING") {

                    val progress = viewModel.progress.coerceIn(0.01, 0.98)
                    val percent = (progress * 100).toInt()

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${session.formattedDate}  •  ",
                            color = TextGray,
                            fontSize = 12.sp
                        )

                        Text(
                            text = "PROCESSING",
                            color = PrimaryBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { progress.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50)),
                        color = ProcessingBlue,
                        trackColor = BorderColor
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "$percent%",
                        color = PrimaryBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${session.formattedDate}  •  ",
                            color = TextGray,
                            fontSize = 12.sp
                        )
                        Box(
                            modifier = Modifier
                                .background(
                                    PrimaryBlue.copy(alpha = 0.1f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                "COMPLETED",
                                color = PrimaryBlue,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(onClick = { expandedMenu = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = TextGray)
                }

                DropdownMenu(
                    expanded = expandedMenu,
                    onDismissRequest = { expandedMenu = false },
                    modifier = Modifier.background(CardBgLight)
                ) {
                    if (session.status == "Completed") {
                        DropdownMenuItem(
                            text = { Text("Download Video", color = Color.White) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    tint = PrimaryBlue
                                )
                            },
                            onClick = {
                                expandedMenu = false
                                if (
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                } else {
                                    startVideoDownloadService(
                                        context,
                                        downloadUrl,
                                        downloadFileName
                                    )
                                }
                            }
                        )
                    }

                    DropdownMenuItem(
                        text = { Text("Delete", color = Color.Red) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = Color.Red
                            )
                        },
                        onClick = {
                            expandedMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

private fun getLanguageCode(languageName: String): String {
    return when (languageName.lowercase().trim()) {
        "arabic" -> "ar"
        "english" -> "en"
        "french" -> "fr"
        "spanish" -> "es"
        "german" -> "de"
        "italian" -> "it"
        else -> "en"
    }
}
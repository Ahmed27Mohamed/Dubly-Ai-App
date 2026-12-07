@Composable
fun ProfileAvatarSection(
    initialBase64Image: String? = null,
    onImageSelected: (String) -> Unit
) {
    val context = LocalContext.current

    var currentImageBase64 by remember { mutableStateOf(initialBase64Image) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            val base64String = ImageUtils.uriToBase64(context, selectedUri)
            if (base64String != null) {
                currentImageBase64 = base64String
                onImageSelected(base64String)
            }
        }
    }

    Box(
        modifier = Modifier
            .size(100.dp)
            .clip(CircleShape)
            .background(CardBg)
            .border(2.dp, PrimaryBlue, CircleShape)
            .clickable {
                galleryLauncher.launch("image/*")
            },
        contentAlignment = Alignment.Center
    ) {
        if (!currentImageBase64.isNullOrEmpty()) {
            val bitmap = ImageUtils.base64ToBitmap(currentImageBase64!!)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "User Avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                DefaultPersonIcon()
            }
        } else {
            DefaultPersonIcon()
        }
    }
}
@Composable
fun DefaultPersonIcon(size: Int = 60) {
    Icon(
        imageVector = Icons.Default.Person,
        contentDescription = "User Avatar",
        tint = TextGray,
        modifier = Modifier.size(size.dp)
    )
}
@Composable
fun ProfileImageTopBar(initialBase64Image: String? = null) {
    var currentImageBase64 by remember { mutableStateOf(initialBase64Image) }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(CardBgLight)
            .border(1.dp, BorderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!currentImageBase64.isNullOrEmpty()) {
            val bitmap = ImageUtils.base64ToBitmap(currentImageBase64!!)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "User Avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                DefaultPersonIcon(24)
            }
        } else {
            DefaultPersonIcon(24)
        }
    }
}
@Composable
fun ProfileAvatarViewer(
    base64Image: String? = null
) {
    var showFullImageDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(100.dp)
            .clip(CircleShape)
            .background(CardBg)
            .border(2.dp, PrimaryBlue, CircleShape)
            .clickable {
                showFullImageDialog = true
            },
        contentAlignment = Alignment.Center
    ) {
        if (!base64Image.isNullOrEmpty()) {
            val bitmap = ImageUtils.base64ToBitmap(base64Image)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "User Avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                DefaultPersonIcon()
            }
        } else {
            DefaultPersonIcon()
        }
    }

    if (showFullImageDialog) {
        Dialog(
            onDismissRequest = {
                showFullImageDialog = false
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardBg),
                contentAlignment = Alignment.Center
            ) {
                if (!base64Image.isNullOrEmpty()) {
                    val bitmap = ImageUtils.base64ToBitmap(base64Image)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Enlarged User Avatar",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        DefaultPersonIcon(size = 200)
                    }
                } else {
                    DefaultPersonIcon(size = 200)
                }

                IconButton(
                    onClick = { showFullImageDialog = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        .size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
@Composable
fun ProfileAvatarTopBar(
    base64Image: String? = null,
    onClickListener: () -> Unit
) {

    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(CardBgLight)
            .border(1.dp, PrimaryBlue, CircleShape)
            .clickable { onClickListener() },
        contentAlignment = Alignment.Center
    ) {
        if (!base64Image.isNullOrEmpty()) {
            val bitmap = ImageUtils.base64ToBitmap(base64Image)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "User Avatar",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                DefaultPersonIcon(20)
            }
        } else {
            DefaultPersonIcon(20)
        }
    }
}
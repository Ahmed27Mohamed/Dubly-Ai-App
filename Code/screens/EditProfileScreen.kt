@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(viewModel: ProfileViewModel, navController: NavController) {

    val userData by viewModel.userData.collectAsState()
    val context = LocalContext.current
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(userData) {
        if (userData.name.isNotEmpty()) fullName = userData.name
        if (userData.email.isNotEmpty()) email = userData.email
        if (userData.password.isNotEmpty()) password = userData.password
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = PrimaryBlue,
                modifier = Modifier
                    .size(28.dp)
                    .clickable { navController.popBackStack() }
            )

            Text(
                text = "Edit Profile",
                color = PrimaryBlue,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.width(28.dp))
        }

        HorizontalDivider(color = BorderColor, thickness = 1.dp)

        Spacer(modifier = Modifier.height(32.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                ProfileAvatarSection(
                    initialBase64Image = userData.photo,
                    onImageSelected = { newBase64 ->
                        viewModel.updateUserPhoto(newBase64)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "UPDATE PHOTO",
                color = TextGray,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Column(modifier = Modifier.padding(horizontal = 24.dp)) {

            EditProfileTextField(
                label = "FULL NAME",
                value = fullName,
                onValueChange = { fullName = it },
                leadingIcon = Icons.Outlined.Person
            )

            Spacer(modifier = Modifier.height(20.dp))

            EditProfileTextField(
                label = "EMAIL ADDRESS",
                value = email,
                onValueChange = {},
                readOnly = true,
                leadingIcon = Icons.Outlined.Email,
                helperText = "Email cannot be changed manually."
            )

            Spacer(modifier = Modifier.height(20.dp))

            EditProfileTextField(
                label = "PASSWORD",
                value = password,
                onValueChange = { password = it },
                leadingIcon = Icons.Outlined.Lock,
                isPassword = true,
                passwordVisible = passwordVisible,
                onPasswordVisibilityToggle = { passwordVisible = !passwordVisible }
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    if (fullName.isEmpty() || password.isEmpty()) {
                        Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isLoading = true
                    viewModel.updateUserProfile(
                        newName = fullName,
                        newPassword = password,
                        onSuccess = {
                            isLoading = false
                            Toast.makeText(context, "Profile Updated!", Toast.LENGTH_SHORT).show()
                            navController.popBackStack()
                        },
                        onError = { error ->
                            isLoading = false
                            Toast.makeText(context, error.message, Toast.LENGTH_LONG).show()
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = DarkBg,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp
                    )
                } else {
                    Text("Save Changes", color = DarkBg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(1.dp, BorderColor),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading
            ) {
                Text("Discard Changes", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    readOnly: Boolean = false,
    helperText: String? = null,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onPasswordVisibilityToggle: (() -> Unit)? = null
) {
    Column {
        Text(
            text = label,
            color = PrimaryBlue,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = readOnly,
            singleLine = true,
            visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text),
            leadingIcon = {
                Icon(imageVector = leadingIcon, contentDescription = null, tint = TextGray)
            },
            trailingIcon = {
                if (isPassword && onPasswordVisibilityToggle != null) {
                    IconButton(onClick = onPasswordVisibilityToggle) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle Password",
                            tint = TextGray
                        )
                    }
                } else if (trailingIcon != null) {
                    Icon(imageVector = trailingIcon, contentDescription = null, tint = TextGray)
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardBg,
                unfocusedContainerColor = CardBg,
                disabledContainerColor = CardBg,
                focusedBorderColor = if (readOnly) BorderColor else PrimaryBlue,
                unfocusedBorderColor = BorderColor,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = PrimaryBlue
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (helperText != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = helperText,
                color = TextGray.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontStyle = FontStyle.Italic
            )
        }
    }
}
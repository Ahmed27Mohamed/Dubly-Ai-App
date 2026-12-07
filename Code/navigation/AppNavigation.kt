@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val context2 = LocalContext.current.applicationContext as Application
    val sharedPreferences = context.getSharedPreferences("AppPrefs", Context.MODE_PRIVATE)
    val authViewModel: AuthViewModel = viewModel()
    val viewModelProfile: ProfileViewModel = viewModel()
    val viewModelSub: SubscriptionViewModel = viewModel()
    val apiService = RetrofitClient.apiService
    val repository = DubbingRepository(apiService)
    val factory = HomeViewModelFactory(context2, repository)
    val viewModelHome: HomeViewModel = viewModel(factory = factory)
    val historyFactory = HistoryViewModelFactory(repository)
    val viewModelHistory: HistoryViewModel = viewModel(factory = historyFactory)
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(route = Screen.Splash.route) {
            SplashScreen(
                onNavigateToNext = {
                    val isFirstTime = sharedPreferences.getBoolean("isFirstTime", true)
                    val currentUser = FirebaseAuth.getInstance().currentUser
                    val nextRoute = when {
                        isFirstTime -> Screen.OnBoarding.route
                        currentUser != null -> Screen.Home.route
                        else -> Screen.Login.route
                    }
                    navController.navigate(nextRoute) {
                        popUpTo(Screen.Splash.route) {
                            inclusive = true
                        }
                    }
                }
            )
        }
        composable(route = Screen.OnBoarding.route) {
            OnboardingScreen(
                onGetStartedClick = {
                    sharedPreferences.edit().putBoolean("isFirstTime", false).apply()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.OnBoarding.route) {
                            inclusive = true
                        }
                    }
                },
                onDemoViewClick = {
                    sharedPreferences.edit().putBoolean("isFirstTime", false).apply()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.OnBoarding.route) {
                            // TODO Change To Show Demo For Video
//                            navController.navigate("https://www.youtube.com/")
                            inclusive = true
                        }
                    }
                }
            )
        }
        composable(route = Screen.History.route) {
            HistoryScreen(navController, viewModelHistory)
        }
        composable(route = Screen.Home.route) {
            HomeScreen(viewModelHome, viewModelHistory, viewModelSub, navController)
        }
        composable(route = Screen.Profile.route) {
            ProfileScreen(viewModelProfile, navController)
        }
        composable(route = Screen.Login.route) {
            LoginScreen(
                onNavigateToSignup = {
                    navController.navigate(Screen.Signup.route)
                },
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onClickForgetPassword = {
                     navController.navigate(Screen.Forget.route)
                },
                onError = { errorMessage ->
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                },
                viewModel = authViewModel
            )
        }
        composable(route = Screen.Signup.route) {
            SignupScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route)
                },
                onSignupSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Signup.route) { inclusive = true }
                    }
                },
                onError = { errorMessage ->
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                },
                viewModel = authViewModel
            )
        }
        composable(route = Screen.EditProfile.route) {
            EditProfileScreen(viewModelProfile, navController)
        }
        composable(route = Screen.Plan.route) {
            SubscriptionCheckoutScreen(navController, viewModelSub)
        }
    }
}
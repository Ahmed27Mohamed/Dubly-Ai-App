

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Home : Screen("home")
    object Profile : Screen("profile")
    object History : Screen("history")
    object OnBoarding : Screen("onBoarding")
    object Login : Screen("login")
    object Signup : Screen("signup")
    object EditProfile : Screen("editProfile")
    object Plan : Screen("plan")
}
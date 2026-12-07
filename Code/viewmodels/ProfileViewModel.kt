class ProfileViewModel : ViewModel() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val database by lazy { FirebaseDatabase.getInstance().getReference("Users") }

    private val _userData = MutableStateFlow(UserModel())
    val userData: StateFlow<UserModel> = _userData

    init {
        fetchUserData()
    }

    private fun fetchUserData() {
        val uid = auth.currentUser?.uid ?: return

        database.child(uid).get().addOnSuccessListener { snapshot ->
            val user = snapshot.getValue(UserModel::class.java)
            if (user != null) {
                _userData.value = user
            }
        }
    }

    fun updateUserPhoto(photoBase64: String) {
        val uid = auth.currentUser?.uid ?: return

        database.child(uid).child("photo").setValue(photoBase64)
            .addOnSuccessListener {
                _userData.value = _userData.value.copy(photo = photoBase64)
            }
    }

    fun updateUserProfile(
        newName: String,
        newPassword: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val user = auth.currentUser ?: return
        val uid = user.uid

        if (newPassword.isNotEmpty() && newPassword != _userData.value.password) {
            user.updatePassword(newPassword).addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    updateDatabaseData(uid, newName, newPassword, onSuccess, onError)
                } else {
                    onError(task.exception ?: Exception("Failed to update password"))
                }
            }
        } else {
            updateDatabaseData(uid, newName, _userData.value.password, onSuccess, onError)
        }
    }

    private fun updateDatabaseData(
        uid: String,
        newName: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val updates = mapOf(
            "name" to newName,
        )

        database.child(uid).updateChildren(updates).addOnSuccessListener {
            _userData.value = _userData.value.copy(name = newName, password = newPassword)
            onSuccess()
        }.addOnFailureListener {
            onError(it)
        }
    }
}
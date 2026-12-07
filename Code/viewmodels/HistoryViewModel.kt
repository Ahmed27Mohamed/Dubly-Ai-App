class HistoryViewModel(private val repository: DubbingRepository) : ViewModel() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val database by lazy { FirebaseDatabase.getInstance().reference }
    private val _userSessions = MutableStateFlow<List<SessionModel>>(emptyList())
    val userSessions: StateFlow<List<SessionModel>> = _userSessions
    var progress by mutableStateOf(0.0)

    init {
        fetchUserSessions()
        startCheckingSessions()
    }

    private fun startCheckingSessions() {

        val uid = auth.currentUser?.uid ?: return

        viewModelScope.launch {

            while (true) {

                val processingSessions =
                    _userSessions.value.filter {
                        it.status.equals("PROCESSING", true)
                    }

                processingSessions.forEach { session ->

                    try {

                        val response =
                            repository.getStatus(session.sessionId)

                        if (response.isSuccessful) {

                            val body = response.body() ?: return@forEach

                            if (body.status.equals("dubbed", true)
                                || body.status.equals("completed", true)
                            ) {

                                database.child("sessions")
                                    .child(uid)
                                    .child(session.sessionId)
                                    .child("status")
                                    .setValue("Completed")

                                database.child("sessions")
                                    .child(uid)
                                    .child(session.sessionId)
                                    .child("progress")
                                    .setValue(1.0)

                            } else {

                                val current =
                                    session.progress

                                val next =
                                    (current + 0.02)
                                        .coerceAtMost(0.98)

                                progress = next

                                database.child("sessions")
                                    .child(uid)
                                    .child(session.sessionId)
                                    .child("progress")
                                    .setValue(next)

                            }

                        }

                    } catch (_: Exception) {
                    }

                }

                delay(5000)

            }

        }

    }

    private fun fetchUserSessions() {
        val uid = auth.currentUser?.uid ?: return

        database.child("sessions").child(uid)
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val sessionsList = mutableListOf<SessionModel>()

                    for (child in snapshot.children) {
                        val session = child.getValue(SessionModel::class.java)
                        if (session != null) {
                            sessionsList.add(session)
                        }
                    }

                    _userSessions.value = sessionsList
                }

                override fun onCancelled(error: DatabaseError) {
                    error.toException().printStackTrace()
                }
            })
    }

    fun deleteSession(sessionId: String) {

        val uid = auth.currentUser?.uid ?: return

        viewModelScope.launch {
            try {

                database.child("sessions")
                    .child(uid)
                    .child(sessionId)
                    .removeValue()
                    .await()

                Log.d("DELETE", "Deleted Successfully")

            } catch (e: Exception) {

                Log.e("DELETE", "Failed", e)

            }
        }
    }
}
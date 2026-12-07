class SubscriptionViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val rtdb = FirebaseDatabase.getInstance()
    private var userPlanListener: ValueEventListener? = null
    var currentPlan by mutableStateOf("Free")
        private set
    var isPremiumUser by mutableStateOf(false)
        private set
    var remainingChars by mutableStateOf(10L)
        private set
    var planPeriodStartAt by mutableStateOf(0L)
        private set

    init {
        observeUserPlan()
    }

    private fun getPlanPoints(plan: String): Long {
        return when (plan.lowercase()) {
            "premium" -> 15000
            "pro" -> 6000
            "basic" -> 3000
            "lite" -> 1500
            "Free" -> 10
            else -> 0
        }
    }

    private fun isPlanExpired(plan: String, periodStartAt: Long): Boolean {
        if (plan.lowercase() == "Free") return false
        if (periodStartAt <= 0L) return true
        val now = System.currentTimeMillis()
        val days30 = 30L * 24 * 60 * 60 * 1000L
        return now - periodStartAt >= days30
    }

    fun observeUserPlan() {
        val uid = auth.currentUser?.uid ?: return
        val userRef = rtdb.reference.child("users").child(uid)

        userPlanListener?.let {
            userRef.removeEventListener(it)
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val now = System.currentTimeMillis()

                val createdAt = snapshot.child("createdAt").getValue(Long::class.java) ?: now
                val savedPlan = snapshot.child("plan").getValue(String::class.java)
                    ?.trim()
                    ?.lowercase()
                    ?: "Free"

                val savedRemainingChars = snapshot.child("points").getValue(Long::class.java)
                    ?: getPlanPoints(savedPlan)

                val savedPeriodStartAt = snapshot.child("periodStartAt").getValue(Long::class.java)
                    ?: createdAt

                val expired = isPlanExpired(savedPlan, savedPeriodStartAt)

                if (expired) {
                    val newPlan = "Free"
                    val newRemaining = 0L
                    val newPeriodStart = now

                    userRef.updateChildren(
                        mapOf(
                            "plan" to newPlan,
                            "points" to newRemaining,
                            "periodStartAt" to newPeriodStart,
                            "createdAt" to createdAt,
                            "updatedAt" to now
                        )
                    )

                    currentPlan = newPlan
                    isPremiumUser = false
                    remainingChars = newRemaining
                    planPeriodStartAt = newPeriodStart
                } else {
                    currentPlan = savedPlan
                    isPremiumUser = savedPlan != "Free"
                    remainingChars = savedRemainingChars
                    planPeriodStartAt = savedPeriodStartAt
                }
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }

        userPlanListener = listener
        userRef.addValueEventListener(listener)
    }

    override fun onCleared() {
        super.onCleared()
        userPlanListener?.let {
            auth.currentUser?.uid?.let { uid ->
                rtdb.reference.child("users").child(uid).removeEventListener(it)
            }
        }
    }
}
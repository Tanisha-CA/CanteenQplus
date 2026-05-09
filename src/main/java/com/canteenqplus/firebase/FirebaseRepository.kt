package com.canteenqplus.firebase

import com.canteenqplus.models.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.tasks.await

/**
 * Central Firebase repository for all database and auth operations.
 * Uses Kotlin Flow for real-time listeners.
 */
object FirebaseRepository {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseDatabase by lazy { FirebaseDatabase.getInstance() }

    // ─── Auth ───────────────────────────────────────────────────────────────

    val currentUserId: String? get() = auth.currentUser?.uid
    val isLoggedIn: Boolean get() = auth.currentUser != null

    suspend fun login(email: String, password: String): Result<String> = runCatching {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        result.user?.uid ?: throw Exception("Login failed")
    }

    suspend fun signup(name: String, email: String, password: String): Result<String> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid = result.user?.uid ?: throw Exception("Signup failed")
        val user = UserModel(uid = uid, name = name, email = email)
        db.reference.child("users").child(uid).setValue(user).await()
        uid
    }

    fun logout() = auth.signOut()

    // ─── User ────────────────────────────────────────────────────────────────

    suspend fun getUser(uid: String): UserModel? {
        val snap = db.reference.child("users").child(uid).get().await()
        return snap.getValue(UserModel::class.java)
    }

    suspend fun updateFcmToken(uid: String, token: String) {
        db.reference.child("users").child(uid).child("fcmToken").setValue(token).await()
    }

    // ─── Queue Observation ───────────────────────────────────────────────────

    /**
     * Observe the shop queue state in real-time.
     */
    fun observeShopQueue(shopType: ShopType): Flow<ShopQueueModel> = callbackFlow {
        val ref = db.reference.child("shops").child(shopType.name.lowercase())
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val currentToken = snapshot.child("currentToken").getValue(Int::class.java) ?: 0
                val nextToken = snapshot.child("nextToken").getValue(Int::class.java) ?: 1
                val isOpen = snapshot.child("isOpen").getValue(Boolean::class.java) ?: true
                trySend(ShopQueueModel(currentToken, nextToken, isOpen))
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Observe a specific user's active token for a shop.
     */
    fun observeUserToken(uid: String, shopType: ShopType): Flow<TokenModel?> = callbackFlow {
        val ref = db.reference.child("activeTokens")
            .child(shopType.name.lowercase())
            .child(uid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val token = snapshot.getValue(TokenModel::class.java)
                trySend(token)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Observe the full queue list (for admin).
     */
    fun observeQueueList(shopType: ShopType): Flow<List<TokenModel>> = callbackFlow {
        val ref = db.reference.child("activeTokens").child(shopType.name.lowercase())
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<TokenModel>()
                for (child in snapshot.children) {
                    child.getValue(TokenModel::class.java)?.let { list.add(it) }
                }
                list.sortBy { it.tokenNumber }
                trySend(list)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    // ─── Token Generation ────────────────────────────────────────────────────

    /**
     * Atomically increment nextToken and assign to user.
     */
    suspend fun generateToken(
        uid: String,
        userName: String,
        shopType: ShopType,
        extraInfo: String = ""
    ): Result<TokenModel> = runCatching {
        val shopRef = db.reference.child("shops").child(shopType.name.lowercase())
        var assignedNumber = -1

        // Transaction to safely increment token counter
        kotlinx.coroutines.suspendCancellableCoroutine<Unit> { cont ->

            shopRef.runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val current = currentData.child("nextToken").getValue(Int::class.java) ?: 1
                    assignedNumber = current
                    currentData.child("nextToken").value = current + 1
                    return Transaction.success(currentData)
                }

                override fun onComplete(
                    error: DatabaseError?,
                    committed: Boolean,
                    snapshot: DataSnapshot?
                ) {
                    if (error != null) {
                        cont.resumeWith(Result.failure(error.toException()))

                    } else {
                        cont.resume(Unit) {}                    }
                }
            })

        }

        if (assignedNumber == -1) throw Exception("Token generation failed")

        val token = TokenModel(
            tokenNumber = assignedNumber,
            shopType = shopType.name,
            userId = uid,
            userName = userName,
            timestamp = System.currentTimeMillis(),
            status = TokenStatus.WAITING,
            extraInfo = extraInfo
        )

        // Store in active tokens
        db.reference.child("activeTokens")
            .child(shopType.name.lowercase())
            .child(uid)
            .setValue(token).await()

        token
    }

    // ─── Admin Operations ────────────────────────────────────────────────────

    /**
     * Advance to next token. Called by admin.
     */
    suspend fun advanceToNextToken(shopType: ShopType): Result<Int> = runCatching {
        val shopRef = db.reference.child("shops").child(shopType.name.lowercase())
        val snap = shopRef.get().await()
        val current = snap.child("currentToken").getValue(Int::class.java) ?: 0
        val next = current + 1
        shopRef.child("currentToken").setValue(next).await()

        // Mark old current token as COMPLETED in activeTokens
        val activeRef = db.reference.child("activeTokens").child(shopType.name.lowercase())
        val tokensSnap = activeRef.get().await()
        for (child in tokensSnap.children) {
            val token = child.getValue(TokenModel::class.java)
            if (token != null && token.tokenNumber == current) {
                child.ref.child("status").setValue(TokenStatus.COMPLETED.name).await()
                // Optionally remove after a delay
            }
        }
        next
    }

    /**
     * Mark a specific token as completed.
     */
    suspend fun markTokenCompleted(uid: String, shopType: ShopType): Result<Unit> = runCatching {
        db.reference.child("activeTokens")
            .child(shopType.name.lowercase())
            .child(uid)
            .child("status")
            .setValue(TokenStatus.COMPLETED.name).await()
    }

    /**
     * Reset entire queue for a shop (admin).
     */
    suspend fun resetQueue(shopType: ShopType): Result<Unit> = runCatching {
        val shopRef = db.reference.child("shops").child(shopType.name.lowercase())
        shopRef.child("currentToken").setValue(0).await()
        shopRef.child("nextToken").setValue(1).await()
        db.reference.child("activeTokens").child(shopType.name.lowercase()).removeValue().await()
    }

    /**
     * Validate admin credentials stored in Firebase.
     */
    suspend fun validateAdmin(email: String): Result<Boolean> = runCatching {
        val uid = auth.currentUser?.uid ?: throw Exception("Not logged in")
        val user = getUser(uid) ?: throw Exception("User not found")
        user.isAdmin
    }

    // ─── FCM Token Storage ───────────────────────────────────────────────────

    suspend fun storeFcmTokenForUser(uid: String, shopType: ShopType, userToken: Int, fcmToken: String) {
        db.reference.child("fcmMappings")
            .child(shopType.name.lowercase())
            .child(userToken.toString())
            .setValue(fcmToken).await()
    }

    /**
     * Get FCM tokens for users near a specific token number.
     * Used by Cloud Functions (server-side trigger).
     * This is a helper for local notification triggering in demo mode.
     */
    fun observeCurrentTokenForNotification(shopType: ShopType, myToken: Int): Flow<Int> = callbackFlow {
        val ref = db.reference.child("shops").child(shopType.name.lowercase()).child("currentToken")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val current = snapshot.getValue(Int::class.java) ?: 0
                trySend(current)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }
}

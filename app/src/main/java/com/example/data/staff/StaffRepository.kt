package com.example.data.staff

import android.content.Context
import android.util.Log
import com.example.R
import com.example.config.PharmacyConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private const val STAFF_REPO_TAG = "StaffRepository"
private const val SECONDARY_PROVISIONER_APP_NAME = "dawak-staff-provisioner"
private const val COLLECTION_STAFF = "staff"
private const val COLLECTION_STAFF_LOGIN = "staffLogin"
private const val COLLECTION_CHAT_SESSIONS = "chatSessions"

enum class StaffErrorCode {
    EMAIL_PASSWORD_DISABLED,
    DUPLICATE_PHONE,
    INVALID_PHONE,
    WEAK_PASSWORD,
    INVALID_CREDENTIALS,
    ACCOUNT_SUSPENDED,
    ACCOUNT_REPLACED,
    OUTSIDE_SHIFT,
    PERMISSION_DENIED,
    NETWORK_ERROR,
    WRONG_CURRENT_PASSWORD,
    NOT_SIGNED_IN,
    UNKNOWN
}

class StaffOperationException(
    val code: StaffErrorCode,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

class StaffRepository(
    private val context: Context,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    ),
    private val primaryAuth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val appContext = context.applicationContext

    private fun staffCollection() = db.collection(COLLECTION_STAFF)
    private fun staffLoginCollection() = db.collection(COLLECTION_STAFF_LOGIN)

    /**
     * Returns a secondary named FirebaseApp initialized with the exact same options as the default app.
     * Creating or rotating staff Firebase Auth accounts uses ONLY this secondary instance so the
     * owner's active session on the primary FirebaseAuth is NEVER affected or signed out.
     */
    private fun getOrInitSecondaryAuth(): FirebaseAuth {
        val secondaryApp = synchronized(SECONDARY_PROVISIONER_APP_NAME) {
            try {
                FirebaseApp.getInstance(SECONDARY_PROVISIONER_APP_NAME)
            } catch (_: IllegalStateException) {
                val defaultApp = FirebaseApp.getInstance()
                FirebaseApp.initializeApp(
                    appContext,
                    defaultApp.options,
                    SECONDARY_PROVISIONER_APP_NAME
                )
            }
        }
        return FirebaseAuth.getInstance(secondaryApp)
    }

    /**
     * Ensures the owner has a valid Firebase session + `/chatSessions/{uid}` pharmacist marker
     * so Firestore security rules recognize `isOwner()` cleanly before staff management calls.
     */
    suspend fun ensureOwnerFirestoreSession(ownerName: String): Result<String> {
        return try {
            val uid = primaryAuth.currentUser?.uid ?: run {
                val res = primaryAuth.signInAnonymously().await()
                res.user?.uid ?: throw StaffOperationException(
                    StaffErrorCode.NOT_SIGNED_IN,
                    "Unable to initialize owner session."
                )
            }
            val payload = mapOf(
                "uid" to uid,
                "phone" to PharmacyConfig.OWNER_PHONE,
                "name" to ownerName.trim().ifBlank { PharmacyConfig.OWNER_NAME }.take(120),
                "role" to "pharmacist",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_CHAT_SESSIONS).document(uid).set(payload).await()
            Result.success(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(STAFF_REPO_TAG, "Failed to ensure owner session", e)
            Result.failure(classifyError(e))
        }
    }

    /**
     * Realtime listener for all non-replaced staff members (owner dashboard).
     */
    fun observeAllStaff(limitCount: Long = 100L): Flow<List<StaffMember>> = callbackFlow {
        val bgExecutor = kotlinx.coroutines.Dispatchers.Default.asExecutor()
        val registration = staffCollection()
            .limit(limitCount)
            .addSnapshotListener(bgExecutor) { snapshot, error ->
                if (error != null) {
                    Log.w(STAFF_REPO_TAG, "observeAllStaff listener error: ${error.code}", error)
                    close(classifyError(error))
                    return@addSnapshotListener
                }
                val members = snapshot?.documents
                    ?.mapNotNull { parseStaffDocument(it) }
                    ?.filter { !it.replaced }
                    ?.sortedWith(
                        compareByDescending<StaffMember> { it.active }
                            .thenBy { it.role != StaffRole.MANAGER }
                            .thenByDescending { it.createdAtMillis }
                    )
                    .orEmpty()
                trySend(members)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Realtime listener for a single staff document (`staff/{uid}`) used while a staff member is signed in.
     * Emits null if the document is deleted or cannot be parsed.
     */
    fun observeStaffMember(uid: String): Flow<StaffMember?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }
        val bgExecutor = kotlinx.coroutines.Dispatchers.Default.asExecutor()
        val registration = staffCollection().document(uid)
            .addSnapshotListener(bgExecutor) { snapshot, error ->
                if (error != null) {
                    Log.w(STAFF_REPO_TAG, "observeStaffMember($uid) error: ${error.code}", error)
                    close(classifyError(error))
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    trySend(null)
                } else {
                    trySend(parseStaffDocument(snapshot))
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * Creates a new staff member:
     * 1. Validates Egyptian mobile number and checks no active/non-replaced duplicate exists.
     * 2. Reads `staffLogin/{hash}` to compute a non-colliding alias version (supports re-adding a phone cleanly).
     * 3. Creates the Firebase Auth user via the secondary named FirebaseApp (owner stays signed in).
     *    If Email/Password sign-in is disabled in Firebase, throws EMAIL_PASSWORD_DISABLED and writes NOTHING to Firestore.
     * 4. Immediately signs out the secondary FirebaseAuth.
     * 5. Writes `staff/{newUid}` and `staffLogin/{phoneHash}` to Firestore.
     */
    suspend fun createStaffMember(
        fullName: String,
        rawPhone: String,
        password: String,
        role: StaffRole,
        permissions: StaffPermissions,
        shift: StaffWorkShift,
        ownerName: String
    ): Result<StaffMember> {
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            return Result.failure(
                StaffOperationException(StaffErrorCode.UNKNOWN, "Name must be at least 2 characters.")
            )
        }
        val localPhone = StaffIdentityUtils.normalizeEgyptianLocalPhone(rawPhone)
            ?: return Result.failure(
                StaffOperationException(StaffErrorCode.INVALID_PHONE, "Invalid Egyptian mobile number.")
            )
        val e164Phone = StaffIdentityUtils.normalizeEgyptianE164(localPhone)
            ?: return Result.failure(
                StaffOperationException(StaffErrorCode.INVALID_PHONE, "Invalid Egyptian mobile number.")
            )
        if (localPhone == PharmacyConfig.OWNER_PHONE) {
            return Result.failure(
                StaffOperationException(StaffErrorCode.DUPLICATE_PHONE, "Owner phone cannot be added as staff.")
            )
        }
        if (password.length < 8) {
            return Result.failure(
                StaffOperationException(StaffErrorCode.WEAK_PASSWORD, "Password must be at least 8 characters.")
            )
        }

        return try {
            val ownerUid = ensureOwnerFirestoreSession(ownerName).getOrThrow()

            // Duplicate check against active/non-replaced staff in Firestore
            val existingSnap = staffCollection()
                .whereEqualTo("phone", localPhone)
                .get()
                .await()
            val hasDuplicate = existingSnap.documents.any { doc ->
                val replaced = doc.getBoolean("replaced") ?: false
                !replaced
            }
            if (hasDuplicate) {
                return Result.failure(
                    StaffOperationException(
                        StaffErrorCode.DUPLICATE_PHONE,
                        "A staff member with this phone number already exists."
                    )
                )
            }

            // Determine alias version (1 for brand new phones, or previous + 1 if previously replaced)
            val phoneHash = StaffIdentityUtils.phoneLookupHash(e164Phone)
            val loginDoc = staffLoginCollection().document(phoneHash).get().await()
            val prevVersion = (loginDoc.getLong("version") ?: 0L).toInt()
            var targetVersion = (prevVersion + 1).coerceAtLeast(1)

            val secondaryAuth = getOrInitSecondaryAuth()
            val createdUid = createSecondaryAuthUserWithRetry(
                secondaryAuth = secondaryAuth,
                e164Phone = e164Phone,
                initialVersion = targetVersion,
                password = password
            ) { resolvedVersion ->
                targetVersion = resolvedVersion
            }

            val cleanPerms = permissions.sanitized()
            val staffPayload = hashMapOf<String, Any>(
                "name" to cleanName.take(120),
                "phone" to localPhone,
                "role" to role.firestoreValue,
                "active" to true,
                "replaced" to false,
                "aliasVersion" to targetVersion,
                "perms" to cleanPerms.toFirestoreMap(),
                "shift" to shift.toFirestoreMap(),
                "createdBy" to ownerUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedBy" to ownerUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val loginPayload = hashMapOf<String, Any>(
                "version" to targetVersion,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(staffCollection().document(createdUid), staffPayload)
            batch.set(staffLoginCollection().document(phoneHash), loginPayload)
            batch.commit().await()

            val now = System.currentTimeMillis()
            Result.success(
                StaffMember(
                    uid = createdUid,
                    name = cleanName,
                    phone = localPhone,
                    role = role,
                    active = true,
                    replaced = false,
                    aliasVersion = targetVersion,
                    perms = cleanPerms,
                    shift = shift,
                    createdBy = ownerUid,
                    createdAtMillis = now,
                    updatedBy = ownerUid,
                    updatedAtMillis = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: StaffOperationException) {
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(STAFF_REPO_TAG, "createStaffMember failed", e)
            Result.failure(classifyError(e))
        }
    }

    /**
     * Updates a staff member's 12-boolean permission map (and optionally role).
     */
    suspend fun updatePermissions(
        uid: String,
        permissions: StaffPermissions,
        ownerName: String
    ): Result<Unit> {
        return try {
            val ownerUid = ensureOwnerFirestoreSession(ownerName).getOrThrow()
            val updates = mapOf(
                "perms" to permissions.sanitized().toFirestoreMap(),
                "updatedBy" to ownerUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            staffCollection().document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(STAFF_REPO_TAG, "updatePermissions($uid) failed", e)
            Result.failure(classifyError(e))
        }
    }

    /**
     * Updates a staff member's work shift schedule.
     */
    suspend fun updateShift(
        uid: String,
        shift: StaffWorkShift,
        ownerName: String
    ): Result<Unit> {
        return try {
            val ownerUid = ensureOwnerFirestoreSession(ownerName).getOrThrow()
            val updates = mapOf(
                "shift" to shift.toFirestoreMap(),
                "updatedBy" to ownerUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            staffCollection().document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(STAFF_REPO_TAG, "updateShift($uid) failed", e)
            Result.failure(classifyError(e))
        }
    }

    /**
     * Suspends or reactivates a staff member.
     */
    suspend fun setStaffActive(
        uid: String,
        active: Boolean,
        ownerName: String
    ): Result<Unit> {
        return try {
            val ownerUid = ensureOwnerFirestoreSession(ownerName).getOrThrow()
            val updates = mapOf(
                "active" to active,
                "updatedBy" to ownerUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            staffCollection().document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(STAFF_REPO_TAG, "setStaffActive($uid, $active) failed", e)
            Result.failure(classifyError(e))
        }
    }

    /**
     * Owner-only password reset using versioned synthetic email rotation:
     * 1. Increments version (v2, v3, ...).
     * 2. Creates a fresh Firebase Auth user via the secondary named FirebaseApp (owner stays logged in).
     * 3. Writes `staff/{newUid}` with identical profile/perms/shift and `aliasVersion = nextVersion`.
     * 4. Marks old `staff/{oldUid}` as `replaced = true, active = false` (kicks out old session live).
     * 5. Updates `staffLogin/{sha256(e164Phone)}` to `version = nextVersion`.
     */
    suspend fun resetStaffPassword(
        member: StaffMember,
        newPassword: String,
        ownerName: String
    ): Result<StaffMember> {
        if (newPassword.length < 8) {
            return Result.failure(
                StaffOperationException(StaffErrorCode.WEAK_PASSWORD, "Password must be at least 8 characters.")
            )
        }
        val localPhone = StaffIdentityUtils.normalizeEgyptianLocalPhone(member.phone)
            ?: return Result.failure(
                StaffOperationException(StaffErrorCode.INVALID_PHONE, "Invalid phone number.")
            )
        val e164Phone = StaffIdentityUtils.normalizeEgyptianE164(localPhone)
            ?: return Result.failure(
                StaffOperationException(StaffErrorCode.INVALID_PHONE, "Invalid phone number.")
            )

        return try {
            val ownerUid = ensureOwnerFirestoreSession(ownerName).getOrThrow()
            val phoneHash = StaffIdentityUtils.phoneLookupHash(e164Phone)
            val loginSnap = staffLoginCollection().document(phoneHash).get().await()
            val storedVersion = (loginSnap.getLong("version") ?: member.aliasVersion.toLong()).toInt()
            var nextVersion = maxOf(member.aliasVersion, storedVersion) + 1

            val secondaryAuth = getOrInitSecondaryAuth()
            val newUid = createSecondaryAuthUserWithRetry(
                secondaryAuth = secondaryAuth,
                e164Phone = e164Phone,
                initialVersion = nextVersion,
                password = newPassword
            ) { resolvedVersion ->
                nextVersion = resolvedVersion
            }

            val createdAtValue: Any = if (member.createdAtMillis > 0L) {
                Timestamp(member.createdAtMillis / 1000L, ((member.createdAtMillis % 1000L) * 1_000_000L).toInt())
            } else {
                FieldValue.serverTimestamp()
            }

            val newStaffDoc = hashMapOf<String, Any>(
                "name" to member.name.trim().take(120),
                "phone" to localPhone,
                "role" to member.role.firestoreValue,
                "active" to member.active,
                "replaced" to false,
                "aliasVersion" to nextVersion,
                "perms" to member.perms.sanitized().toFirestoreMap(),
                "shift" to member.shift.toFirestoreMap(),
                "createdBy" to member.createdBy.ifBlank { ownerUid },
                "createdAt" to createdAtValue,
                "updatedBy" to ownerUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val oldStaffUpdates = mapOf(
                "active" to false,
                "replaced" to true,
                "updatedBy" to ownerUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val loginPayload = mapOf(
                "version" to nextVersion,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(staffCollection().document(newUid), newStaffDoc)
            batch.update(staffCollection().document(member.uid), oldStaffUpdates)
            batch.set(staffLoginCollection().document(phoneHash), loginPayload, SetOptions.merge())
            batch.commit().await()

            Result.success(
                member.copy(
                    uid = newUid,
                    aliasVersion = nextVersion,
                    replaced = false,
                    updatedBy = ownerUid,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: StaffOperationException) {
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(STAFF_REPO_TAG, "resetStaffPassword(${member.uid}) failed", e)
            Result.failure(classifyError(e))
        }
    }

    /**
     * Staff login via phone + password:
     * 1. Reads `staffLogin/{sha256(e164Phone)}` for active version (defaults to 1).
     * 2. Signs into primary FirebaseAuth with synthetic email `+20xxxxxxxxxx.v{version}@staff.dawak.app`.
     * 3. Fetches `staff/{uid}` and verifies `active == true`, `replaced != true`, and shift window.
     * 4. Syncs `/chatSessions/{uid}` so staff with `chat_view`/`chat_reply` can work seamlessly.
     */
    suspend fun signInAsStaff(rawPhone: String, password: String): Result<StaffMember> {
        val localPhone = StaffIdentityUtils.normalizeEgyptianLocalPhone(rawPhone)
            ?: return Result.failure(
                StaffOperationException(StaffErrorCode.INVALID_PHONE, "Invalid Egyptian mobile number.")
            )
        val e164Phone = StaffIdentityUtils.normalizeEgyptianE164(localPhone)
            ?: return Result.failure(
                StaffOperationException(StaffErrorCode.INVALID_PHONE, "Invalid Egyptian mobile number.")
            )
        if (password.isBlank()) {
            return Result.failure(
                StaffOperationException(StaffErrorCode.INVALID_CREDENTIALS, "Password is required.")
            )
        }

        return try {
            val phoneHash = StaffIdentityUtils.phoneLookupHash(e164Phone)
            val version = try {
                val snap = staffLoginCollection().document(phoneHash).get().await()
                (snap.getLong("version") ?: 1L).toInt().coerceAtLeast(1)
            } catch (e: Exception) {
                Log.w(STAFF_REPO_TAG, "staffLogin lookup fallback to v1: ${e.message}")
                1
            }

            val email = StaffIdentityUtils.syntheticEmail(e164Phone, version)
            val authResult = primaryAuth.signInWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid
                ?: throw StaffOperationException(StaffErrorCode.INVALID_CREDENTIALS, "Sign-in returned null user.")

            val staffSnap = staffCollection().document(uid).get().await()
            val staffMember = parseStaffDocument(staffSnap)
            if (staffMember == null) {
                primaryAuth.signOut()
                return Result.failure(
                    StaffOperationException(StaffErrorCode.INVALID_CREDENTIALS, "Staff profile not found.")
                )
            }
            if (staffMember.replaced) {
                primaryAuth.signOut()
                return Result.failure(
                    StaffOperationException(StaffErrorCode.ACCOUNT_REPLACED, "Password was reset by the owner.")
                )
            }
            if (!staffMember.active) {
                primaryAuth.signOut()
                return Result.failure(
                    StaffOperationException(StaffErrorCode.ACCOUNT_SUSPENDED, "Account is suspended.")
                )
            }
            if (!staffMember.shift.isWithinShiftNow()) {
                primaryAuth.signOut()
                return Result.failure(
                    StaffOperationException(StaffErrorCode.OUTSIDE_SHIFT, "Outside your scheduled work shift.")
                )
            }

            // Best-effort chat session doc sync for staff
            syncStaffChatSession(staffMember)

            Result.success(staffMember)
        } catch (e: CancellationException) {
            throw e
        } catch (e: StaffOperationException) {
            Result.failure(e)
        } catch (e: Exception) {
            Log.w(STAFF_REPO_TAG, "signInAsStaff failed", e)
            Result.failure(classifyError(e))
        }
    }

    /**
     * Restores an active staff session on app relaunch if the current FirebaseAuth user
     * is an email/password staff user (`@staff.dawak.app`).
     */
    suspend fun restoreActiveStaffSession(): Result<StaffMember?> {
        val user = primaryAuth.currentUser ?: return Result.success(null)
        val email = user.email.orEmpty()
        if (!email.endsWith("@staff.dawak.app", ignoreCase = true)) {
            return Result.success(null)
        }
        return try {
            val snap = staffCollection().document(user.uid).get().await()
            val member = parseStaffDocument(snap)
            if (member == null || member.replaced || !member.active || !member.shift.isWithinShiftNow()) {
                primaryAuth.signOut()
                Result.success(null)
            } else {
                syncStaffChatSession(member)
                Result.success(member)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(STAFF_REPO_TAG, "restoreActiveStaffSession failed", e)
            Result.failure(classifyError(e))
        }
    }

    /**
     * Allows a currently signed-in staff member to change their own password via Firebase Auth
     * `reauthenticate` + `updatePassword`. Passwords are never stored anywhere.
     */
    suspend fun changeOwnStaffPassword(
        currentPassword: String,
        newPassword: String
    ): Result<Unit> {
        if (newPassword.length < 8) {
            return Result.failure(
                StaffOperationException(StaffErrorCode.WEAK_PASSWORD, "New password must be at least 8 characters.")
            )
        }
        val user = primaryAuth.currentUser
        val email = user?.email
        if (user == null || email.isNullOrBlank() || !email.endsWith("@staff.dawak.app", ignoreCase = true)) {
            return Result.failure(
                StaffOperationException(StaffErrorCode.NOT_SIGNED_IN, "No active staff session.")
            )
        }
        return try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(STAFF_REPO_TAG, "changeOwnStaffPassword failed", e)
            val err = if (e is FirebaseAuthException && (
                    e.errorCode == "ERROR_WRONG_PASSWORD" ||
                        e.errorCode == "ERROR_INVALID_CREDENTIAL"
                    )
            ) {
                StaffOperationException(StaffErrorCode.WRONG_CURRENT_PASSWORD, "Current password is incorrect.", e)
            } else {
                classifyError(e)
            }
            Result.failure(err)
        }
    }

    fun signOutStaff() {
        try {
            primaryAuth.signOut()
        } catch (e: Exception) {
            Log.w(STAFF_REPO_TAG, "signOutStaff warning: ${e.message}")
        }
    }

    private suspend fun syncStaffChatSession(member: StaffMember) {
        try {
            val payload = mapOf(
                "uid" to member.uid,
                "phone" to member.phone,
                "name" to member.name.trim().ifBlank { "Staff" }.take(120),
                "role" to "pharmacist",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_CHAT_SESSIONS).document(member.uid).set(payload).await()
        } catch (e: Exception) {
            Log.w(STAFF_REPO_TAG, "syncStaffChatSession non-fatal error: ${e.message}")
        }
    }

    private suspend fun createSecondaryAuthUserWithRetry(
        secondaryAuth: FirebaseAuth,
        e164Phone: String,
        initialVersion: Int,
        password: String,
        onResolvedVersion: (Int) -> Unit
    ): String {
        var version = initialVersion.coerceAtLeast(1)
        var attempts = 0
        while (attempts < 4) {
            val email = StaffIdentityUtils.syntheticEmail(e164Phone, version)
            try {
                val authRes = secondaryAuth.createUserWithEmailAndPassword(email, password).await()
                val createdUid = authRes.user?.uid
                    ?: throw StaffOperationException(StaffErrorCode.UNKNOWN, "Auth returned null user.")
                // Immediately sign out secondary app so no stale session remains
                try {
                    secondaryAuth.signOut()
                } catch (_: Exception) {
                }
                onResolvedVersion(version)
                return createdUid
            } catch (e: FirebaseAuthException) {
                if (e.errorCode == "ERROR_EMAIL_ALREADY_IN_USE") {
                    version++
                    attempts++
                    continue
                }
                throw classifyError(e)
            }
        }
        throw StaffOperationException(
            StaffErrorCode.DUPLICATE_PHONE,
            "Unable to allocate unique staff login alias."
        )
    }

    private fun parseStaffDocument(doc: DocumentSnapshot): StaffMember? {
        if (!doc.exists()) return null
        val name = doc.getString("name")?.trim().orEmpty()
        val phone = doc.getString("phone")?.trim().orEmpty()
        if (name.isBlank() && phone.isBlank()) return null
        val role = StaffRole.fromFirestore(doc.getString("role"))
        val active = doc.getBoolean("active") ?: true
        val replaced = doc.getBoolean("replaced") ?: false
        val aliasVersion = (doc.getLong("aliasVersion") ?: 1L).toInt().coerceAtLeast(1)
        val perms = StaffPermissions.fromFirestoreMap(doc.get("perms") as? Map<*, *>)
        val shift = StaffWorkShift.fromFirestoreMap(doc.get("shift") as? Map<*, *>)
        val createdBy = doc.getString("createdBy").orEmpty()
        val updatedBy = doc.getString("updatedBy").orEmpty()
        val createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
        val updatedAtMillis = doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0L

        return StaffMember(
            uid = doc.id,
            name = name,
            phone = phone,
            role = role,
            active = active,
            replaced = replaced,
            aliasVersion = aliasVersion,
            perms = perms,
            shift = shift,
            createdBy = createdBy,
            createdAtMillis = createdAtMillis,
            updatedBy = updatedBy,
            updatedAtMillis = updatedAtMillis
        )
    }

    private fun classifyError(e: Throwable): StaffOperationException {
        if (e is StaffOperationException) return e
        if (e is FirebaseNetworkException) {
            return StaffOperationException(StaffErrorCode.NETWORK_ERROR, "Network error.", e)
        }
        if (e is FirebaseAuthException) {
            val code = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> StaffErrorCode.EMAIL_PASSWORD_DISABLED
                "ERROR_EMAIL_ALREADY_IN_USE" -> StaffErrorCode.DUPLICATE_PHONE
                "ERROR_WEAK_PASSWORD" -> StaffErrorCode.WEAK_PASSWORD
                "ERROR_INVALID_CREDENTIAL",
                "ERROR_WRONG_PASSWORD",
                "ERROR_USER_NOT_FOUND",
                "ERROR_INVALID_EMAIL" -> StaffErrorCode.INVALID_CREDENTIALS
                "ERROR_USER_DISABLED" -> StaffErrorCode.ACCOUNT_SUSPENDED
                "ERROR_NETWORK_REQUEST_FAILED" -> StaffErrorCode.NETWORK_ERROR
                else -> StaffErrorCode.UNKNOWN
            }
            return StaffOperationException(code, e.localizedMessage ?: e.errorCode, e)
        }
        if (e is FirebaseFirestoreException) {
            val code = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> StaffErrorCode.PERMISSION_DENIED
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> StaffErrorCode.NETWORK_ERROR
                else -> StaffErrorCode.UNKNOWN
            }
            return StaffOperationException(code, e.localizedMessage ?: e.code.name, e)
        }
        return StaffOperationException(StaffErrorCode.UNKNOWN, e.localizedMessage ?: "Unexpected error", e)
    }
}

package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.CourtLevel
import com.example.model.DocumentKind
import com.example.model.LegalBookmark
import com.example.model.LegalDocumentRecord
import com.example.model.LegalMatter
import com.example.model.LegalReminder
import com.example.model.MatterStatus
import com.example.model.NyayaLanguage
import com.example.model.ReminderSource
import com.example.model.TrackedCase
import com.example.model.UserProfile
import com.example.model.mapOfNonNull
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class NyayaFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String?,
        defaultLanguage: NyayaLanguage
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "NYAYA User" }.take(100)
                val safeEmail = email?.trim()?.take(150)?.takeIf { it.isNotEmpty() }
                val payload = mapOfNonNull(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "preferredLanguage" to defaultLanguage.code,
                    "jurisdictionState" to "Tamil Nadu",
                    "hearingRemindersEnabled" to true,
                    "caseStatusAlertsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfilePreferences(
        preferredLanguage: NyayaLanguage? = null,
        jurisdictionState: String? = null,
        hearingRemindersEnabled: Boolean? = null,
        caseStatusAlertsEnabled: Boolean? = null
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val updates = mapOfNonNull(
                "preferredLanguage" to preferredLanguage?.code,
                "jurisdictionState" to jurisdictionState?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "hearingRemindersEnabled" to hearingRemindersEnabled,
                "caseStatusAlertsEnabled" to caseStatusAlertsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CONVERSATIONS & MESSAGES ---

    fun observeConversations(userId: String): Flow<List<Conversation>> =
        observeSubcollection(
            userId = userId,
            collection = "conversations",
            clazz = Conversation::class.java
        )

    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        require(userId.isNotBlank() && conversationId.isNotBlank())
        val path = "users/$userId/conversations/$conversationId/messages"
        emitAll(
            userDoc(userId)
                .collection("conversations")
                .document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createConversation(
        title: String,
        topic: String,
        language: NyayaLanguage,
        firstMessagePreview: String
    ): Result<String> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("conversations").document()
            val payload = mapOfNonNull(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Legal Consultation" }.take(200),
                "topic" to topic.trim().ifBlank { "General" }.take(80),
                "languageCode" to language.code,
                "messageCount" to 0L,
                "lastMessagePreview" to firstMessagePreview.trim().take(500).takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessageAndUpdateConversation(
        conversationId: String,
        role: String,
        text: String,
        language: NyayaLanguage,
        newMessageCount: Long
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank())
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOfNonNull(
                    "userId" to uid,
                    "role" to role,
                    "text" to text.trim().ifBlank { "(empty)" }.take(20000),
                    "languageCode" to language.code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                convRef,
                mapOfNonNull(
                    "languageCode" to language.code,
                    "messageCount" to newMessageCount.coerceIn(0L, 1000L),
                    "lastMessagePreview" to text.trim().take(480),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversationSummary(conversationId: String, summary: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank())
            userDoc(uid).collection("conversations").document(conversationId).update(
                mapOf(
                    "summary" to summary.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> =
        deleteSubdocument("conversations", conversationId)

    // --- LEGAL MATTERS ---

    fun observeMatters(userId: String): Flow<List<LegalMatter>> =
        observeSubcollection(userId, "matters", LegalMatter::class.java)

    suspend fun createMatter(matter: LegalMatter): Result<String> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matters"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("matters").document()
            val payload = mapOfNonNull(
                "userId" to uid,
                "title" to matter.title.trim().ifBlank { "Untitled Matter" }.take(200),
                "category" to matter.category.trim().ifBlank { "General" }.take(80),
                "jurisdiction" to matter.jurisdiction.trim().ifBlank { "Tamil Nadu" }.take(100),
                "status" to MatterStatus.fromCode(matter.status).name,
                "description" to matter.description.trim().ifBlank { "Details pending" }.take(8000),
                "parties" to matter.parties?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                "applicableLaws" to matter.applicableLaws?.trim()?.take(4000)?.takeIf { it.isNotEmpty() },
                "strengths" to matter.strengths?.trim()?.take(4000)?.takeIf { it.isNotEmpty() },
                "weaknesses" to matter.weaknesses?.trim()?.take(4000)?.takeIf { it.isNotEmpty() },
                "nextSteps" to matter.nextSteps?.trim()?.take(4000)?.takeIf { it.isNotEmpty() },
                "personalNotes" to matter.personalNotes?.trim()?.take(8000)?.takeIf { it.isNotEmpty() },
                "timelineEntries" to matter.timelineEntries.take(30),
                "evidenceChecklist" to matter.evidenceChecklist.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMatter(
        matterId: String,
        status: MatterStatus? = null,
        personalNotes: String? = null,
        timelineEntries: List<String>? = null,
        evidenceChecklist: List<String>? = null
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matters/$matterId"
        return try {
            val uid = requireUserId()
            require(matterId.isNotBlank())
            val updates = mapOfNonNull(
                "status" to status?.name,
                "personalNotes" to personalNotes?.trim()?.take(8000),
                "timelineEntries" to timelineEntries?.take(30),
                "evidenceChecklist" to evidenceChecklist?.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("matters").document(matterId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatter(matterId: String): Result<Unit> =
        deleteSubdocument("matters", matterId)

    // --- TRACKED COURT CASES ---

    fun observeTrackedCases(userId: String): Flow<List<TrackedCase>> =
        observeSubcollection(userId, "trackedCases", TrackedCase::class.java)

    suspend fun createTrackedCase(trackedCase: TrackedCase): Result<String> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trackedCases"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("trackedCases").document()
            val payload = mapOfNonNull(
                "userId" to uid,
                "cnrNumber" to trackedCase.cnrNumber?.trim()?.take(32)?.takeIf { it.isNotEmpty() },
                "caseNumber" to trackedCase.caseNumber.trim().ifBlank { "Pending Number" }.take(64),
                "caseTitle" to trackedCase.caseTitle.trim().ifBlank { "Untitled Case" }.take(250),
                "courtName" to trackedCase.courtName.trim().ifBlank { "Indian Court" }.take(200),
                "courtLevel" to CourtLevel.fromCode(trackedCase.courtLevel).name,
                "caseType" to trackedCase.caseType?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                "petitioner" to trackedCase.petitioner?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "respondent" to trackedCase.respondent?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "advocateName" to trackedCase.advocateName?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                "filingDate" to trackedCase.filingDate?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                "nextHearingDate" to trackedCase.nextHearingDate?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                "currentStatus" to trackedCase.currentStatus.trim().ifBlank { "Pending" }.take(150),
                "currentStage" to trackedCase.currentStage?.trim()?.take(150)?.takeIf { it.isNotEmpty() },
                "officialSourceUrl" to trackedCase.officialSourceUrl.trim().ifBlank { "https://services.ecourts.gov.in/" }.take(500),
                "verificationNote" to trackedCase.verificationNote?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                "lastVerifiedAtText" to trackedCase.lastVerifiedAtText?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                "availableOrdersSummary" to trackedCase.availableOrdersSummary?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                "timelineLogs" to trackedCase.timelineLogs.take(50),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTrackedCase(
        caseId: String,
        nextHearingDate: String?,
        currentStatus: String,
        currentStage: String?,
        verificationNote: String?,
        lastVerifiedAtText: String?,
        availableOrdersSummary: String?,
        timelineLogs: List<String>
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/trackedCases/$caseId"
        return try {
            val uid = requireUserId()
            require(caseId.isNotBlank())
            val updates = mapOfNonNull(
                "nextHearingDate" to nextHearingDate?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
                "currentStatus" to currentStatus.trim().ifBlank { "Updated" }.take(150),
                "currentStage" to currentStage?.trim()?.take(150)?.takeIf { it.isNotEmpty() },
                "verificationNote" to verificationNote?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                "lastVerifiedAtText" to lastVerifiedAtText?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                "availableOrdersSummary" to availableOrdersSummary?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                "timelineLogs" to timelineLogs.take(50),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("trackedCases").document(caseId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrackedCase(caseId: String): Result<Unit> =
        deleteSubdocument("trackedCases", caseId)

    // --- DOCUMENTS & DRAFTS ---

    fun observeDocuments(userId: String): Flow<List<LegalDocumentRecord>> =
        observeSubcollection(userId, "documents", LegalDocumentRecord::class.java)

    suspend fun saveDocumentRecord(record: LegalDocumentRecord): Result<String> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("documents").document()
            val payload = mapOfNonNull(
                "userId" to uid,
                "title" to record.title.trim().ifBlank { "Untitled Document" }.take(200),
                "kind" to DocumentKind.fromCode(record.kind).name,
                "documentType" to record.documentType.trim().ifBlank { "Legal Document" }.take(100),
                "sourceFileName" to record.sourceFileName?.trim()?.take(255)?.takeIf { it.isNotEmpty() },
                "extractedOrDraftText" to record.extractedOrDraftText.trim().ifBlank { "Empty" }.take(30000),
                "summary" to record.summary?.trim()?.take(8000)?.takeIf { it.isNotEmpty() },
                "identifiedSections" to record.identifiedSections?.trim()?.take(4000)?.takeIf { it.isNotEmpty() },
                "risksAndDeadlines" to record.risksAndDeadlines?.trim()?.take(4000)?.takeIf { it.isNotEmpty() },
                "questionsForAdvocate" to record.questionsForAdvocate?.trim()?.take(4000)?.takeIf { it.isNotEmpty() },
                "draftVerifiedDisclaimer" to record.draftVerifiedDisclaimer,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDraftText(docId: String, title: String, draftText: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            userDoc(uid).collection("documents").document(docId).update(
                mapOf(
                    "title" to title.trim().ifBlank { "Legal Draft" }.take(200),
                    "extractedOrDraftText" to draftText.trim().ifBlank { "Draft" }.take(30000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocumentRecord(docId: String): Result<Unit> =
        deleteSubdocument("documents", docId)

    // --- REMINDERS & NOTIFICATIONS ---

    fun observeReminders(userId: String): Flow<List<LegalReminder>> =
        observeSubcollection(userId, "reminders", LegalReminder::class.java)

    suspend fun createReminder(reminder: LegalReminder): Result<String> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("reminders").document()
            val payload = mapOfNonNull(
                "userId" to uid,
                "title" to reminder.title.trim().ifBlank { "Legal Reminder" }.take(200),
                "notes" to reminder.notes?.trim()?.take(1000)?.takeIf { it.isNotEmpty() },
                "dueDateText" to reminder.dueDateText.trim().ifBlank { "Upcoming" }.take(40),
                "sourceType" to ReminderSource.fromCode(reminder.sourceType).name,
                "linkedCaseId" to reminder.linkedCaseId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
                "completed" to reminder.completed,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            require(reminderId.isNotBlank())
            userDoc(uid).collection("reminders").document(reminderId).update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> =
        deleteSubdocument("reminders", reminderId)

    // --- BOOKMARKS ---

    fun observeBookmarks(userId: String): Flow<List<LegalBookmark>> =
        observeSubcollection(userId, "bookmarks", LegalBookmark::class.java)

    suspend fun createBookmark(bookmark: LegalBookmark): Result<String> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("bookmarks").document()
            val payload = mapOfNonNull(
                "userId" to uid,
                "bookmarkType" to bookmark.bookmarkType,
                "title" to bookmark.title.trim().ifBlank { "Legal Reference" }.take(250),
                "subtitle" to bookmark.subtitle?.trim()?.take(250)?.takeIf { it.isNotEmpty() },
                "citationOrAct" to bookmark.citationOrAct.trim().ifBlank { "India Code" }.take(200),
                "summary" to bookmark.summary.trim().ifBlank { "Saved legal reference" }.take(4000),
                "officialUrl" to bookmark.officialUrl.trim().ifBlank { "https://www.indiacode.nic.in/" }.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBookmark(bookmarkId: String): Result<Unit> =
        deleteSubdocument("bookmarks", bookmarkId)

    // --- EXPORT & ACCOUNT DATA DELETION ---

    suspend fun exportAllUserDataJson(): Result<String> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val resolvedUid = requireUserId()
            val root = JSONObject()
            val profileSnap = userDoc(resolvedUid).get().await()
            root.put("profile", mapToJsonObject(profileSnap.data ?: emptyMap<String, Any?>()))

            val convSnaps = userDoc(resolvedUid).collection("conversations").get().await()
            val convArr = JSONArray()
            for (conv in convSnaps.documents) {
                val obj = mapToJsonObject(conv.data ?: emptyMap<String, Any?>())
                obj.put("_docId", conv.id)
                val msgSnaps = conv.reference.collection("messages")
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .get()
                    .await()
                val msgArr = JSONArray()
                for (msg in msgSnaps.documents) {
                    val mObj = mapToJsonObject(msg.data ?: emptyMap<String, Any?>())
                    mObj.put("_docId", msg.id)
                    msgArr.put(mObj)
                }
                obj.put("messages", msgArr)
                convArr.put(obj)
            }
            root.put("conversations", convArr)

            for (sub in listOf("matters", "trackedCases", "documents", "reminders", "bookmarks")) {
                val snaps = userDoc(resolvedUid).collection(sub).get().await()
                val arr = JSONArray()
                for (doc in snaps.documents) {
                    val obj = mapToJsonObject(doc.data ?: emptyMap<String, Any?>())
                    obj.put("_docId", doc.id)
                    arr.put(obj)
                }
                root.put(sub, arr)
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val resolvedUid = requireUserId()
            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()

            val convs = userDoc(resolvedUid).collection("conversations").get().await()
            for (conv in convs.documents) {
                val msgs = conv.reference.collection("messages").get().await()
                for (msg in msgs.documents) refsToDelete.add(msg.reference)
                refsToDelete.add(conv.reference)
            }
            for (sub in listOf("matters", "trackedCases", "documents", "reminders", "bookmarks")) {
                val snaps = userDoc(resolvedUid).collection(sub).get().await()
                for (doc in snaps.documents) refsToDelete.add(doc.reference)
            }
            refsToDelete.add(userDoc(resolvedUid))

            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { ref -> batch.delete(ref) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun mapToJsonObject(data: Map<*, *>): JSONObject {
        val obj = JSONObject()
        for ((k, v) in data) {
            val key = k?.toString() ?: continue
            obj.put(key, sanitizeForJson(v))
        }
        return obj
    }

    private fun sanitizeForJson(value: Any?): Any {
        val isoFormatter = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        return when (value) {
            null -> JSONObject.NULL
            is com.google.firebase.Timestamp -> isoFormatter.format(value.toDate())
            is java.util.Date -> isoFormatter.format(value)
            is Map<*, *> -> mapToJsonObject(value)
            is Iterable<*> -> JSONArray().apply {
                for (item in value) put(sanitizeForJson(item))
            }
            is Number, is Boolean, is String -> value
            else -> value.toString()
        }
    }

    // --- HELPERS ---

    private fun <T> observeSubcollection(
        userId: String,
        collection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/$collection"
        emitAll(
            userDoc(userId)
                .collection(collection)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private suspend fun deleteSubdocument(collection: String, docId: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            userDoc(uid).collection(collection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) {
            throw error
        }
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, operationType, path)
        }
    }
}

package com.example.importer

import android.content.Context
import android.util.Log
import com.example.R
import com.example.config.PharmacyConfig
import com.example.data.chat.ChatSenderRole
import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.util.SearchNormalizer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

enum class BulkImportStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    QUOTA_REACHED,
    ERROR
}

data class BulkMedicinesImportState(
    val availableCsvFiles: List<String> = emptyList(),
    val selectedFileName: String = "medicines_part1.csv",
    val status: BulkImportStatus = BulkImportStatus.IDLE,
    val processedRows: Int = 0,
    val totalRows: Int = 0,
    val importedCount: Int = 0,
    val skippedCount: Int = 0,
    val failedCount: Int = 0,
    val errorCode: String? = null,
    val errorDetails: String? = null,
    val errorMessageAr: String? = null,
    val errorMessageEn: String? = null
) {
    val canStart: Boolean
        get() = status == BulkImportStatus.IDLE ||
            status == BulkImportStatus.COMPLETED ||
            (status != BulkImportStatus.RUNNING && processedRows == 0)

    val canPause: Boolean
        get() = status == BulkImportStatus.RUNNING

    val canResume: Boolean
        get() = (status == BulkImportStatus.PAUSED ||
            status == BulkImportStatus.QUOTA_REACHED ||
            status == BulkImportStatus.ERROR ||
            (status == BulkImportStatus.IDLE && processedRows in 1 until totalRows)) &&
            processedRows < totalRows && totalRows > 0
}

data class CleanedMedicineCsvRow(
    val rowIndex: Int, // 0-based index among data rows
    val code: String,
    val nameAr: String,
    val nameEn: String,
    val price: Double,
    val isValid: Boolean,
    val skipReason: String = ""
)

data class ParsedBulkMedicineCsv(
    val fileName: String,
    val totalDataRows: Int,
    val rows: List<CleanedMedicineCsvRow>
)

data class MedicinesPageResult(
    val items: List<ProductEntity>,
    val lastSnapshot: DocumentSnapshot?,
    val hasMore: Boolean
)

class BulkMedicinesImportManager(
    context: Context,
    private val firestore: FirebaseFirestore? = runCatching {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull(),
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        // One-time reset of medicines_part1.csv progress back to 0 as requested
        if (!prefs.getBoolean(KEY_ONE_TIME_RESET_PART1_V2, false)) {
            resetProgressInternal("medicines_part1.csv")
            prefs.edit().putBoolean(KEY_ONE_TIME_RESET_PART1_V2, true).apply()
        }
    }

    fun listAssetCsvFiles(): List<String> {
        val all = runCatching {
            appContext.assets.list("")?.filter { it.endsWith(".csv", ignoreCase = true) }.orEmpty()
        }.getOrDefault(emptyList())
        return all.sortedWith(
            compareBy<String> { !it.startsWith("medicines_part", ignoreCase = true) }
                .thenBy { it.lowercase(Locale.ROOT) }
        )
    }

    fun resetProgress(fileName: String): BulkMedicinesImportState {
        resetProgressInternal(fileName)
        return loadSavedState(fileName)
    }

    private fun resetProgressInternal(fileName: String) {
        val defaultTotal = if (fileName.equals("medicines_part1.csv", ignoreCase = true)) 9712 else 0
        prefs.edit()
            .putString(KEY_ACTIVE_FILE, fileName)
            .putInt(fileKey(fileName, KEY_LAST_ROW_INDEX), 0)
            .putInt(fileKey(fileName, KEY_TOTAL_ROWS), defaultTotal)
            .putInt(fileKey(fileName, KEY_IMPORTED_COUNT), 0)
            .putInt(fileKey(fileName, KEY_SKIPPED_COUNT), 0)
            .putInt(fileKey(fileName, KEY_FAILED_COUNT), 0)
            .putString(fileKey(fileName, KEY_STATUS), BulkImportStatus.IDLE.name)
            .remove(fileKey(fileName, KEY_ERROR_CODE))
            .remove(fileKey(fileName, KEY_ERROR_DETAILS))
            .apply()
    }

    fun loadSavedState(fileName: String? = null): BulkMedicinesImportState {
        val files = listAssetCsvFiles()
        val resolvedFile = fileName
            ?: prefs.getString(KEY_ACTIVE_FILE, null)?.takeIf { it in files }
            ?: files.firstOrNull { it.equals("medicines_part1.csv", ignoreCase = true) }
            ?: files.firstOrNull()
            ?: "medicines_part1.csv"

        val defaultTotal = if (resolvedFile.equals("medicines_part1.csv", ignoreCase = true)) 9712 else 0
        val savedProcessed = prefs.getInt(fileKey(resolvedFile, KEY_LAST_ROW_INDEX), 0).coerceAtLeast(0)
        val savedTotal = prefs.getInt(fileKey(resolvedFile, KEY_TOTAL_ROWS), defaultTotal).coerceAtLeast(defaultTotal)
        val savedImported = prefs.getInt(fileKey(resolvedFile, KEY_IMPORTED_COUNT), 0).coerceAtLeast(0)
        val savedSkipped = prefs.getInt(fileKey(resolvedFile, KEY_SKIPPED_COUNT), 0).coerceAtLeast(0)
        val savedFailed = prefs.getInt(fileKey(resolvedFile, KEY_FAILED_COUNT), 0).coerceAtLeast(0)
        val savedErrCode = prefs.getString(fileKey(resolvedFile, KEY_ERROR_CODE), null)
        val savedErrDetails = prefs.getString(fileKey(resolvedFile, KEY_ERROR_DETAILS), null)

        val rawStatus = prefs.getString(fileKey(resolvedFile, KEY_STATUS), BulkImportStatus.IDLE.name)
        val savedStatus = runCatching { BulkImportStatus.valueOf(rawStatus ?: BulkImportStatus.IDLE.name) }
            .getOrDefault(BulkImportStatus.IDLE)
            .let { st ->
                if (st == BulkImportStatus.RUNNING) BulkImportStatus.PAUSED else st
            }

        val errAr = when (savedStatus) {
            BulkImportStatus.QUOTA_REACHED -> QUOTA_MSG_AR
            BulkImportStatus.ERROR -> savedErrDetails ?: "حدث خطأ أثناء الاستيراد"
            else -> null
        }
        val errEn = when (savedStatus) {
            BulkImportStatus.QUOTA_REACHED -> QUOTA_MSG_EN
            BulkImportStatus.ERROR -> savedErrDetails ?: "Import error occurred"
            else -> null
        }

        return BulkMedicinesImportState(
            availableCsvFiles = files,
            selectedFileName = resolvedFile,
            status = savedStatus,
            processedRows = savedProcessed,
            totalRows = savedTotal,
            importedCount = savedImported,
            skippedCount = savedSkipped,
            failedCount = savedFailed,
            errorCode = savedErrCode,
            errorDetails = savedErrDetails,
            errorMessageAr = errAr,
            errorMessageEn = errEn
        )
    }

    fun saveProgress(
        fileName: String,
        processedRows: Int,
        totalRows: Int,
        importedCount: Int,
        skippedCount: Int,
        failedCount: Int,
        status: BulkImportStatus,
        errorCode: String? = null,
        errorDetails: String? = null
    ) {
        val editor = prefs.edit()
            .putString(KEY_ACTIVE_FILE, fileName)
            .putInt(fileKey(fileName, KEY_LAST_ROW_INDEX), processedRows)
            .putInt(fileKey(fileName, KEY_TOTAL_ROWS), totalRows)
            .putInt(fileKey(fileName, KEY_IMPORTED_COUNT), importedCount)
            .putInt(fileKey(fileName, KEY_SKIPPED_COUNT), skippedCount)
            .putInt(fileKey(fileName, KEY_FAILED_COUNT), failedCount)
            .putString(fileKey(fileName, KEY_STATUS), status.name)

        if (errorCode != null) {
            editor.putString(fileKey(fileName, KEY_ERROR_CODE), errorCode)
        } else {
            editor.remove(fileKey(fileName, KEY_ERROR_CODE))
        }
        if (errorDetails != null) {
            editor.putString(fileKey(fileName, KEY_ERROR_DETAILS), errorDetails)
        } else {
            editor.remove(fileKey(fileName, KEY_ERROR_DETAILS))
        }
        editor.apply()
    }

    /**
     * Reads and cleans the CSV from assets without modifying the file on disk.
     * - Strips UTF-8 BOM from first header
     * - Handles quoted CSV fields and commas inside quotes
     * - Trims spaces and collapses repeated spaces in names
     * - Skips rows with missing/invalid/<=0 price
     * - Skips delivery fee rows ("توصيل ب" or "توصيل منزلي")
     * - Uses Arabic name if English name is empty
     * - Skips rows duplicating an earlier row's (nameAr, nameEn, price) in the same file
     */
    suspend fun parseAndCleanAssetCsv(fileName: String): ParsedBulkMedicineCsv = withContext(Dispatchers.IO) {
        val rows = mutableListOf<CleanedMedicineCsvRow>()
        val seenTriples = HashSet<String>(10240)
        val seenCodes = HashSet<String>(10240)

        appContext.assets.open(fileName).use { inputStream ->
            BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                val headerLineRaw = reader.readLine() ?: return@withContext ParsedBulkMedicineCsv(fileName, 0, emptyList())
                val headerLine = headerLineRaw.removePrefix("\uFEFF")
                val headers = parseCsvLine(headerLine).map { idxHeader ->
                    cleanSpaces(idxHeader.removePrefix("\uFEFF"))
                }

                val codeIdx = headers.indexOfFirst { it == "الكود" || it.equals("code", ignoreCase = true) }
                    .takeIf { it >= 0 } ?: 0
                val arIdx = headers.indexOfFirst { it == "الاسم العربي" || it.contains("عربي") }
                    .takeIf { it >= 0 } ?: 1
                val enIdx = headers.indexOfFirst { it == "الاسم الإنجليزي" || it.contains("إنجليزي") || it.contains("انجليزي") }
                    .takeIf { it >= 0 } ?: 2
                val priceIdx = headers.indexOfFirst { it == "سعر الجمهور" || it.contains("سعر") }
                    .takeIf { it >= 0 } ?: 3

                var dataRowIndex = 0
                var line: String? = reader.readLine()
                while (line != null) {
                    if (line.isBlank()) {
                        line = reader.readLine()
                        continue
                    }
                    val cols = parseCsvLine(line)
                    val rawCode = cols.getOrNull(codeIdx).orEmpty()
                    val rawNameAr = cols.getOrNull(arIdx).orEmpty()
                    val rawNameEn = cols.getOrNull(enIdx).orEmpty()
                    val rawPrice = cols.getOrNull(priceIdx).orEmpty()

                    val code = cleanSpaces(rawCode.removePrefix("\uFEFF"))
                    val nameAr = cleanSpaces(rawNameAr)
                    val cleanedEn = cleanSpaces(rawNameEn)
                    val resolvedNameEn = cleanedEn.ifEmpty { nameAr }
                    val price = parsePrice(rawPrice)

                    val isDeliveryFee = nameAr == "توصيل ب" || nameAr == "توصيل منزلي"
                    val isPriceValid = price != null && price.isFinite() && price > 0.0
                    val isCodeAndNamePresent = code.isNotEmpty() && nameAr.isNotEmpty()

                    val cleanedRow = when {
                        !isCodeAndNamePresent -> CleanedMedicineCsvRow(
                            rowIndex = dataRowIndex,
                            code = code,
                            nameAr = nameAr,
                            nameEn = resolvedNameEn,
                            price = 0.0,
                            isValid = false,
                            skipReason = "missing_code_or_name"
                        )
                        !isPriceValid -> CleanedMedicineCsvRow(
                            rowIndex = dataRowIndex,
                            code = code,
                            nameAr = nameAr,
                            nameEn = resolvedNameEn,
                            price = 0.0,
                            isValid = false,
                            skipReason = "invalid_price"
                        )
                        isDeliveryFee -> CleanedMedicineCsvRow(
                            rowIndex = dataRowIndex,
                            code = code,
                            nameAr = nameAr,
                            nameEn = resolvedNameEn,
                            price = price ?: 0.0,
                            isValid = false,
                            skipReason = "delivery_fee"
                        )
                        else -> {
                            val validPrice = price!!
                            val tripleKey = "$nameAr\u0000$resolvedNameEn\u0000$validPrice"
                            val isDuplicateTriple = !seenTriples.add(tripleKey)
                            val isDuplicateCode = !seenCodes.add(code)
                            if (isDuplicateTriple || isDuplicateCode) {
                                CleanedMedicineCsvRow(
                                    rowIndex = dataRowIndex,
                                    code = code,
                                    nameAr = nameAr,
                                    nameEn = resolvedNameEn,
                                    price = validPrice,
                                    isValid = false,
                                    skipReason = "duplicate_in_file"
                                )
                            } else {
                                CleanedMedicineCsvRow(
                                    rowIndex = dataRowIndex,
                                    code = code,
                                    nameAr = nameAr,
                                    nameEn = resolvedNameEn,
                                    price = validPrice,
                                    isValid = true
                                )
                            }
                        }
                    }

                    rows.add(cleanedRow)
                    dataRowIndex++
                    line = reader.readLine()
                }
            }
        }

        ParsedBulkMedicineCsv(
            fileName = fileName,
            totalDataRows = rows.size,
            rows = rows
        )
    }

    /**
     * Ensures pharmacist session in /chatSessions/{uid} so Firestore security rules
     * `isPharmacist()` allow writing to `/products/{productId}`.
     */
    private suspend fun ensurePharmacistSession(db: FirebaseFirestore) {
        val uid = auth.currentUser?.uid ?: run {
            val res = auth.signInAnonymously().await()
            res.user?.uid ?: throw IllegalStateException("Anonymous sign-in returned null user")
        }
        val payload = mapOf(
            "uid" to uid,
            "phone" to PharmacyConfig.OWNER_PHONE,
            "name" to PharmacyConfig.OWNER_NAME.take(120),
            "role" to ChatSenderRole.PHARMACIST,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("chatSessions").document(uid).set(payload).await()
    }

    /**
     * Runs the batched import in batches of 500 rows:
     * - Zero per-document existence reads before writing.
     * - Writes each batch directly with WriteBatch `set(docRef, data, SetOptions.merge())` using CSV code as document ID.
     * - Never advances saved progress (`currentRowIndex`, `importedCount`, `skippedCount`) unless `writeBatch.commit().await()` succeeds.
     * - Rows in a batch that fails due to quota/network error are recorded in `failedCount` (not `skippedCount`) and retried on the next run.
     * - Surfaces the real Firestore error code and message on screen.
     */
    suspend fun runBulkImport(
        fileName: String,
        startFromBeginning: Boolean,
        isPauseRequested: () -> Boolean,
        onStateUpdated: (BulkMedicinesImportState) -> Unit,
        onBatchImportedEntities: suspend (List<ProductEntity>) -> Unit = {}
    ) = withContext(Dispatchers.IO) {
        val db = firestore ?: run {
            val current = loadSavedState(fileName)
            onStateUpdated(
                current.copy(
                    status = BulkImportStatus.ERROR,
                    errorCode = "UNAVAILABLE",
                    errorDetails = "FirebaseFirestore instance is null",
                    errorMessageAr = "قاعدة بيانات Firestore غير متاحة حالياً",
                    errorMessageEn = "Firestore database is currently unavailable"
                )
            )
            return@withContext
        }

        val parsed = parseAndCleanAssetCsv(fileName)
        val totalRows = parsed.totalDataRows
        val availableFiles = listAssetCsvFiles()

        val savedState = loadSavedState(fileName)
        var currentRowIndex = if (startFromBeginning || savedState.processedRows >= totalRows) {
            0
        } else {
            savedState.processedRows.coerceIn(0, totalRows)
        }
        var importedCount = if (currentRowIndex == 0) 0 else savedState.importedCount
        var skippedCount = if (currentRowIndex == 0) 0 else savedState.skippedCount
        var pendingBatchRowCount = 0

        saveProgress(
            fileName = fileName,
            processedRows = currentRowIndex,
            totalRows = totalRows,
            importedCount = importedCount,
            skippedCount = skippedCount,
            failedCount = 0,
            status = BulkImportStatus.RUNNING
        )
        onStateUpdated(
            BulkMedicinesImportState(
                availableCsvFiles = availableFiles,
                selectedFileName = fileName,
                status = BulkImportStatus.RUNNING,
                processedRows = currentRowIndex,
                totalRows = totalRows,
                importedCount = importedCount,
                skippedCount = skippedCount,
                failedCount = 0
            )
        )

        try {
            ensurePharmacistSession(db)

            val productsCol = db.collection(COLLECTION_PRODUCTS)

            while (currentRowIndex < totalRows) {
                coroutineContext.ensureActive()
                if (isPauseRequested()) {
                    saveProgress(
                        fileName = fileName,
                        processedRows = currentRowIndex,
                        totalRows = totalRows,
                        importedCount = importedCount,
                        skippedCount = skippedCount,
                        failedCount = 0,
                        status = BulkImportStatus.PAUSED
                    )
                    onStateUpdated(
                        BulkMedicinesImportState(
                            availableCsvFiles = availableFiles,
                            selectedFileName = fileName,
                            status = BulkImportStatus.PAUSED,
                            processedRows = currentRowIndex,
                            totalRows = totalRows,
                            importedCount = importedCount,
                            skippedCount = skippedCount,
                            failedCount = 0
                        )
                    )
                    return@withContext
                }

                val nextEndIndex = (currentRowIndex + BATCH_SIZE).coerceAtMost(totalRows)
                val slice = parsed.rows.subList(currentRowIndex, nextEndIndex)

                val validRowsInBatch = slice.filter { it.isValid }
                val invalidCountInBatch = slice.size - validRowsInBatch.size
                pendingBatchRowCount = validRowsInBatch.size

                if (validRowsInBatch.isNotEmpty()) {
                    val writeBatch = db.batch()
                    val now = System.currentTimeMillis()
                    val createdEntities = ArrayList<ProductEntity>(validRowsInBatch.size)

                    for (row in validRowsInBatch) {
                        val docRef = productsCol.document(row.code)
                        val entity = rowToProductEntity(row, now)
                        createdEntities.add(entity)
                        writeBatch.set(
                            docRef,
                            productEntityToFirestoreMap(row.code, entity),
                            SetOptions.merge()
                        )
                    }

                    // Commit 500 writes directly with zero existence reads
                    writeBatch.commit().await()
                    runCatching { onBatchImportedEntities(createdEntities) }
                }

                // Progress is ONLY advanced after writeBatch.commit().await() succeeds
                pendingBatchRowCount = 0
                importedCount += validRowsInBatch.size
                skippedCount += invalidCountInBatch
                currentRowIndex = nextEndIndex

                val reachedEnd = currentRowIndex >= totalRows
                val nextStatus = if (reachedEnd) {
                    BulkImportStatus.COMPLETED
                } else if (isPauseRequested()) {
                    BulkImportStatus.PAUSED
                } else {
                    BulkImportStatus.RUNNING
                }

                saveProgress(
                    fileName = fileName,
                    processedRows = currentRowIndex,
                    totalRows = totalRows,
                    importedCount = importedCount,
                    skippedCount = skippedCount,
                    failedCount = 0,
                    status = nextStatus
                )

                onStateUpdated(
                    BulkMedicinesImportState(
                        availableCsvFiles = availableFiles,
                        selectedFileName = fileName,
                        status = nextStatus,
                        processedRows = currentRowIndex,
                        totalRows = totalRows,
                        importedCount = importedCount,
                        skippedCount = skippedCount,
                        failedCount = 0
                    )
                )

                if (nextStatus == BulkImportStatus.PAUSED || nextStatus == BulkImportStatus.COMPLETED) {
                    return@withContext
                }

                // Small delay between batches of 500 documents
                delay(BATCH_DELAY_MS)
            }
        } catch (e: CancellationException) {
            saveProgress(
                fileName = fileName,
                processedRows = currentRowIndex,
                totalRows = totalRows,
                importedCount = importedCount,
                skippedCount = skippedCount,
                failedCount = 0,
                status = BulkImportStatus.PAUSED
            )
            onStateUpdated(
                BulkMedicinesImportState(
                    availableCsvFiles = availableFiles,
                    selectedFileName = fileName,
                    status = BulkImportStatus.PAUSED,
                    processedRows = currentRowIndex,
                    totalRows = totalRows,
                    importedCount = importedCount,
                    skippedCount = skippedCount,
                    failedCount = 0
                )
            )
            throw e
        } catch (e: Exception) {
            val isQuotaExhausted = isResourceExhaustedException(e)
            val failStatus = if (isQuotaExhausted) BulkImportStatus.QUOTA_REACHED else BulkImportStatus.ERROR
            val fsCode = extractFirestoreErrorCode(e)
            val realErrorMsg = e.message ?: e.localizedMessage ?: e.javaClass.simpleName
            val failedRowsCount = if (pendingBatchRowCount > 0) {
                pendingBatchRowCount
            } else {
                (totalRows - currentRowIndex).coerceIn(1, BATCH_SIZE)
            }

            val msgAr = if (isQuotaExhausted) QUOTA_MSG_AR else "فشل إرسال الدفعة إلى Firestore"
            val msgEn = if (isQuotaExhausted) QUOTA_MSG_EN else "Failed to commit batch to Firestore"

            Log.e(
                TAG,
                "Bulk medicines import stopped at row $currentRowIndex (code=$fsCode, quota=$isQuotaExhausted): $realErrorMsg",
                e
            )

            // Keep currentRowIndex, importedCount, and skippedCount at the last successfully committed batch
            saveProgress(
                fileName = fileName,
                processedRows = currentRowIndex,
                totalRows = totalRows,
                importedCount = importedCount,
                skippedCount = skippedCount,
                failedCount = failedRowsCount,
                status = failStatus,
                errorCode = fsCode,
                errorDetails = realErrorMsg
            )
            onStateUpdated(
                BulkMedicinesImportState(
                    availableCsvFiles = availableFiles,
                    selectedFileName = fileName,
                    status = failStatus,
                    processedRows = currentRowIndex,
                    totalRows = totalRows,
                    importedCount = importedCount,
                    skippedCount = skippedCount,
                    failedCount = failedRowsCount,
                    errorCode = fsCode,
                    errorDetails = realErrorMsg,
                    errorMessageAr = msgAr,
                    errorMessageEn = msgEn
                )
            )
        }
    }

    /**
     * Paginated load from Firestore `products` collection (30 items per page, ordered by `nameAr`).
     * Uses single-field index on `nameAr` so no composite index is required.
     */
    suspend fun fetchMedicinesPageFromFirestore(
        pageSize: Int = 30,
        lastSnapshot: DocumentSnapshot? = null
    ): Result<MedicinesPageResult> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))
        try {
            val baseQuery = db.collection(COLLECTION_PRODUCTS)
                .orderBy("nameAr")
                .let { q -> if (lastSnapshot != null) q.startAfter(lastSnapshot) else q }
                .limit(pageSize.toLong())

            val snap = baseQuery.get().await()
            val docs = snap.documents
            val items = docs.mapNotNull { doc ->
                documentToProductEntity(doc)
            }.filter { it.section == "medicine" }

            Result.success(
                MedicinesPageResult(
                    items = items,
                    lastSnapshot = docs.lastOrNull(),
                    hasMore = docs.size >= pageSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetchMedicinesPageFromFirestore failed: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Prefix search on Firestore `products` collection for Arabic (`nameAr`) and English (`nameEn` / `nameEnLower`) fields.
     */
    suspend fun searchMedicinesByPrefixFromFirestore(
        rawQuery: String,
        limit: Int = 30
    ): Result<List<ProductEntity>> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))
        val cleanQuery = cleanSpaces(rawQuery)
        if (cleanQuery.isEmpty()) {
            return@withContext Result.success(emptyList())
        }
        try {
            val productsCol = db.collection(COLLECTION_PRODUCTS)
            val endSuffix = "\uf8ff"

            val resultsById = LinkedHashMap<Long, ProductEntity>()

            coroutineScope {
                val queries = mutableListOf(
                    // 1. Arabic name prefix search
                    async {
                        runCatching {
                            productsCol
                                .orderBy("nameAr")
                                .startAt(cleanQuery)
                                .endAt(cleanQuery + endSuffix)
                                .limit(limit.toLong())
                                .get()
                                .await()
                                .documents
                        }.getOrDefault(emptyList())
                    },
                    // 2. English name exact-case prefix search
                    async {
                        runCatching {
                            productsCol
                                .orderBy("nameEn")
                                .startAt(cleanQuery)
                                .endAt(cleanQuery + endSuffix)
                                .limit(limit.toLong())
                                .get()
                                .await()
                                .documents
                        }.getOrDefault(emptyList())
                    }
                )

                val upperQuery = cleanQuery.uppercase(Locale.ROOT)
                if (upperQuery != cleanQuery) {
                    queries.add(
                        async {
                            runCatching {
                                productsCol
                                    .orderBy("nameEn")
                                    .startAt(upperQuery)
                                    .endAt(upperQuery + endSuffix)
                                    .limit(limit.toLong())
                                    .get()
                                    .await()
                                    .documents
                            }.getOrDefault(emptyList())
                        }
                    )
                }

                val lowerQuery = cleanQuery.lowercase(Locale.ROOT)
                queries.add(
                    async {
                        runCatching {
                            productsCol
                                .orderBy("nameEnLower")
                                .startAt(lowerQuery)
                                .endAt(lowerQuery + endSuffix)
                                .limit(limit.toLong())
                                .get()
                                .await()
                                .documents
                        }.getOrDefault(emptyList())
                    }
                )

                for (docList in queries.awaitAll()) {
                    for (doc in docList) {
                        val entity = documentToProductEntity(doc) ?: continue
                        if (entity.section == "medicine") {
                            resultsById.putIfAbsent(entity.id, entity)
                        }
                    }
                }
            }

            Result.success(resultsById.values.take(limit))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "searchMedicinesByPrefixFromFirestore failed: ${e.message}")
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "BulkMedImport"
        const val COLLECTION_PRODUCTS = "products"
        const val BATCH_SIZE = 500
        private const val BATCH_DELAY_MS = 280L

        const val QUOTA_MSG_AR = "تم الوصول للحد اليومي، أكمل غداً"
        const val QUOTA_MSG_EN = "Daily limit reached, continue tomorrow"

        private const val PREFS_NAME = "bulk_medicines_import_prefs"
        private const val KEY_ONE_TIME_RESET_PART1_V2 = "one_time_reset_medicines_part1_v2"
        private const val KEY_ACTIVE_FILE = "active_csv_file"
        private const val KEY_LAST_ROW_INDEX = "last_processed_row_index"
        private const val KEY_TOTAL_ROWS = "total_rows"
        private const val KEY_IMPORTED_COUNT = "imported_count"
        private const val KEY_SKIPPED_COUNT = "skipped_count"
        private const val KEY_FAILED_COUNT = "failed_count"
        private const val KEY_STATUS = "import_status"
        private const val KEY_ERROR_CODE = "error_code"
        private const val KEY_ERROR_DETAILS = "error_details"

        private val MULTI_SPACE_REGEX = Regex("\\s+")

        private fun fileKey(fileName: String, suffix: String): String = "${fileName}_$suffix"

        fun cleanSpaces(raw: String): String {
            if (raw.isEmpty()) return ""
            return MULTI_SPACE_REGEX.replace(raw.trim(), " ")
        }

        fun parsePrice(raw: String): Double? {
            val cleaned = SearchNormalizer.normalizeDigits(raw)
                .replace(",", "")
                .trim()
            if (cleaned.isEmpty()) return null
            return cleaned.toDoubleOrNull()
        }

        /**
         * RFC-4180 compliant CSV line parser supporting quoted fields and escaped double quotes (`""`).
         */
        fun parseCsvLine(line: String): List<String> {
            val result = ArrayList<String>(4)
            val sb = StringBuilder()
            var inQuotes = false
            var i = 0
            val len = line.length
            while (i < len) {
                val c = line[i]
                when {
                    c == '"' -> {
                        if (inQuotes && i + 1 < len && line[i + 1] == '"') {
                            sb.append('"')
                            i++
                        } else {
                            inQuotes = !inQuotes
                        }
                    }
                    c == ',' && !inQuotes -> {
                        result.add(sb.toString())
                        sb.setLength(0)
                    }
                    c == '\r' -> {
                        // ignore CR
                    }
                    else -> sb.append(c)
                }
                i++
            }
            result.add(sb.toString())
            return result
        }

        fun extractFirestoreErrorCode(t: Throwable?): String {
            var curr: Throwable? = t
            while (curr != null) {
                if (curr is FirebaseFirestoreException) {
                    return curr.code.name
                }
                curr = curr.cause
            }
            return t?.javaClass?.simpleName ?: "UNKNOWN_ERROR"
        }

        fun isResourceExhaustedException(t: Throwable?): Boolean {
            var curr: Throwable? = t
            while (curr != null) {
                if (curr is FirebaseFirestoreException &&
                    curr.code == FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED
                ) {
                    return true
                }
                val msg = curr.message?.lowercase(Locale.ROOT).orEmpty()
                if (msg.contains("resource_exhausted") ||
                    msg.contains("resource-exhausted") ||
                    msg.contains("quota exceeded") ||
                    msg.contains("out of quota")
                ) {
                    return true
                }
                curr = curr.cause
            }
            return false
        }

        fun stableProductIdFromCode(code: String): Long {
            val numeric = code.trim().toLongOrNull()
            if (numeric != null && numeric > 0L) {
                return 1_000_000L + numeric
            }
            return 2_000_000L + (kotlin.math.abs(code.hashCode().toLong()) % 900_000_000L)
        }

        fun rowToProductEntity(row: CleanedMedicineCsvRow, now: Long = System.currentTimeMillis()): ProductEntity {
            val stableKey = SearchNormalizer.computeStableKey(
                barcode = row.code,
                nameEn = row.nameEn,
                nameAr = row.nameAr,
                strength = "",
                manufacturer = ""
            )
            return ProductEntity(
                id = stableProductIdFromCode(row.code),
                stableKey = stableKey,
                barcode = row.code,
                name = row.nameEn,
                normalizedName = SearchNormalizer.normalizeForSearch("${row.nameAr} ${row.nameEn}"),
                nameEn = row.nameEn,
                nameAr = row.nameAr,
                section = "medicine",
                categoryEn = "General Medicine",
                categoryAr = "أدوية عامة",
                subcategoryEn = "",
                subcategoryAr = "",
                skinType = "all",
                activeIngredient = "",
                dosageForm = "",
                strength = "",
                manufacturer = "",
                descriptionEn = "",
                descriptionAr = "",
                usageInstructionsEn = "",
                usageInstructionsAr = "",
                extraFieldsJson = "",
                price = row.price,
                stock = 25,
                imageUrl = "",
                imageSourcePage = "",
                imageConfidence = 0.0,
                imageStatus = ImageStatus.MISSING,
                imageFailureReason = "",
                imageApproved = false,
                isFeatured = false,
                salesCount = 0,
                updatedAt = now
            )
        }

        fun productEntityToFirestoreMap(code: String, entity: ProductEntity): Map<String, Any> {
            return mapOf(
                "id" to entity.id,
                "code" to code,
                "barcode" to entity.barcode,
                "stableKey" to entity.stableKey,
                "name" to entity.name,
                "normalizedName" to entity.normalizedName,
                "nameAr" to entity.nameAr,
                "nameEn" to entity.nameEn,
                "nameEnLower" to entity.nameEn.lowercase(Locale.ROOT),
                "category" to "medicine",
                "section" to entity.section,
                "categoryEn" to entity.categoryEn,
                "categoryAr" to entity.categoryAr,
                "subcategoryEn" to entity.subcategoryEn,
                "subcategoryAr" to entity.subcategoryAr,
                "skinType" to entity.skinType,
                "activeIngredient" to entity.activeIngredient,
                "dosageForm" to entity.dosageForm,
                "strength" to entity.strength,
                "manufacturer" to entity.manufacturer,
                "descriptionEn" to entity.descriptionEn,
                "descriptionAr" to entity.descriptionAr,
                "usageInstructionsEn" to entity.usageInstructionsEn,
                "usageInstructionsAr" to entity.usageInstructionsAr,
                "extraFieldsJson" to entity.extraFieldsJson,
                "price" to entity.price,
                "stock" to entity.stock,
                "imageUrl" to entity.imageUrl,
                "imageSourcePage" to entity.imageSourcePage,
                "imageConfidence" to entity.imageConfidence,
                "imageStatus" to entity.imageStatus,
                "imageFailureReason" to entity.imageFailureReason,
                "imageApproved" to entity.imageApproved,
                "isFeatured" to entity.isFeatured,
                "salesCount" to entity.salesCount,
                "updatedAt" to entity.updatedAt
            )
        }

        fun documentToProductEntity(doc: DocumentSnapshot): ProductEntity? {
            if (!doc.exists()) return null
            val code = doc.getString("code")?.takeIf { it.isNotBlank() }
                ?: doc.getString("barcode")?.takeIf { it.isNotBlank() }
                ?: doc.id
            val nameAr = cleanSpaces(doc.getString("nameAr").orEmpty())
            val rawNameEn = cleanSpaces(doc.getString("nameEn").orEmpty())
            val nameEn = rawNameEn.ifEmpty { nameAr }
            if (nameAr.isEmpty() && nameEn.isEmpty()) return null

            val price = doc.getDouble("price") ?: return null
            if (!price.isFinite() || price <= 0.0) return null

            val rawCategory = doc.getString("category").orEmpty()
            val section = doc.getString("section")?.takeIf { it.isNotBlank() }
                ?: if (rawCategory.equals("skincare", ignoreCase = true)) "skincare" else "medicine"

            val resolvedId = doc.getLong("id")?.takeIf { it > 0L } ?: stableProductIdFromCode(code)
            val imageUrl = doc.getString("imageUrl").orEmpty()

            return ProductEntity(
                id = resolvedId,
                stableKey = doc.getString("stableKey").orEmpty().ifBlank {
                    SearchNormalizer.computeStableKey(code, nameEn, nameAr, "", "")
                },
                barcode = code,
                name = doc.getString("name").orEmpty().ifBlank { nameEn },
                normalizedName = doc.getString("normalizedName").orEmpty().ifBlank {
                    SearchNormalizer.normalizeForSearch("$nameAr $nameEn")
                },
                nameEn = nameEn,
                nameAr = nameAr.ifEmpty { nameEn },
                section = section,
                categoryEn = doc.getString("categoryEn").orEmpty().ifBlank { "General Medicine" },
                categoryAr = doc.getString("categoryAr").orEmpty().ifBlank { "أدوية عامة" },
                subcategoryEn = doc.getString("subcategoryEn").orEmpty(),
                subcategoryAr = doc.getString("subcategoryAr").orEmpty(),
                skinType = doc.getString("skinType").orEmpty().ifBlank { "all" },
                activeIngredient = doc.getString("activeIngredient").orEmpty(),
                dosageForm = doc.getString("dosageForm").orEmpty(),
                strength = doc.getString("strength").orEmpty(),
                manufacturer = doc.getString("manufacturer").orEmpty(),
                descriptionEn = doc.getString("descriptionEn").orEmpty(),
                descriptionAr = doc.getString("descriptionAr").orEmpty(),
                usageInstructionsEn = doc.getString("usageInstructionsEn").orEmpty(),
                usageInstructionsAr = doc.getString("usageInstructionsAr").orEmpty(),
                extraFieldsJson = doc.getString("extraFieldsJson").orEmpty(),
                price = price,
                stock = (doc.getLong("stock")?.toInt() ?: 25).coerceAtLeast(0),
                imageUrl = imageUrl,
                imageSourcePage = doc.getString("imageSourcePage").orEmpty(),
                imageConfidence = doc.getDouble("imageConfidence") ?: if (imageUrl.isNotBlank()) 1.0 else 0.0,
                imageStatus = doc.getString("imageStatus").orEmpty().ifBlank {
                    if (imageUrl.isNotBlank()) ImageStatus.FOUND else ImageStatus.MISSING
                },
                imageFailureReason = doc.getString("imageFailureReason").orEmpty(),
                imageApproved = doc.getBoolean("imageApproved") ?: imageUrl.isNotBlank(),
                isFeatured = doc.getBoolean("isFeatured") ?: false,
                salesCount = doc.getLong("salesCount")?.toInt() ?: 0,
                updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
            )
        }
    }
}

package com.example.importer

import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.util.ProductCatalogCleaner
import com.example.util.SearchNormalizer
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory

enum class ImportField(val labelEn: String, val labelAr: String) {
    UNMAPPED("— Keep in Details (Extra) —", "— حفظ في الحقول الإضافية —"),
    BARCODE("Barcode / SKU", "الباركود / الكود"),
    NAME_EN("Name (English)", "الاسم (إنجليزي)"),
    NAME_AR("Name (Arabic)", "الاسم (عربي)"),
    PRICE("Price", "السعر"),
    SECTION("Section (Medicine / Skincare)", "النوع (دواء / عناية)"),
    CATEGORY("Category", "القسم"),
    SUBCATEGORY("Subcategory", "التصنيف الفرعي"),
    ACTIVE_INGREDIENT("Active Ingredient", "المادة الفعالة"),
    DOSAGE_FORM("Dosage Form", "الشكل الصيدلي"),
    STRENGTH("Strength / Size", "التركيز / الحجم"),
    MANUFACTURER("Manufacturer / Brand", "الشركة / العلامة"),
    DESCRIPTION("Description", "الوصف"),
    USAGE("Usage Instructions", "طريقة الاستخدام"),
    STOCK("Stock Quantity", "الرصيد / الكمية"),
    IMAGE_URL("Image URL", "رابط الصورة")
}

data class ParsedWorksheet(
    val sheetName: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

data class ParsedSpreadsheet(
    val fileName: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val autoMapping: Map<Int, ImportField>,
    val sheetNames: List<String> = emptyList(),
    val worksheets: List<ParsedWorksheet> = emptyList(),
    val parseError: String? = null
)

data class MappedPreviewRow(
    val rowIndex: Int,
    val product: ProductEntity?,
    val stableKey: String = "",
    val rawName: String,
    val rawPrice: String,
    val isValid: Boolean,
    val isDuplicateInFile: Boolean = false,
    val errorReason: String = "",
    val errorReasonAr: String = ""
)

object SpreadsheetParser {

    fun parse(fileName: String, bytes: ByteArray): ParsedSpreadsheet {
        val lower = fileName.lowercase()
        val parsedSheets: List<ParsedWorksheet> = when {
            lower.endsWith(".xlsx") -> parseXlsxAllSheets(bytes)
            lower.endsWith(".xls") -> {
                if (isBinaryOle2Xls(bytes)) {
                    return ParsedSpreadsheet(
                        fileName = fileName,
                        headers = emptyList(),
                        rows = emptyList(),
                        autoMapping = emptyMap(),
                        parseError = "Legacy binary .xls (BIFF8) files cannot be read directly. Please save as .xlsx or CSV (UTF-8). | ملفات .xls الثنائية القديمة غير مدعومة مباشرة؛ يرجى حفظ الملف بصيغة .xlsx أو CSV (UTF-8)."
                    )
                }
                parseXlsFallbackAllSheets(bytes)
            }
            else -> listOf(ParsedWorksheet(fileName, emptyList(), parseCsv(bytes)))
        }.mapNotNull { sheet ->
            val nonBlank = sheet.rows.filter { row -> row.any { it.isNotBlank() } }
            if (nonBlank.isEmpty()) null else sheet.copy(rows = nonBlank)
        }

        if (parsedSheets.isEmpty()) {
            return ParsedSpreadsheet(fileName, emptyList(), emptyList(), emptyMap())
        }

        val normalizedSheets = parsedSheets.map { sheet ->
            val trimmedRows = sheet.rows.map { row -> row.map { it.trim() } }.filter { row -> row.any { it.isNotBlank() } }
            val headerIdx = findHeaderRowIndex(trimmedRows)
            val rawHeaders = trimmedRows.getOrNull(headerIdx)?.mapIndexed { idx, h ->
                h.trim().ifBlank { "Column ${idx + 1}" }
            } ?: listOf("Column 1")

            val dataRows = trimmedRows.drop(headerIdx + 1).map { row ->
                if (row.size < rawHeaders.size) {
                    row + List(rawHeaders.size - row.size) { "" }
                } else {
                    row.take(rawHeaders.size)
                }
            }
            ParsedWorksheet(sheet.sheetName, rawHeaders, dataRows)
        }

        val (mergedHeaders, mergedRows) = if (normalizedSheets.size == 1) {
            normalizedSheets.first().headers to normalizedSheets.first().rows
        } else {
            mergeWorksheets(normalizedSheets)
        }

        val mapping = autoDetectColumns(mergedHeaders)
        return ParsedSpreadsheet(
            fileName = fileName,
            headers = mergedHeaders,
            rows = mergedRows,
            autoMapping = mapping,
            sheetNames = normalizedSheets.map { it.sheetName },
            worksheets = normalizedSheets
        )
    }

    private fun mergeWorksheets(sheets: List<ParsedWorksheet>): Pair<List<String>, List<List<String>>> {
        val headerOrder = mutableListOf<String>()
        val headerKeyToIndex = mutableMapOf<String, Int>()
        for (sheet in sheets) {
            for (h in sheet.headers) {
                val key = h.trim().lowercase()
                if (!headerKeyToIndex.containsKey(key)) {
                    headerKeyToIndex[key] = headerOrder.size
                    headerOrder.add(h.trim())
                }
            }
        }
        val mergedRows = mutableListOf<List<String>>()
        for (sheet in sheets) {
            val idxMap = sheet.headers.map { headerKeyToIndex[it.trim().lowercase()] ?: -1 }
            for (row in sheet.rows) {
                val aligned = MutableList(headerOrder.size) { "" }
                row.forEachIndexed { colIdx, value ->
                    val target = idxMap.getOrNull(colIdx) ?: -1
                    if (target >= 0 && value.isNotBlank()) {
                        aligned[target] = value
                    }
                }
                if (aligned.any { it.isNotBlank() }) {
                    mergedRows.add(aligned)
                }
            }
        }
        return headerOrder to mergedRows
    }

    fun autoDetectColumns(headers: List<String>): Map<Int, ImportField> {
        val used = mutableSetOf<ImportField>()
        val result = mutableMapOf<Int, ImportField>()
        headers.forEachIndexed { index, rawHeader ->
            val h = SearchNormalizer.normalizeForSearch(rawHeader)
            val detected = when {
                h.contains("barcode") || h.contains("باركود") || h.contains("كود") || h == "sku" ->
                    ImportField.BARCODE
                (h.contains("name") || h.contains("الاسم") || h.contains("اسم")) &&
                    (h.contains("ar") || h.contains("عربي") || h.contains("عربيه")) ->
                    ImportField.NAME_AR
                (h.contains("name") || h.contains("الاسم") || h.contains("اسم")) &&
                    (h.contains("en") || h.contains("انجليزي") || h.contains("english")) ->
                    ImportField.NAME_EN
                h == "name" || h == "product" || h == "الاسم" || h == "اسم المنتج" ->
                    ImportField.NAME_EN
                h.contains("price") || h.contains("السعر") || h.contains("سعر") ->
                    ImportField.PRICE
                h.contains("stock") || h.contains("qty") || h.contains("quantity") || h.contains("الرصيد") || h.contains("الكميه") ->
                    ImportField.STOCK
                h.contains("ingredient") || h.contains("الماده الفعاله") || h.contains("ماده فعاله") ->
                    ImportField.ACTIVE_INGREDIENT
                h.contains("form") || h.contains("الشكل") ->
                    ImportField.DOSAGE_FORM
                h.contains("strength") || h.contains("size") || h.contains("التركيز") || h.contains("الحجم") ->
                    ImportField.STRENGTH
                h.contains("manufacturer") || h.contains("brand") || h.contains("الشركه") || h.contains("العلامه") ->
                    ImportField.MANUFACTURER
                h.contains("section") || h.contains("type") || h.contains("النوع") ->
                    ImportField.SECTION
                h.contains("subcategory") || h.contains("التصنيف الفرعي") || h.contains("القسم الفرعي") ->
                    ImportField.SUBCATEGORY
                h.contains("category") || h.contains("القسم") || h.contains("الفئه") || h.contains("التصنيف") ->
                    ImportField.CATEGORY
                h.contains("usage") || h.contains("instruction") || h.contains("الاستخدام") ->
                    ImportField.USAGE
                h.contains("desc") || h.contains("الوصف") ->
                    ImportField.DESCRIPTION
                h.contains("image") || h.contains("img") || h.contains("photo") || h.contains("صوره") ->
                    ImportField.IMAGE_URL
                else -> ImportField.UNMAPPED
            }
            if (detected != ImportField.UNMAPPED && detected !in used) {
                used.add(detected)
                result[index] = detected
            } else {
                result[index] = ImportField.UNMAPPED
            }
        }
        return result
    }

    fun mapRows(
        rows: List<List<String>>,
        mapping: Map<Int, ImportField>
    ): List<MappedPreviewRow> = mapRows(
        headers = emptyList(),
        rows = rows,
        mapping = mapping
    )

    fun mapRows(
        headers: List<String>,
        rows: List<List<String>>,
        mapping: Map<Int, ImportField>,
        fileName: String = ""
    ): List<MappedPreviewRow> {
        val fieldToIndex = mapping.entries
            .filter { it.value != ImportField.UNMAPPED }
            .associate { it.value to it.key }
        val unmappedIndices = headers.indices.filter { idx ->
            mapping[idx] == null || mapping[idx] == ImportField.UNMAPPED
        }
        val seenKeysInFile = HashSet<String>()
        val seenDedupKeysInFile = HashSet<String>()

        return rows.mapIndexed { idx, row ->
            fun col(field: ImportField): String {
                val i = fieldToIndex[field] ?: return ""
                return row.getOrNull(i)?.trim().orEmpty()
            }

            val rawBarcode = SearchNormalizer.normalizeDigits(col(ImportField.BARCODE)).trim()
            val rawName = col(ImportField.NAME_EN).ifBlank { col(ImportField.NAME_AR) }.ifBlank {
                row.firstOrNull { it.isNotBlank() }.orEmpty()
            }
            val name = rawName.ifBlank { "Unnamed Product" }
            val normalizedName = name.lowercase().trim().replace(Regex("[^\\p{L}\\p{N}]"), "")
            val nameEn = name
            val nameAr = name

            val priceRaw = col(ImportField.PRICE)
            val parsedPrice = SearchNormalizer.parseFlexiblePrice(priceRaw) ?: 0.0

            val stockRaw = col(ImportField.STOCK)
            val stockMapped = fieldToIndex.containsKey(ImportField.STOCK)
            val parsedStock = if (stockMapped) SearchNormalizer.parseFlexibleStock(stockRaw, defaultWhenBlank = 25) ?: 25 else 25

            if (name.isBlank() || name == "Unnamed Product" && row.all { it.isBlank() }) {
                return@mapIndexed MappedPreviewRow(
                    rowIndex = idx + 1,
                    product = null,
                    stableKey = "",
                    rawName = "—",
                    rawPrice = priceRaw.ifBlank { "—" },
                    isValid = false,
                    errorReason = "Missing product name",
                    errorReasonAr = "اسم المنتج مفقود"
                )
            }

            val categoryRaw = col(ImportField.CATEGORY)
            val subcategoryRaw = col(ImportField.SUBCATEGORY)
            val sectionRaw = col(ImportField.SECTION)
            val activeIng = ProductCatalogCleaner.cleanProductName(col(ImportField.ACTIVE_INGREDIENT))
            val dosageForm = ProductCatalogCleaner.cleanProductName(col(ImportField.DOSAGE_FORM))
            val strength = ProductCatalogCleaner.cleanProductName(col(ImportField.STRENGTH))
            val manufacturer = ProductCatalogCleaner.cleanProductName(col(ImportField.MANUFACTURER))

            val initialSection = detectSection(sectionRaw, categoryRaw, subcategoryRaw, fileName, nameEn, nameAr)
            val catMeta = resolveCategoryAndSubcategory(categoryRaw, subcategoryRaw, initialSection)
            val skinType = detectSkinType(categoryRaw, subcategoryRaw, nameEn, nameAr)

            // Never fabricate descriptions or usage instructions if missing from the source file.
            val desc = col(ImportField.DESCRIPTION)
            val usage = col(ImportField.USAGE)

            // Leave missing images empty rather than inventing placeholder URLs.
            val imageUrl = col(ImportField.IMAGE_URL).let { url ->
                if (url.startsWith("http://", true) || url.startsWith("https://", true) ||
                    url.startsWith("content://", true) || url.startsWith("file://", true)
                ) url else ""
            }

            // Keep any extra unmapped valid columns in JSON so nothing from the spreadsheet is lost.
            val extraFieldsJson = buildExtraFieldsJson(headers, row, unmappedIndices)

            val stableKey = SearchNormalizer.computeStableKey(
                barcode = rawBarcode,
                nameEn = nameEn,
                nameAr = nameAr,
                strength = strength,
                manufacturer = manufacturer
            )
            val dedupKeys = ProductCatalogCleaner.computeDedupKeys(nameEn, nameAr, strength)
            val stableDup = !seenKeysInFile.add(stableKey)
            var nameDup = false
            for (dk in dedupKeys) {
                if (!seenDedupKeysInFile.add(dk)) {
                    nameDup = true
                }
            }
            val isDuplicate = stableDup || nameDup

            val rawEntity = ProductEntity(
                stableKey = stableKey,
                barcode = rawBarcode,
                name = name,
                normalizedName = normalizedName,
                nameEn = nameEn,
                nameAr = nameAr,
                section = initialSection,
                categoryEn = catMeta.categoryEn,
                categoryAr = catMeta.categoryAr,
                subcategoryEn = catMeta.subcategoryEn,
                subcategoryAr = catMeta.subcategoryAr,
                skinType = skinType,
                activeIngredient = activeIng,
                dosageForm = dosageForm,
                strength = strength,
                manufacturer = manufacturer,
                descriptionEn = desc,
                descriptionAr = desc,
                usageInstructionsEn = usage,
                usageInstructionsAr = usage,
                extraFieldsJson = extraFieldsJson,
                price = parsedPrice,
                stock = parsedStock,
                imageUrl = imageUrl,
                imageStatus = if (imageUrl.isNotBlank()) ImageStatus.FOUND else ImageStatus.MISSING,
                imageConfidence = if (imageUrl.isNotBlank()) 1.0 else 0.0,
                imageApproved = imageUrl.isNotBlank()
            )
            val entity = ProductCatalogCleaner.cleanSingleProduct(rawEntity)

            MappedPreviewRow(
                rowIndex = idx + 1,
                product = entity,
                stableKey = stableKey,
                rawName = entity.nameEn,
                rawPrice = parsedPrice.toString(),
                isValid = true,
                isDuplicateInFile = isDuplicate,
                errorReason = "",
                errorReasonAr = ""
            )
        }
    }

    private fun buildExtraFieldsJson(
        headers: List<String>,
        row: List<String>,
        unmappedIndices: List<Int>
    ): String {
        if (headers.isEmpty() || unmappedIndices.isEmpty()) return ""
        val pairs = unmappedIndices.mapNotNull { colIdx ->
            val key = headers.getOrNull(colIdx)?.trim().orEmpty()
            val value = row.getOrNull(colIdx)?.trim().orEmpty()
            if (key.isNotBlank() && value.isNotBlank()) key to value else null
        }
        if (pairs.isEmpty()) return ""
        val sb = StringBuilder("{")
        pairs.forEachIndexed { idx, (k, v) ->
            if (idx > 0) sb.append(',')
            sb.append('"').append(jsonEscape(k)).append("\":\"").append(jsonEscape(v)).append('"')
        }
        sb.append('}')
        return sb.toString()
    }

    private fun jsonEscape(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun detectSection(
        sectionRaw: String,
        categoryRaw: String,
        subcategoryRaw: String,
        fileName: String,
        nameEn: String,
        nameAr: String
    ): String {
        val explicitSection = SearchNormalizer.normalizeForSearch(sectionRaw)
        if (explicitSection.contains("skin") || explicitSection.contains("cosmetic") ||
            explicitSection.contains("بشره") || explicitSection.contains("تجميل") ||
            explicitSection.contains("عنايه")
        ) return "skincare"
        if (explicitSection.contains("med") || explicitSection.contains("دواء") || explicitSection.contains("ادويه")) {
            return "medicine"
        }

        val combined = SearchNormalizer.normalizeForSearch(
            "$categoryRaw $subcategoryRaw $fileName $nameEn $nameAr"
        )
        val skincareKeywords = listOf(
            "skincare", "cosmetic", "كوزمتكس", "العنايه بالبشره", "العنايه بالشعر",
            "العنايه بالطفل", "العنايه بالفم", "العنايه الشخصيه",
            "cleanser", "sunscreen", "moistur", "serum", "shampoo", "deodorant", "toothpaste",
            "غسول", "مرطب", "شمس", "شامبو", "سيروم", "مزيل عرق", "معجون اسنان"
        )
        return if (skincareKeywords.any { combined.contains(it) }) "skincare" else "medicine"
    }

    private fun detectSkinType(
        categoryRaw: String,
        subcategoryRaw: String,
        nameEn: String,
        nameAr: String
    ): String {
        val text = SearchNormalizer.normalizeForSearch("$categoryRaw $subcategoryRaw $nameEn $nameAr")
        return when {
            text.contains("effaclar") || text.contains("acne") || text.contains("حبوب") -> "acne"
            text.contains("foaming") || text.contains("oil control") || text.contains("دهنيه") -> "oily"
            text.contains("moistur") || text.contains("مرطب") || text.contains("جافه") -> "dry"
            text.contains("sensitive") || text.contains("mineral 89") || text.contains("حساسه") -> "sensitive"
            else -> "all"
        }
    }

    private data class CategoryResolution(
        val categoryEn: String,
        val categoryAr: String,
        val subcategoryEn: String,
        val subcategoryAr: String
    )

    private fun resolveCategoryAndSubcategory(
        rawCategory: String,
        rawSubcategory: String,
        section: String
    ): CategoryResolution {
        val cleanCat = rawCategory.trim()
        val cleanSub = rawSubcategory.trim()

        // Split parenthetical forms like "العناية بالبشرة (غسول)" into category + subcategory
        val parenMatch = Regex("^(.+?)\\(([^)]+)\\)\\s*$").find(cleanCat)
        val baseCat = parenMatch?.groupValues?.get(1)?.trim() ?: cleanCat
        val parenSub = parenMatch?.groupValues?.get(2)?.trim().orEmpty()
        val effectiveSubRaw = cleanSub.ifBlank { parenSub }

        val normBase = SearchNormalizer.normalizeForSearch(baseCat)
        val normSub = SearchNormalizer.normalizeForSearch(effectiveSubRaw)

        val (catEn, catAr) = if (section == "skincare") {
            when {
                normBase.contains("بشره") || normBase.contains("skincare") ->
                    "Skincare" to "العناية بالبشرة"
                normBase.contains("شعر") || normBase.contains("hair") ->
                    "Hair Care" to "العناية بالشعر"
                normBase.contains("طفل") || normBase.contains("baby") ->
                    "Baby Care" to "العناية بالطفل"
                normBase.contains("فم") || normBase.contains("oral") ->
                    "Oral Care" to "العناية بالفم"
                normBase.contains("شخصيه") || normBase.contains("personal") ->
                    "Personal Care" to "العناية الشخصية"
                baseCat.isNotBlank() -> baseCat to baseCat
                else -> "Skincare & Personal Care" to "العناية بالبشرة والتجميل"
            }
        } else {
            when {
                (normBase.contains("خافض") && normBase.contains("حرار")) || normBase.contains("fever") ->
                    "Pain & Fever Reducers" to "مسكنات وخافض حرارة"
                normBase.contains("مسكن") || normBase.contains("التهاب") || normBase.contains("pain") ->
                    "Pain & Anti-inflammatory" to "مسكنات ومضادات التهاب"
                (normBase.contains("مضاد") && normBase.contains("حيو")) || normBase.contains("antibiotic") ->
                    "Antibiotics" to "المضادات الحيوية"
                normBase.contains("برد") || normBase.contains("تنفس") || normBase.contains("cold") || normBase.contains("respir") ->
                    "Cold & Respiratory" to "البرد والجهاز التنفسي"
                normBase.contains("جهاز هضمي") || normBase.contains("هضم") || normBase.contains("digest") ->
                    "Digestive System" to "أدوية الجهاز الهضمي"
                normBase.contains("معده") || normBase.contains("حموضه") || normBase.contains("stomach") || normBase.contains("acid") ->
                    "Stomach & Acidity" to "أدوية المعدة والحموضة"
                normBase.contains("ضغط") || normBase.contains("قلب") || normBase.contains("heart") || normBase.contains("pressure") ->
                    "Heart & Blood Pressure" to "أدوية الضغط والقلب"
                normBase.contains("سكر") || normBase.contains("diabet") ->
                    "Diabetes Care" to "أدوية السكر"
                normBase.contains("سيوله") || normBase.contains("جلط") || normBase.contains("thinner") || normBase.contains("anticoag") ->
                    "Blood Thinners" to "أدوية السيولة والجلطات"
                normBase.contains("غده") || normBase.contains("هرمون") || normBase.contains("thyroid") || normBase.contains("hormone") ->
                    "Thyroid & Hormones" to "أدوية الغدة والهرمونات"
                normBase.contains("كوليسترول") || normBase.contains("cholest") ->
                    "Cholesterol" to "أدوية الكوليسترول"
                normBase.contains("اعصاب") || normBase.contains("مخ") || normBase.contains("neuro") ->
                    "Neurology" to "الأعصاب والمخ"
                normBase.contains("فيتامين") || normBase.contains("مكمل") || normBase.contains("vitamin") ->
                    "Vitamins & Supplements" to "فيتامينات ومكملات"
                baseCat.isNotBlank() -> baseCat to baseCat
                else -> "General Medicine" to "أدوية عامة"
            }
        }

        val (subEn, subAr) = when {
            effectiveSubRaw.isBlank() -> "" to ""
            normSub.contains("غسول") || normSub.contains("cleanser") -> "Face Cleanser" to "غسول"
            normSub.contains("مرطب") || normSub.contains("moistur") -> "Moisturizer" to "مرطب"
            normSub.contains("شمس") || normSub.contains("sun") -> "Sunscreen" to "حماية من الشمس"
            normSub.contains("سيروم") || normSub.contains("serum") -> "Serum" to "سيروم"
            normSub.contains("شامبو") || normSub.contains("shampoo") -> "Shampoo" to "شامبو"
            else -> effectiveSubRaw to effectiveSubRaw
        }

        return CategoryResolution(catEn, catAr, subEn, subAr)
    }

    private fun isBinaryOle2Xls(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        val oleMagic = byteArrayOf(
            0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(),
            0xA1.toByte(), 0xB1.toByte(), 0x1A.toByte(), 0xE1.toByte()
        )
        return oleMagic.indices.all { bytes[it] == oleMagic[it] }
    }

    private fun decodeTextWithBom(bytes: ByteArray): String {
        val (charset, offset) = when {
            bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
                StandardCharsets.UTF_8 to 3
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                StandardCharsets.UTF_16LE to 2
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                StandardCharsets.UTF_16BE to 2
            else -> StandardCharsets.UTF_8 to 0
        }
        return String(bytes, offset, bytes.size - offset, charset)
    }

    private fun parseCsv(bytes: ByteArray): List<List<String>> {
        val text = decodeTextWithBom(bytes)
        val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        val delimiter = when {
            firstLine.count { it == ';' } > firstLine.count { it == ',' } -> ';'
            firstLine.count { it == '\t' } > firstLine.count { it == ',' } -> '\t'
            else -> ','
        }

        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < text.length && text[i + 1] == '"') {
                        cell.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    currentRow.add(cell.toString().trim())
                    cell.clear()
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(cell.toString().trim())
                    cell.clear()
                    if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString().trim())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        return rows
    }

    private fun parseXlsxAllSheets(bytes: ByteArray): List<ParsedWorksheet> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val sharedStrings = entries["xl/sharedStrings.xml"]
            ?.let { parseSharedStringsSax(ByteArrayInputStream(it)) }
            ?: emptyList()

        val relMap = entries["xl/_rels/workbook.xml.rels"]
            ?.let { parseWorkbookRelsSax(ByteArrayInputStream(it)) }
            ?: emptyMap()

        val orderedSheets = entries["xl/workbook.xml"]
            ?.let { parseWorkbookSheetsSax(ByteArrayInputStream(it), relMap) }
            .orEmpty()

        val sheetTargets = if (orderedSheets.isNotEmpty()) {
            orderedSheets.mapNotNull { (name, path) ->
                val resolvedPath = if (entries.containsKey(path)) path
                else entries.keys.firstOrNull { it.equals(path, ignoreCase = true) }
                resolvedPath?.let { name to it }
            }
        } else {
            entries.keys
                .filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
                .sorted()
                .mapIndexed { idx, path -> "Sheet ${idx + 1}" to path }
        }

        return sheetTargets.mapNotNull { (sheetName, path) ->
            val sheetBytes = entries[path] ?: return@mapNotNull null
            val rows = parseWorksheetXmlSax(ByteArrayInputStream(sheetBytes), sharedStrings)
            if (rows.isEmpty()) null else ParsedWorksheet(sheetName, emptyList(), rows)
        }
    }

    private fun newSaxParser() = SAXParserFactory.newInstance().apply {
        isNamespaceAware = true
    }.newSAXParser()

    private fun parseSharedStringsSax(stream: InputStream): List<String> {
        val list = mutableListOf<String>()
        newSaxParser().parse(InputSource(stream.reader(Charset.forName("UTF-8"))), object : DefaultHandler() {
            private var inSi = false
            private var inT = false
            private val sb = StringBuilder()

            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (localName.orEmpty().ifBlank { qName.orEmpty() }) {
                    "si" -> { inSi = true; sb.clear() }
                    "t" -> if (inSi) inT = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inSi && inT) sb.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (localName.orEmpty().ifBlank { qName.orEmpty() }) {
                    "t" -> inT = false
                    "si" -> { inSi = false; list.add(sb.toString()) }
                }
            }
        })
        return list
    }

    private fun parseWorkbookRelsSax(stream: InputStream): Map<String, String> {
        val rels = mutableMapOf<String, String>()
        newSaxParser().parse(InputSource(stream.reader(Charset.forName("UTF-8"))), object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                val tag = localName.orEmpty().ifBlank { qName.orEmpty() }
                if (tag == "Relationship" && attributes != null) {
                    val id = attributes.getValue("Id").orEmpty()
                    val target = attributes.getValue("Target").orEmpty().trimStart('/')
                    if (id.isNotBlank() && target.isNotBlank()) {
                        rels[id] = if (target.startsWith("xl/")) target else "xl/$target"
                    }
                }
            }
        })
        return rels
    }

    private fun parseWorkbookSheetsSax(
        stream: InputStream,
        relMap: Map<String, String>
    ): List<Pair<String, String>> {
        val sheets = mutableListOf<Pair<String, String>>()
        newSaxParser().parse(InputSource(stream.reader(Charset.forName("UTF-8"))), object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                val tag = localName.orEmpty().ifBlank { qName.orEmpty() }
                if (tag == "sheet" && attributes != null) {
                    val name = attributes.getValue("name").orEmpty().ifBlank { "Sheet ${sheets.size + 1}" }
                    val rId = (0 until attributes.length)
                        .firstOrNull { i ->
                            attributes.getLocalName(i) == "id" || attributes.getQName(i).endsWith(":id")
                        }
                        ?.let { attributes.getValue(it) }
                        .orEmpty()
                    val target = relMap[rId]
                        ?: attributes.getValue("sheetId")?.let { "xl/worksheets/sheet$it.xml" }
                    if (!target.isNullOrBlank()) {
                        sheets.add(name to target)
                    }
                }
            }
        })
        return sheets
    }

    private fun parseWorksheetXmlSax(stream: InputStream, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        newSaxParser().parse(InputSource(stream.reader(Charset.forName("UTF-8"))), object : DefaultHandler() {
            private var currentRow = mutableMapOf<Int, String>()
            private var currentColIdx = 0
            private var currentType = ""
            private var inValue = false
            private var inInlineT = false
            private val sb = StringBuilder()

            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (localName.orEmpty().ifBlank { qName.orEmpty() }) {
                    "row" -> currentRow = mutableMapOf()
                    "c" -> {
                        val ref = attributes?.getValue("r")
                        currentColIdx = if (!ref.isNullOrBlank()) columnIndexFromRef(ref) else currentRow.size
                        currentType = attributes?.getValue("t").orEmpty()
                        sb.clear()
                    }
                    "v" -> {
                        inValue = true
                        sb.clear()
                    }
                    "t" -> if (currentType == "inlineStr") {
                        inInlineT = true
                        sb.clear()
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inValue || inInlineT) sb.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (localName.orEmpty().ifBlank { qName.orEmpty() }) {
                    "v" -> {
                        inValue = false
                        val raw = sb.toString()
                        val value = if (currentType == "s") {
                            raw.trim().toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                        } else {
                            raw
                        }
                        currentRow[currentColIdx] = value
                    }
                    "t" -> if (inInlineT) {
                        inInlineT = false
                        currentRow[currentColIdx] = sb.toString()
                    }
                    "row" -> {
                        if (currentRow.isNotEmpty()) {
                            val maxCol = currentRow.keys.maxOrNull() ?: 0
                            rows.add((0..maxCol).map { currentRow[it].orEmpty().trim() })
                        }
                    }
                }
            }
        })
        return rows
    }

    private fun columnIndexFromRef(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
            } else break
        }
        return (col - 1).coerceAtLeast(0)
    }

    private fun parseXlsFallbackAllSheets(bytes: ByteArray): List<ParsedWorksheet> {
        val text = decodeTextWithBom(bytes)
        if (text.contains("<Workbook") && text.contains("<Row")) {
            return parseSpreadsheetMl2003AllSheets(ByteArrayInputStream(text.toByteArray(StandardCharsets.UTF_8)))
        }
        return listOf(ParsedWorksheet("Sheet 1", emptyList(), parseCsv(bytes)))
    }

    private fun parseSpreadsheetMl2003AllSheets(stream: InputStream): List<ParsedWorksheet> {
        val sheets = mutableListOf<ParsedWorksheet>()
        newSaxParser().parse(InputSource(stream.reader(Charset.forName("UTF-8"))), object : DefaultHandler() {
            private var currentSheetName = "Sheet 1"
            private var currentSheetRows = mutableListOf<List<String>>()
            private var currentRow = mutableListOf<String>()
            private var nextCellCol = 0
            private var inData = false
            private var cellHadData = false
            private val sb = StringBuilder()

            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes?) {
                when (localName.orEmpty().ifBlank { qName.orEmpty() }) {
                    "Worksheet" -> {
                        val name = attributes?.let { attrs ->
                            (0 until attrs.length)
                                .firstOrNull { attrs.getLocalName(it) == "Name" || attrs.getQName(it).endsWith(":Name") }
                                ?.let { attrs.getValue(it) }
                        }.orEmpty()
                        currentSheetName = name.ifBlank { "Sheet ${sheets.size + 1}" }
                        currentSheetRows = mutableListOf()
                    }
                    "Row" -> {
                        currentRow = mutableListOf()
                        nextCellCol = 0
                    }
                    "Cell" -> {
                        cellHadData = false
                        val idxAttr = attributes?.let { attrs ->
                            (0 until attrs.length)
                                .firstOrNull { attrs.getLocalName(it) == "Index" || attrs.getQName(it).endsWith(":Index") }
                                ?.let { attrs.getValue(it)?.toIntOrNull() }
                        }
                        if (idxAttr != null && idxAttr - 1 > nextCellCol) {
                            repeat((idxAttr - 1) - nextCellCol) {
                                currentRow.add("")
                            }
                            nextCellCol = idxAttr - 1
                        }
                    }
                    "Data" -> {
                        cellHadData = true
                        inData = true
                        sb.clear()
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inData) sb.append(ch, start, length)
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (localName.orEmpty().ifBlank { qName.orEmpty() }) {
                    "Data" -> {
                        inData = false
                        currentRow.add(sb.toString().trim())
                        nextCellCol++
                    }
                    "Cell" -> {
                        if (!cellHadData) {
                            currentRow.add("")
                            nextCellCol++
                        }
                    }
                    "Row" -> if (currentRow.any { it.isNotBlank() }) currentSheetRows.add(currentRow.toList())
                    "Worksheet" -> if (currentSheetRows.isNotEmpty()) {
                        sheets.add(ParsedWorksheet(currentSheetName, emptyList(), currentSheetRows.toList()))
                    }
                }
            }
        })
        return sheets
    }

    private fun findHeaderRowIndex(rows: List<List<String>>): Int {
        var bestIndex = 0
        var maxScore = -1
        val keywords = listOf(
            "name", "product", "price", "stock", "qty", "quantity", "category", "barcode", "sku",
            "الاسم", "اسم", "اسم المنتج", "سعر", "السعر", "الرصيد", "الكمية", "الكميه", "القسم", "التصنيف", "الفئة", "باركود"
        )
        for (i in 0 until minOf(10, rows.size)) {
            val row = rows[i]
            val score = row.count { cell ->
                val lower = cell.trim().lowercase()
                keywords.any { kw -> lower.contains(kw) }
            }
            if (score > maxScore) {
                maxScore = score
                bestIndex = i
            }
        }
        return if (maxScore > 0) bestIndex else 0
    }
}

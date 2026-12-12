package com.example

import com.example.importer.ImportField
import com.example.importer.SpreadsheetParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SpreadsheetParserTest {

    @Test
    fun parsesAttachedMedicinesCsvCompletelyWithDistinctCategories() {
        val file = File("src/main/assets/medicines_db.csv")
        val bytes = file.readBytes()
        val parsed = SpreadsheetParser.parse("medicines_db.csv", bytes)

        assertEquals(null, parsed.parseError)
        assertTrue("Expected headers", parsed.headers.isNotEmpty())
        assertEquals(ImportField.BARCODE, parsed.autoMapping[0])
        assertEquals(ImportField.NAME_EN, parsed.autoMapping[1])
        assertEquals(ImportField.NAME_AR, parsed.autoMapping[2])
        assertEquals(ImportField.ACTIVE_INGREDIENT, parsed.autoMapping[3])
        assertEquals(ImportField.PRICE, parsed.autoMapping[7])
        assertEquals(ImportField.STOCK, parsed.autoMapping[8])

        val mapped = SpreadsheetParser.mapRows(
            headers = parsed.headers,
            rows = parsed.rows,
            mapping = parsed.autoMapping,
            fileName = parsed.fileName
        )
        assertEquals(351, mapped.size)
        assertEquals(351, mapped.count { it.isValid })
        assertEquals(0, mapped.count { !it.isValid })
        assertEquals(34, mapped.count { it.isDuplicateInFile })
        assertEquals(317, mapped.count { !it.isDuplicateInFile })
        assertTrue(mapped.all { it.product?.section == "medicine" })

        val categories = mapped.mapNotNull { it.product?.categoryEn }.toSet()
        assertEquals("All 11 medicine categories must stay distinct", 11, categories.size)

        // Descriptions and image URLs missing from CSV must remain blank (never fabricated)
        assertTrue(mapped.all { it.product?.descriptionEn?.isBlank() == true })
        assertTrue(mapped.all { it.product?.imageUrl?.isBlank() == true })

        val lastRow = mapped.last().product!!
        assertEquals("6221000000351", lastRow.barcode)
        assertEquals("Tegretol Advance 120 ml", lastRow.nameEn)
    }

    @Test
    fun parsesAttachedSkincareCsvCompletelyWithSubcategoriesAndDistinctBarcodes() {
        val file = File("src/main/assets/skincare_db.csv")
        val bytes = file.readBytes()
        val parsed = SpreadsheetParser.parse("skincare_db.csv", bytes)

        assertEquals(null, parsed.parseError)
        assertTrue("Expected headers", parsed.headers.isNotEmpty())
        assertEquals(ImportField.BARCODE, parsed.autoMapping[0])
        assertEquals(ImportField.NAME_EN, parsed.autoMapping[1])
        assertEquals(ImportField.NAME_AR, parsed.autoMapping[2])
        assertEquals(ImportField.MANUFACTURER, parsed.autoMapping[3])
        assertEquals(ImportField.CATEGORY, parsed.autoMapping[4])
        assertEquals(ImportField.STRENGTH, parsed.autoMapping[5])
        assertEquals(ImportField.PRICE, parsed.autoMapping[6])
        assertEquals(ImportField.STOCK, parsed.autoMapping[7])

        val mapped = SpreadsheetParser.mapRows(
            headers = parsed.headers,
            rows = parsed.rows,
            mapping = parsed.autoMapping,
            fileName = parsed.fileName
        )
        assertEquals(96, mapped.size)
        assertEquals(96, mapped.count { it.isValid })
        assertEquals(0, mapped.count { !it.isValid })
        assertEquals(84, mapped.count { it.isDuplicateInFile })
        assertEquals(12, mapped.count { !it.isDuplicateInFile })
        assertTrue(mapped.all { it.product?.section == "skincare" })

        // Skincare CSV has 96 distinct barcodes across 12 distinct product base names
        val distinctNames = mapped.mapNotNull { it.product?.nameEn }.toSet()
        val distinctKeys = mapped.map { it.stableKey }.toSet()
        assertEquals(12, distinctNames.size)
        assertEquals(96, distinctKeys.size)

        // Categories + subcategories split properly ("Face Care (Cleansers)" -> cat + subcat)
        val subcategories = mapped.mapNotNull { it.product?.subcategoryEn }.filter { it.isNotBlank() }.toSet()
        assertTrue("Expected skincare subcategories extracted", subcategories.size >= 4)

        val lastRow = mapped.last().product!!
        assertEquals("6221000000447", lastRow.barcode)
        assertEquals("Rexona Men Antibacterial Deodorant", lastRow.nameEn)
    }

    @Test
    fun parsesMultiSheetXlsxWithArabicNumeralsDecimalCommasAndExtraColumns() {
        val xlsxBytes = buildTwoSheetXlsx()
        val parsed = SpreadsheetParser.parse("pharmacy_stock.xlsx", xlsxBytes)

        assertEquals(null, parsed.parseError)
        assertEquals(listOf("Medicines", "Cosmetics"), parsed.sheetNames)
        assertEquals(2, parsed.rows.size)
        assertTrue(parsed.headers.contains("Shelf Rack"))

        val mapped = SpreadsheetParser.mapRows(
            headers = parsed.headers,
            rows = parsed.rows,
            mapping = parsed.autoMapping,
            fileName = parsed.fileName
        )
        assertEquals(2, mapped.count { it.isValid })

        val row1 = mapped[0].product!!
        assertEquals("Panadol Extra", row1.nameEn)
        assertEquals("بانادول اكسترا", row1.nameAr)
        assertEquals(128.50, row1.price, 0.001)
        assertEquals(45, row1.stock)
        assertTrue(row1.extraFieldsJson.contains("Shelf Rack"))
        assertTrue(row1.extraFieldsJson.contains("A-12"))

        val row2 = mapped[1].product!!
        assertEquals("CeraVe Cleanser", row2.nameEn)
        assertEquals(128.86, row2.price, 0.001)
        assertEquals("skincare", row2.section)
    }

    @Test
    fun rejectsBinaryOle2XlsWithClearBilingualError() {
        val ole2Header = byteArrayOf(
            0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(),
            0xA1.toByte(), 0xB1.toByte(), 0x1A.toByte(), 0xE1.toByte()
        )
        val parsed = SpreadsheetParser.parse("old_catalog.xls", ole2Header)
        assertNotNull(parsed.parseError)
        assertTrue(parsed.parseError!!.contains(".xlsx"))
        assertTrue(parsed.rows.isEmpty())
    }

    @Test
    fun detectsInvalidAndDuplicateRowsInCsv() {
        val csv = """
            Barcode,Name (EN),Name (AR),Price,Stock,Notes
            111,Panadol,بانادول,55.0,10,Fast acting
            111,Panadol Duplicate,بانادول مكرر,55.0,10,Dup barcode
            222,,,40.0,5,No name
            333,Missing Price,بدون سعر,,12,No price
        """.trimIndent().toByteArray()

        val parsed = SpreadsheetParser.parse("sample.csv", csv)
        val mapped = SpreadsheetParser.mapRows(parsed.headers, parsed.rows, parsed.autoMapping, parsed.fileName)
        assertEquals(4, mapped.size)
        assertTrue(mapped[0].isValid)
        assertFalse(mapped[0].isDuplicateInFile)
        assertTrue(mapped[1].isValid)
        assertTrue(mapped[1].isDuplicateInFile)
        assertFalse(mapped[2].isValid)
        assertTrue(mapped[2].errorReasonAr.isNotBlank())
        assertFalse(mapped[3].isValid)
        assertTrue(mapped[3].errorReasonAr.isNotBlank())
    }

    private fun buildTwoSheetXlsx(): ByteArray {
        val sharedStrings = listOf(
            "Barcode", "Name (EN)", "Name (AR)", "Section", "Price", "Stock", "Shelf Rack",
            "6221001", "Panadol Extra", "بانادول اكسترا", "Medicine", "١٢٨٫٥٠", "٤٥", "A-12",
            "6222001", "CeraVe Cleanser", "غسول سيرافي", "Skincare", "128,86", "12", "B-03"
        )
        val sharedXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${sharedStrings.size}" uniqueCount="${sharedStrings.size}">""")
            sharedStrings.forEach { s ->
                append("<si><t>$s</t></si>")
            }
            append("</sst>")
        }

        fun sheetXml(rows: List<List<Int>>): String = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            rows.forEachIndexed { rIdx, cols ->
                append("""<row r="${rIdx + 1}">""")
                cols.forEachIndexed { cIdx, siIdx ->
                    val colLetter = ('A' + cIdx)
                    append("""<c r="$colLetter${rIdx + 1}" t="s"><v>$siIdx</v></c>""")
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        val sheet1Xml = sheetXml(listOf(listOf(0, 1, 2, 3, 4, 5, 6), listOf(7, 8, 9, 10, 11, 12, 13)))
        val sheet2Xml = sheetXml(listOf(listOf(0, 1, 2, 3, 4, 5, 6), listOf(14, 15, 16, 17, 18, 19, 20)))

        val workbookXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
              <sheets>
                <sheet name="Medicines" sheetId="1" r:id="rId1"/>
                <sheet name="Cosmetics" sheetId="2" r:id="rId2"/>
              </sheets>
            </workbook>
        """.trimIndent()

        val relsXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
              <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
            </Relationships>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun put(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            put("xl/sharedStrings.xml", sharedXml)
            put("xl/workbook.xml", workbookXml)
            put("xl/_rels/workbook.xml.rels", relsXml)
            put("xl/worksheets/sheet1.xml", sheet1Xml)
            put("xl/worksheets/sheet2.xml", sheet2Xml)
        }
        return baos.toByteArray()
    }
}

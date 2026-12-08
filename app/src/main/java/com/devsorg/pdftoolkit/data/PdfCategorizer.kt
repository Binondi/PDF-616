package com.devsorg.pdftoolkit.data

import com.devsorg.pdftoolkit.model.PdfCategory

/**
 * Fast, 100% offline PDF auto-categorizer using word-boundary weighted scoring
 * across filename, source folder, and optional page-1 OCR text.
 */
object PdfCategorizer {

    private data class KeywordRule(
        val regex: Regex,
        val weight: Int = 1
    )

    private fun word(pattern: String, weight: Int = 1): KeywordRule =
        KeywordRule(Regex("\\b$pattern\\b", RegexOption.IGNORE_CASE), weight)

    private fun phrase(text: String, weight: Int = 2): KeywordRule =
        KeywordRule(Regex(Regex.escape(text), RegexOption.IGNORE_CASE), weight)

    private val categoryRules: Map<PdfCategory, List<KeywordRule>> = mapOf(
        PdfCategory.BILLS to listOf(
            word("invoice", 2), word("receipt", 2), word("bill", 2), word("billing", 2),
            word("gst", 2), phrase("tax invoice", 3), word("payment", 1), word("paid", 1),
            phrase("bank statement", 3), phrase("account statement", 3),
            word("emi", 2), word("upi", 2), word("electricity", 2),
            word("recharge", 2), phrase("order summary", 3), phrase("amount due", 2),
            phrase("total amount", 2), word("subtotal", 2), word("transaction", 1)
        ),
        PdfCategory.TICKETS to listOf(
            word("ticket", 2), word("e-ticket", 3), word("eticket", 3),
            phrase("boarding pass", 3), word("pnr", 3), word("flight", 2),
            word("train", 2), word("irctc", 3), word("itinerary", 2),
            word("booking", 2), word("reservation", 2), word("metro", 2),
            phrase("check-in", 2), word("departure", 1), word("arrival", 1),
            word("seat", 1), word("airline", 2)
        ),
        PdfCategory.IDS to listOf(
            word("aadhaar", 3), word("aadhar", 3), word("uidai", 3),
            phrase("pan card", 3), phrase("permanent account number", 3),
            phrase("income tax department", 3), word("pan", 2),
            word("passport", 3), word("license", 2), word("licence", 2),
            phrase("driving licence", 3), phrase("driving license", 3),
            phrase("voter id", 3), word("epic", 2), word("id_card", 3),
            word("idcard", 3), phrase("id card", 3), word("identity", 2),
            word("certificate", 2), phrase("birth certificate", 3),
            word("kyc", 3), word("visa", 2), word("ration", 2),
            phrase("admit card", 3), phrase("hall ticket", 3),
            phrase("date of birth", 2), word("govt", 2), word("government", 1),
            phrase("republic of india", 3), word("ssn", 3), word("id", 1)
        ),
        PdfCategory.STUDY to listOf(
            word("note", 2), word("notes", 2), word("assignment", 2),
            word("syllabus", 3), word("exam", 2), word("exams", 2),
            word("lecture", 2), word("chapter", 2), word("unit", 1),
            word("book", 2), word("ebook", 2), word("textbook", 3),
            word("tutorial", 2), word("question", 2), word("questions", 2),
            word("answer", 2), word("answers", 2), word("solution", 2),
            word("solutions", 2), word("lab", 2), word("slides", 2),
            word("worksheet", 3), word("homework", 3), word("quiz", 2),
            word("university", 2), word("college", 2), word("school", 2),
            word("institute", 2), word("course", 2), word("semester", 2),
            word("module", 2), word("subject", 2), word("handbook", 2),
            word("mathematics", 2), word("math", 2), word("physics", 2),
            word("chemistry", 2), word("biology", 2), word("algorithm", 2),
            word("programming", 2), word("theorem", 2), word("definition", 1),
            word("thesis", 2), word("dissertation", 2), word("journal", 2),
            word("ncert", 3), word("upsc", 3), word("jee", 3), word("neet", 3),
            word("gate", 2), word("study", 2), word("practical", 2)
        ),
        PdfCategory.WORK to listOf(
            word("resume", 3), word("cv", 3), phrase("curriculum vitae", 3),
            phrase("offer letter", 3), word("contract", 2), word("agreement", 2),
            word("nda", 3), word("proposal", 2), word("report", 1),
            word("meeting", 2), word("minutes", 1), word("salary", 2),
            word("payslip", 3), word("project", 1), word("brief", 1),
            word("experience", 1), word("internship", 2), word("portfolio", 2)
        )
    )

    fun categorize(
        fileName: String,
        sourceLabel: String,
        isAppScan: Boolean = false,
        pageOneText: String? = null
    ): PdfCategory {
        val cleanFileName = fileName.replace('_', ' ').replace('-', ' ')
        val cleanSource = sourceLabel.replace('_', ' ').replace('-', ' ')
        val cleanPageOne = pageOneText?.take(2500)

        var bestCategory: PdfCategory? = null
        var bestScore = 0

        for ((category, rules) in categoryRules) {
            var score = 0
            for (rule in rules) {
                if (rule.regex.containsMatchIn(cleanFileName)) {
                    score += rule.weight * 3
                }
                if (rule.regex.containsMatchIn(cleanSource)) {
                    score += rule.weight * 2
                }
                if (!cleanPageOne.isNullOrBlank() && rule.regex.containsMatchIn(cleanPageOne)) {
                    score += rule.weight
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestCategory = category
            }
        }

        if (bestCategory != null && bestScore > 0) {
            return bestCategory
        }

        return if (isAppScan) PdfCategory.SCANS else PdfCategory.OTHER
    }
}

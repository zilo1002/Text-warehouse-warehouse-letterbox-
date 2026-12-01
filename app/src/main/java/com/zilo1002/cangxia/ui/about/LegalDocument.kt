package com.zilo1002.cangxia.ui.about

/**
 * The privacy policy and terms of service are bundled as small Markdown files in assets/legal/
 * (the same text as PRIVACY.md / TERMS.md in the repo root, kept identical by LegalDocumentTest), so they are
 * easy to edit and readable offline. This parser understands only what those files use: #/##/### headings,
 * "- " bullets (indented for a second level), "1. " numbered items, blank-line separated paragraphs and **bold**.
 */
enum class LegalDoc(val asset: String, val title: String, val route: String) {
    PRIVACY("legal/privacy.md", "隐私政策", "privacy"),
    TERMS("legal/terms.md", "服务条款", "terms");

    companion object {
        fun fromRoute(route: String?): LegalDoc? = values().firstOrNull { it.route == route }
    }
}

sealed interface LegalBlock {
    data class Heading(val level: Int, val text: String) : LegalBlock
    data class Paragraph(val text: String) : LegalBlock
    /** [marker] is "•" for bullets or "1." etc. for numbered items; [depth] 0 or 1. */
    data class Item(val marker: String, val text: String, val depth: Int) : LegalBlock
}

private val numbered = Regex("""^(\d+)\.\s+(.*)$""")

fun parseLegalMarkdown(source: String): List<LegalBlock> {
    val blocks = mutableListOf<LegalBlock>()
    val paragraph = StringBuilder()
    fun flush() {
        if (paragraph.isNotEmpty()) blocks += LegalBlock.Paragraph(paragraph.toString())
        paragraph.clear()
    }
    for (raw in source.replace("\r\n", "\n").lines()) {
        val indent = raw.length - raw.trimStart().length
        val line = raw.trim()
        when {
            line.isEmpty() -> flush()
            line.startsWith("#") -> {
                flush()
                val level = line.takeWhile { it == '#' }.length.coerceIn(1, 3)
                blocks += LegalBlock.Heading(level, line.drop(level).trim())
            }
            line.startsWith("- ") -> {
                flush()
                blocks += LegalBlock.Item("•", line.drop(2).trim(), if (indent >= 2) 1 else 0)
            }
            numbered.matches(line) -> {
                flush()
                val m = numbered.find(line)!!
                blocks += LegalBlock.Item("${m.groupValues[1]}.", m.groupValues[2].trim(), if (indent >= 2) 1 else 0)
            }
            else -> {
                // Consecutive plain lines (e.g. the version / date header) stay separate lines in one paragraph.
                if (paragraph.isNotEmpty()) paragraph.append('\n')
                paragraph.append(line)
            }
        }
    }
    flush()
    return blocks
}

/** Splits text on **bold** markers: returns (segment, isBold) pairs; an unmatched ** stays literal. */
fun splitBold(text: String): List<Pair<String, Boolean>> {
    val out = mutableListOf<Pair<String, Boolean>>()
    var rest = text
    while (true) {
        val start = rest.indexOf("**")
        val end = if (start >= 0) rest.indexOf("**", start + 2) else -1
        if (start < 0 || end < 0) {
            if (rest.isNotEmpty()) out += rest to false
            return out
        }
        if (start > 0) out += rest.substring(0, start) to false
        out += rest.substring(start + 2, end) to true
        rest = rest.substring(end + 2)
    }
}

/** Developer contact shown in 关于 and in both documents. */
const val DEVELOPER_NAME = "zilo1002"
const val DEVELOPER_EMAIL = "898298758m@gmail.com"

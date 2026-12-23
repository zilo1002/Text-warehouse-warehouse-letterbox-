package com.zilo1002.cangxia.data

/**
 * Splits one reader text segment into bounded chunks so a very long imported
 * note never becomes a single giant Compose Text layout.
 *
 * 2.5.3 real-device crash: an 82,968-word imported Word note imported fine,
 * but tapping it exited the process. The reader rendered the whole body as
 * one ParaText (one paragraph layout ~100k px tall), which exceeds what the
 * platform text/drawing path can measure and draw at once. Chunking keeps
 * every layout small; the column stacks the chunks, so line order, blank
 * lines and search offsets are preserved.
 *
 * Ranges are (start inclusive, end exclusive) offsets into the original
 * segment text. A newline cut consumes that one '\n': the column stacking
 * the next chunk directly below the previous chunk's last line reproduces
 * the line break, so no blank line is added or lost. All other cuts are
 * contiguous. Concatenating the chunk texts and re-inserting each consumed
 * '\n' therefore reconstructs the original exactly.
 */
object ReaderTextSplit {
    const val MAX_CHARS = 2000

    private val BREAK_AFTER: Set<Char> = setOf(
        ' ', '\t',
        '。', '！', '？', '；', '：', '、', '，',
        '.', '!', '?', ';', ':', ',',
    )

    fun chunks(text: String, maxChars: Int = MAX_CHARS): List<Pair<Int, Int>> {
        require(maxChars >= 2) { "maxChars must be >= 2" }
        if (text.isEmpty()) return listOf(0 to 0)
        val out = ArrayList<Pair<Int, Int>>()
        var start = 0
        val len = text.length
        while (start < len) {
            val remaining = len - start
            if (remaining <= maxChars) {
                out += start to len
                break
            }
            val ideal = start + maxChars // exclusive end candidate
            val windowStart = start + maxChars / 2
            var end = -1
            var next = -1

            // 1) Prefer cutting at a line break near the cap: cut at the '\n'
            //    (previous chunk ends before it, next chunk starts after it).
            //    Skip a '\n' that follows another '\n' so the previous chunk
            //    never ends with a dangling break that would draw a blank line.
            var p = minOf(ideal, len - 1)
            while (p >= windowStart && p > start) {
                if (text[p] == '\n' && text[p - 1] != '\n') {
                    end = p
                    next = p + 1
                    break
                }
                p--
            }

            // 2) Otherwise cut just after the last breakable character in the
            //    trailing window (space or sentence punctuation).
            if (end < 0) {
                var i = ideal
                while (i > windowStart && i > start) {
                    if (text[i - 1] in BREAK_AFTER) {
                        end = i
                        next = i
                        break
                    }
                    i--
                }
            }

            // 3) Hard cut, never splitting a surrogate pair.
            if (end < 0) {
                var e = ideal
                if (e > start + 1 && text[e - 1].isHighSurrogate()) e--
                end = e
                next = e
            }

            if (end <= start) { // guarantee progress on any pathological input
                end = start + 1
                next = end
            }
            out += start to end
            start = next
        }
        return out
    }
}

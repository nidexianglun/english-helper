package com.enghelper

/**
 * 答题判断内核：内置规则（与 ocr_answer.py 同源），
 * 规则未命中返回 index=-1，可由上层接 LLM。
 */
object AnswerEngine {

    data class Result(val index: Int, val answerText: String?, val reason: String)

    // 固定搭配
    private val collocations = mapOf(
        "be good at" to "at", "be interested in" to "in",
        "look forward to" to "to", "be used to" to "to",
        "be afraid of" to "of", "be proud of" to "of",
        "depend on" to "on", "insist on" to "on",
        "agree with" to "with", "because of" to "of",
    )

    // 时态信号词
    private val tenseSignals = listOf(
        "yesterday" to "past", "ago" to "past", "last" to "past",
        "now" to "present_cont", "tomorrow" to "future", "will" to "future",
        "already" to "present_perfect", "since" to "present_perfect",
    )

    // be 动词主语映射
    private val beForms = mapOf(
        "i" to "am", "you" to "are", "we" to "are", "they" to "are",
        "he" to "is", "she" to "is", "it" to "is",
    )

    fun solve(stem: String, options: List<String>): Result {
        val low = stem.lowercase()
        val cleaned = options.map { it.substringAfterFirst(')').substringAfterLast(')')
            .substringAfter('.').substringAfter('、').trim() }

        // 1) be 动词
        val beSet = setOf("am", "is", "are", "was", "were", "be", "been", "being")
        if (cleaned.all { it in beSet } && beSet.size >= 2) {
            val subj = listOf("i", "you", "we", "they", "he", "she", "it")
                .firstOrNull { Regex("\\b$it\\b").containsMatchIn(low) }
            if (subj != null) {
                var tense = "present"
                for ((sig, t) in tenseSignals) if (low.contains(sig)) { tense = t; break }
                val want = when {
                    tense == "past" && subj in setOf("i", "he", "she", "it") -> "was"
                    tense == "past" -> "were"
                    else -> beForms[subj] ?: ""
                }
                val idx = cleaned.indexOfFirst { it.equals(want, true) }
                if (idx >= 0) return Result(idx, options[idx], "主语 $subj + 时态 → $want")
            }
        }

        // 2) 固定搭配
        for ((phrase, tail) in collocations) {
            if (low.contains(phrase)) {
                val idx = cleaned.indexOfFirst { it.equals(tail, true) }
                if (idx >= 0) return Result(idx, options[idx], "固定搭配 $phrase")
            }
        }

        // 未命中
        return Result(-1, null, "规则未命中，需 LLM 兜底")
    }

    private fun String.substringAfterFirst(ch: Char): String {
        val i = indexOf(ch)
        return if (i >= 0) substring(i + 1) else this
    }
}

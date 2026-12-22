package com.zilo1002.cangxia.data

/** 2.0.8: tags are saved comma-joined, so a tag itself can never hold a comma. */
object TagText {
    private val separators = Regex("[,，、]")

    /** One typed entry as clean tags: split on commas, no leading '#', no blanks, no repeats. */
    fun split(input: String): List<String> =
        input.split(separators).map { it.trim().removePrefix("#").trim() }.filter { it.isNotEmpty() }.distinct()

    /** A single tag name (rename): commas become spaces so it stays one tag. */
    fun single(input: String): String =
        input.replace(separators, " ").trim().removePrefix("#").trim().replace(Regex("\\s+"), " ")

    /** How many notes carry each tag. */
    fun counts(tagLists: List<List<String>>): Map<String, Int> =
        tagLists.flatMap { it.distinct() }.groupingBy { it }.eachCount()
}


/** Shared semantics for the existing-tag multi-select controls in the editor and bulk actions. */
object TagSelection {
    fun options(existing: List<String>, typed: String = ""): List<String> =
        (existing + TagText.split(typed)).map { it.trim().removePrefix("#").trim() }.filter { it.isNotEmpty() }.distinct()

    fun toggle(selected: Set<String>, tag: String): Set<String> =
        if (tag in selected) selected - tag else selected + tag
}

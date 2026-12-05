package io.legado.app.ui.main.bookshelf

import java.text.Collator
import java.util.Locale

/**
 * 书架字母索引：把书名/作者映射到拼音首字母桶。
 *
 * 工程内没有拼音库，这里用 [Collator]（中文按拼音排序）配合每个声母的边界汉字做二分，
 * 得到汉字所属首字母；英文字母直接取大写，其余（数字、符号、日文假名等）统一归 `#`。
 * 多音字按排序边界归类，可能与口读拼音不同，但对"跳转定位"够用。
 */
internal object BookshelfAlphabet {

    /** 索引条展示顺序：拼音没有 I/U/V，避免出现点了跳不动的空桶。 */
    val letters: List<String> = listOf(
        "A", "B", "C", "D", "E", "F", "G", "H",
        "J", "K", "L", "M", "N", "O", "P", "Q",
        "R", "S", "T", "W", "X", "Y", "Z", "#",
    )

    /** 各声母的首个汉字（按中文 Collator 顺序的边界）。 */
    private val boundaries: List<Pair<String, String>> = listOf(
        "阿" to "A",
        "八" to "B",
        "擦" to "C",
        "搭" to "D",
        "蛾" to "E",
        "发" to "F",
        "噶" to "G",
        "哈" to "H",
        "击" to "J",
        "喀" to "K",
        "垃" to "L",
        "妈" to "M",
        "拿" to "N",
        "哦" to "O",
        "啪" to "P",
        "期" to "Q",
        "然" to "R",
        "撒" to "S",
        "塌" to "T",
        "挖" to "W",
        "昔" to "X",
        "压" to "Y",
        "匝" to "Z",
    )

    private val collator: Collator = Collator.getInstance(Locale.CHINA)

    /** 取首个有效字符所属的首字母桶。 */
    fun bucketOf(text: String): String {
        val first = text.asSequence()
            .map { it }
            .firstOrNull { it.isLetterOrDigit() } ?: return "#"
        if (first in 'A'..'Z' || first in 'a'..'z') return first.uppercaseChar().toString()
        if (first !in '\u4E00'..'\u9FFF') return "#"
        val target = first.toString()
        var result = "#"
        for ((boundary, letter) in boundaries) {
            if (collator.compare(target, boundary) >= 0) {
                result = letter
            } else {
                break
            }
        }
        return result
    }

    /** 按已排序的书名/作者列表切出 (首字母, 首本书下标) 段，空桶不返回。 */
    fun <T> sections(items: List<T>, textOf: (T) -> String): List<Pair<String, Int>> {
        val result = ArrayList<Pair<String, Int>>(letters.size)
        var currentLetter: String? = null
        items.forEachIndexed { index, item ->
            val letter = bucketOf(textOf(item))
            if (letter != currentLetter) {
                if (result.none { it.first == letter }) {
                    result += letter to index
                }
                currentLetter = letter
            }
        }
        return result.sortedBy { letters.indexOf(it.first).let { i -> if (i < 0) letters.size else i } }
    }
}

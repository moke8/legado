package io.legado.app.help.source

import io.legado.app.data.entities.BookSourcePart

/**
 * 书源搜索类型。
 *
 * 自动识别无法可靠覆盖全部混合源，用户可以在书源管理里手动覆盖。
 * 手动值保存在 BookSource.searchTypes，搜索与管理列表都只通过这里取类型。
 */
object SourceSearchTypes {
    const val ALL = "all"
    const val NOVEL = "novel"
    const val COMIC = "comic"
    const val VIDEO = "video"
    const val AUDIO = "audio"

    val codes: List<String> = listOf(NOVEL, COMIC, VIDEO, AUDIO)
    val searchOrder: List<String> = listOf(ALL, COMIC, NOVEL, VIDEO, AUDIO)
    val filterOrder: List<String> = listOf(ALL, NOVEL, COMIC, VIDEO, AUDIO)

    private val novelKeywords = listOf(
        "小说", "小說", "文学", "文學", "轻小说", "輕小說", "电子书", "電子書"
    )
    private val comicKeywords = listOf("漫画", "漫畫", "图集", "圖集", "条漫", "條漫")
    private val videoKeywords = listOf(
        "视频", "視頻", "短剧", "短劇", "影视", "影視", "影院", "电影", "電影", "直播"
    )
    private val audioKeywords = listOf(
        "音频", "音頻", "有声", "有聲", "听书", "聽書", "广播", "廣播"
    )

    fun label(code: String): String = when (code) {
        ALL -> "全部"
        NOVEL -> "小说"
        COMIC -> "漫画"
        VIDEO -> "视频"
        AUDIO -> "音频"
        else -> code
    }

    fun parseManual(raw: String?): Set<String> =
        raw?.split(',')?.map { it.trim() }?.filter { it in codes }?.toSet().orEmpty()

    fun autoTypes(part: BookSourcePart): Set<String> {
        val result = linkedSetOf<String>()
        when (part.bookSourceType) {
            1 -> result.add(AUDIO)
            2 -> result.add(COMIC)
            3 -> result.add(NOVEL)
            4 -> result.add(VIDEO)
        }
        val text = part.bookSourceName + " " + part.bookSourceGroup.orEmpty()
        if (novelKeywords.any { text.contains(it) }) result.add(NOVEL)
        if (comicKeywords.any { text.contains(it) }) result.add(COMIC)
        if (videoKeywords.any { text.contains(it) }) result.add(VIDEO)
        if (audioKeywords.any { text.contains(it) }) result.add(AUDIO)
        if (result.isEmpty()) result.add(NOVEL)
        return result
    }

    fun supports(part: BookSourcePart): Set<String> {
        val manual = parseManual(part.searchTypes)
        return manual.ifEmpty { autoTypes(part) }
    }

    fun supports(part: BookSourcePart, code: String): Boolean =
        code == ALL || code in supports(part)

    fun filter(parts: List<BookSourcePart>, code: String): List<BookSourcePart> =
        if (code == ALL) parts else parts.filter { supports(it, code) }

    fun manualValue(types: Set<String>): String? {
        val ordered = codes.filter { it in types }
        return if (ordered.isEmpty()) null else ordered.joinToString(",")
    }

    fun summary(part: BookSourcePart): String =
        supports(part).map(::label).joinToString(" · ")

    fun isInvalid(part: BookSourcePart): Boolean =
        part.bookSourceGroup.orEmpty().split(',').any { group ->
            val value = group.trim()
            value.contains("失效") || value == "校验超时"
        }
}

package com.lowprice.app.domain

data class SharedProductDraft(
    val url: String,
    val platform: Platform,
    val suggestedName: String?,
    val originalText: String
)

/**
 * Offline parser for Android's ACTION_SEND text payload.
 *
 * It never fetches the product page: the share text itself usually contains the
 * title, while PDD/Taobao pages are guarded by login walls. Platform and URL are
 * reliable; the title is best-effort and always editable before saving.
 */
object ShareParser {

    private val urlRegex = Regex("""https?://[^\s\u3000<>"“”"']+""", RegexOption.IGNORE_CASE)
    private val quotedTitleRegex = Regex("""[「『“"]([^」』”"]{2,120})[」』”"]""")
    private val platformTagRegex = Regex("""【\s*(拼多多|淘宝|天猫|京东|京东商城)\s*】""")
    private val trailingJunk = charArrayOf(
        '。', '，', ',', '.', '!', '！', '?', '？', '；', ';', '：', ':',
        '）', ')', '】', ']', '」', '』', '”', '"', '\''
    )

    private val noisePhrases = listOf(
        "点击链接直接打开",
        "或者淘宝搜索直接打开",
        "淘宝搜索直接打开",
        "复制链接",
        "打开淘宝",
        "打开拼多多",
        "假一赔四",
        "正品保障",
        "官方正品",
        "限时优惠",
        "领券购买"
    )

    private val genericNames = setOf(
        "淘宝", "天猫", "拼多多", "京东", "京东商城", "商品", "商品详情",
        "点击链接直接打开", "分享", "好物分享"
    )

    fun parse(text: String?, extraTitle: String? = null): SharedProductDraft? {
        val original = cleanText(text.orEmpty())
        val urls = urlRegex.findAll(original).map { match ->
            match.value.trimEnd(*trailingJunk)
        }.filter { it.length > 8 }.toList()
        val url = urls.firstOrNull() ?: return null

        val platform = Platform.detectFromUrl(url)
            ?: detectPlatformFromText(original)
            ?: Platform.OTHER

        val title = extractTitle(original, extraTitle)
        return SharedProductDraft(
            url = url,
            platform = platform,
            suggestedName = title,
            originalText = original
        )
    }

    private fun cleanText(value: String): String =
        value.replace("\u200B", "")
            .replace("\uFEFF", "")
            .replace('\u00A0', ' ')
            .trim()

    private fun detectPlatformFromText(text: String): Platform? = when {
        text.contains("拼多多") -> Platform.PINDUODUO
        text.contains("淘宝") || text.contains("天猫") -> Platform.TAOBAO
        text.contains("京东") -> Platform.JD
        else -> null
    }

    private fun extractTitle(text: String, extraTitle: String?): String? {
        val quoted = quotedTitleRegex.findAll(text)
            .map { normalizeName(it.groupValues[1]) }
            .filter { isUsableName(it) }
            .maxByOrNull { it.length }
        if (quoted != null) return quoted

        val cleanedExtra = normalizeName(extraTitle.orEmpty())
        if (isUsableName(cleanedExtra)) return cleanedExtra

        // Without quotation marks, use the longest meaningful line after removing
        // links, platform badges and invitation copy.
        val remaining = text
            .replace(urlRegex, " ")
            .replace(platformTagRegex, " ")
        val candidates = remaining
            .split(Regex("""[\r\n]+"""))
            .flatMap { line -> line.split(Regex("""\s{2,}""")) }
            .map { normalizeName(it) }
            .filter { isUsableName(it) }
            .filterNot { name -> noisePhrases.any { it == name } }
        return candidates.maxByOrNull { it.length }
    }

    private fun normalizeName(value: String): String {
        var name = value.trim()
            .replace(Regex("""^[\s\-—|｜·•:：]+"""), "")
            .replace(Regex("""[\s\-—|｜·•:：]+$"""), "")
        noisePhrases.forEach { phrase ->
            name = name.replace(phrase, " ")
        }
        name = name.replace(platformTagRegex, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return name
    }

    private fun isUsableName(value: String): Boolean =
        value.length in 2..120 &&
            value.lowercase() !in genericNames.map { it.lowercase() }.toSet() &&
            !urlRegex.matches(value)
}

package com.lowprice.app.domain

import androidx.compose.ui.graphics.Color

/**
 * Shopping platforms supported by the local price archive.
 *
 * The storage key is stable and independent of the display name, so labels can be
 * localised later without migrating existing databases.
 */
enum class Platform(
    val storageKey: String,
    val displayName: String,
    val shortName: String,
    val accent: Color
) {
    PINDUODUO("pinduoduo", "拼多多", "拼", Color(0xFFD85950)),
    TAOBAO("taobao", "淘宝", "淘", Color(0xFFD98645)),
    JD("jd", "京东", "京", Color(0xFFC45752)),
    OTHER("other", "其他", "其", Color(0xFF7E8084));

    companion object {
        fun fromStorage(value: String?): Platform =
            entries.firstOrNull { it.storageKey == value } ?: OTHER

        fun detectFromUrl(url: String?): Platform? {
            val value = url?.lowercase() ?: return null
            return when {
                value.contains("yangkeduo.com") ||
                    value.contains("pinduoduo.com") ||
                    value.contains("pdd.com") -> PINDUODUO

                value.contains("taobao.com") ||
                    value.contains("tmall.com") ||
                    value.contains("tb.cn") -> TAOBAO

                value.contains("jd.com") ||
                    value.contains("jd.hk") ||
                    value.contains("3.cn") -> JD

                else -> null
            }
        }
    }
}

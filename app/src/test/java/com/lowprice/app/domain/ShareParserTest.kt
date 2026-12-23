package com.lowprice.app.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ShareParserTest {

    private val taobaoShare = """
        【淘宝】假一赔四 https://e.tb.cn/h.jq8dJLshmZ0DFV3?tk=qebV6jcTGfa CZ225 「bilibili哔哩哔哩原神FES2026×支付宝全国通用标准交通卡」
        点击链接直接打开 或者 淘宝搜索直接打开
    """.trimIndent()

    @Test
    fun `parses taobao share text offline`() {
        val draft = ShareParser.parse(taobaoShare)

        assertThat(draft).isNotNull()
        assertThat(draft!!.platform).isEqualTo(Platform.TAOBAO)
        assertThat(draft.url).isEqualTo("https://e.tb.cn/h.jq8dJLshmZ0DFV3?tk=qebV6jcTGfa")
        assertThat(draft.suggestedName)
            .isEqualTo("bilibili哔哩哔哩原神FES2026×支付宝全国通用标准交通卡")
    }

    @Test
    fun `pdd url only share keeps a null title`() {
        val draft = ShareParser.parse("https://mobile.yangkeduo.com/goods2.html?ps=fx1GRbN2WB")

        assertThat(draft).isNotNull()
        assertThat(draft!!.platform).isEqualTo(Platform.PINDUODUO)
        assertThat(draft.suggestedName).isNull()
    }

    @Test
    fun `uses extra title when there is no quoted title`() {
        val draft = ShareParser.parse(
            text = "https://item.jd.com/100012043978.html",
            extraTitle = "索尼降噪耳机"
        )

        assertThat(draft!!.platform).isEqualTo(Platform.JD)
        assertThat(draft.suggestedName).isEqualTo("索尼降噪耳机")
    }

    @Test
    fun `rejects text without a link`() {
        assertThat(ShareParser.parse("只是一段普通文字，没有链接")).isNull()
        assertThat(ShareParser.parse(null)).isNull()
    }
}

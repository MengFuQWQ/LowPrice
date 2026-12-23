package com.lowprice.app.domain

/**
 * Where a particularly low price came from. Kept as a small closed set so the
 * history stays comparable across platforms.
 */
enum class PriceSource(val storageKey: String, val label: String) {
    DUODUO_VIDEO("duoduo_video", "多多视频"),
    TAO_GOLD("tao_gold", "淘金币"),
    BILLION_SUBSIDY("billion_subsidy", "百亿补贴"),
    NATIONAL_SUBSIDY("national_subsidy", "国补"),
    HOME("home", "主页"),
    JIANJIAN_CARD("jianjian_card", "减减卡"),
    THREE_ORDER_DISCOUNT("three_order_discount", "三单折扣"),
    EGG_SMASH("egg_smash", "砸金蛋"),
    COUPON("coupon", "神券");

    companion object {
        fun fromStorage(value: String?): PriceSource? =
            entries.firstOrNull { it.storageKey == value }
    }
}

package com.lowprice.app.domain

data class ShareRecord(
    val priceCents: Long,
    val recordedAt: Long,
    val note: String?,
    val source: PriceSource?,
    val recordUuid: String = ""
)

data class ShareSpec(
    val specName: String,
    val merchant: String,
    val quantity: Double,
    val records: List<ShareRecord>,
    val specUuid: String = ""
)

data class ShareProduct(
    val name: String,
    val platform: Platform,
    val productUrl: String,
    val specs: List<ShareSpec>,
    val tag: String = "",
    val groupId: String = ""
)

data class ShareBundle(val products: List<ShareProduct>)

data class ImportSummary(
    val newProducts: Int,
    val mergedProducts: Int,
    val newRecords: Int,
    val skippedRecords: Int
) {
    val message: String
        get() = buildString {
            append("导入完成：新增 $newProducts 件")
            if (mergedProducts > 0) append("，合并 $mergedProducts 件")
            append("，新增 $newRecords 条价格")
            if (skippedRecords > 0) append("，跳过 $skippedRecords 条重复记录")
        }
}

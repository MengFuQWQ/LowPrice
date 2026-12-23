package com.lowprice.app.domain

import java.util.Base64
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.Deflater
import java.util.zip.Inflater
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Compact, encrypted text format for exchanging product history.
 *
 * Layout: `LP1.` + Base64URL(IV + AES-GCM(deflate(binary payload)))
 * Version 3 preserves stable identities and exact instants. Images stay local.
 */
object ShareCodec {
    private const val PREFIX = "LP1."
    private const val VERSION = 3
    private const val MAX_PRODUCTS = 500
    private const val MAX_SPECS = 1_000
    private const val MAX_BYTES = 8 * 1024 * 1024
    private const val MAX_RECORDS = 20_000
    private const val MAX_TEXT_BYTES = 8_192

    private val key: SecretKeySpec by lazy {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("LowPrice share key v1".toByteArray(StandardCharsets.UTF_8))
        SecretKeySpec(digest, "AES")
    }

    fun encode(bundle: ShareBundle): String {
        require(bundle.products.isNotEmpty()) { "没有可导出的商品" }
        require(bundle.products.size <= MAX_PRODUCTS) { "一次最多导出 $MAX_PRODUCTS 件商品" }
        val payload = encodePayload(bundle)
        val packed = deflate(payload)
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(PREFIX.toByteArray(StandardCharsets.UTF_8))
        val encrypted = cipher.doFinal(packed)
        val body = iv + encrypted
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(body)
    }

    fun decode(raw: String): ShareBundle {
        val compact = raw.trim().replace(Regex("\\s+"), "")
        if (!compact.startsWith(PREFIX)) throw IllegalArgumentException("分享码格式不正确")
        val bodyText = compact.removePrefix(PREFIX)
        val body = runCatching {
            Base64.getUrlDecoder().decode(bodyText)
        }.recoverCatching {
            Base64.getDecoder().decode(bodyText)
        }.getOrElse { throw IllegalArgumentException("分享码内容损坏") }
        if (body.size < 13) throw IllegalArgumentException("分享码内容不完整")
        val iv = body.copyOfRange(0, 12)
        val encrypted = body.copyOfRange(12, body.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(PREFIX.toByteArray(StandardCharsets.UTF_8))
        val packed = runCatching { cipher.doFinal(encrypted) }
            .getOrElse { throw IllegalArgumentException("分享码校验失败，可能不完整或不是本 App 生成") }
        val payload = runCatching { inflate(packed) }
            .getOrElse { throw IllegalArgumentException("分享码解压失败") }
        return decodePayload(payload)
    }

    private fun encodePayload(bundle: ShareBundle): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(VERSION)
        writeVarint(out, bundle.products.size.toLong())
        bundle.products.forEach { product ->
            require(product.specs.size in 1..MAX_SPECS) { "每件商品最多支持 $MAX_SPECS 个规格" }
            writeText(out, product.groupId)
            writeText(out, product.name)
            writeText(out, product.platform.storageKey)
            writeText(out, product.productUrl)
            writeText(out, product.tag)
            writeVarint(out, product.specs.size.toLong())
            product.specs.forEach { spec ->
                require(spec.records.size <= MAX_RECORDS) { "单个规格最多支持 $MAX_RECORDS 条记录" }
                writeText(out, spec.specUuid)
                writeText(out, spec.specName)
                writeText(out, spec.merchant)
                require(spec.quantity.isFinite() && spec.quantity > 0) { "规格数量无效" }
                writeVarint(out, spec.quantity.toBits())
                writeVarint(out, spec.records.size.toLong())
                spec.records.forEach { record ->
                    writeText(out, record.recordUuid)
                    writeVarint(out, record.priceCents)
                    writeVarint(out, record.recordedAt)
                    out.write(record.source?.ordinal?.plus(1) ?: 0)
                    writeText(out, record.note.orEmpty())
                }
            }
        }
        return out.toByteArray()
    }

    private fun decodePayload(bytes: ByteArray): ShareBundle {
        val reader = Reader(bytes)
        val version = reader.readByte()
        if (version !in 2..VERSION) throw IllegalArgumentException("分享码版本不支持")
        val productCount = reader.readCount(MAX_PRODUCTS)
        val products = ArrayList<ShareProduct>(productCount)
        repeat(productCount) {
            val groupId = if (version >= 3) reader.readText() else ""
            val name = reader.readText().ifBlank { "未命名商品" }
            val platform = Platform.fromStorage(reader.readText())
            val url = reader.readText()
            val tag = reader.readText()
            val specCount = reader.readCount(MAX_SPECS)
            val specs = ArrayList<ShareSpec>(specCount)
            repeat(specCount) {
                val specUuid = if (version >= 3) reader.readText() else ""
                val specName = reader.readText().ifBlank { Product.DEFAULT_SPEC_NAME }
                val merchant = reader.readText()
                val quantity = if (version >= 3) Double.fromBits(reader.readVarint())
                    else reader.readVarint().coerceAtLeast(1L) / 1000.0
                require(quantity.isFinite() && quantity > 0) { "规格数量无效" }
                val recordCount = reader.readCount(MAX_RECORDS)
                val records = ArrayList<ShareRecord>(recordCount)
                repeat(recordCount) {
                    val recordUuid = if (version >= 3) reader.readText() else ""
                    val price = reader.readVarint()
                    val recordedAt = if (version >= 3) reader.readVarint() else {
                        val day = reader.readVarint()
                        val minute = reader.readCount(1439)
                        LocalDate.ofEpochDay(day).atTime(minute / 60, minute % 60)
                            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }
                    val source = reader.readByte()
                    val note = reader.readText()
                    records += ShareRecord(
                        priceCents = price,
                        recordedAt = recordedAt,
                        note = note.ifBlank { null },
                        source = PriceSource.entries.getOrNull(source - 1),
                        recordUuid = recordUuid
                    )
                }
                specs += ShareSpec(specName, merchant, quantity, records, specUuid)
            }
            products += ShareProduct(name, platform, url, specs, tag, groupId)
        }
        if (!reader.finished()) throw IllegalArgumentException("分享码包含多余内容")
        return ShareBundle(products)
    }

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION, true)
        deflater.setInput(input)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (!deflater.finished()) {
            val count = deflater.deflate(buffer)
            out.write(buffer, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun inflate(input: ByteArray): ByteArray {
        val inflater = Inflater(true)
        inflater.setInput(input)
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (!inflater.finished()) {
            val count = inflater.inflate(buffer)
            if (count == 0) {
                if (inflater.needsDictionary() || inflater.needsInput()) break
                throw IllegalArgumentException("压缩数据不完整")
            }
            out.write(buffer, 0, count)
            if (out.size() > MAX_BYTES) throw IllegalArgumentException("数据过大")
        }
        inflater.end()
        return out.toByteArray()
    }

    private fun writeText(out: ByteArrayOutputStream, value: String) {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_TEXT_BYTES) { "字段过长" }
        writeVarint(out, bytes.size.toLong())
        out.write(bytes)
        require(out.size() <= MAX_BYTES) { "分享数据超过 8 MB，请分批导出" }
    }

    private fun writeVarint(out: ByteArrayOutputStream, value: Long) {
        var v = value
        while (v and 0x7FL.inv() != 0L) {
            out.write(((v and 0x7F) or 0x80).toInt())
            v = v ushr 7
        }
        out.write(v.toInt())
    }

    private class Reader(private val data: ByteArray) {
        private var index = 0

        fun readByte(): Int {
            if (index >= data.size) throw IllegalArgumentException("数据提前结束")
            return data[index++].toInt() and 0xFF
        }

        fun readVarint(): Long {
            var result = 0L
            var shift = 0
            while (shift < 64) {
                val b = readByte()
                result = result or ((b and 0x7F).toLong() shl shift)
                if (b and 0x80 == 0) return result
                shift += 7
            }
            throw IllegalArgumentException("数据长度异常")
        }

        fun readCount(max: Int): Int {
            val value = readVarint()
            if (value < 0 || value > max) throw IllegalArgumentException("数据数量异常")
            return value.toInt()
        }

        fun readText(): String {
            val length = readCount(MAX_TEXT_BYTES)
            if (index + length > data.size) throw IllegalArgumentException("文本长度异常")
            val value = String(data, index, length, StandardCharsets.UTF_8)
            index += length
            return value
        }

        fun finished(): Boolean = index == data.size
    }
}

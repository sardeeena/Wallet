package com.example.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

object BtcUnits {
    const val SATOSHIS_PER_BTC: Long = 100_000_000L
    const val DEFAULT_DEMO_BALANCE_SATS: Long = 500_000_000L // 5.00000000 BTC
    const val MAX_BPS: Int = 10_000 // 100.00%
}

object BtcFormatter {

    fun formatBtc(
        satoshis: Long,
        precision: Int = 8,
        includeSuffix: Boolean = true
    ): String {
        val clampedPrecision = precision.coerceIn(2, 8)
        val isNegative = satoshis < 0
        val absSats = if (satoshis == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(satoshis)
        val wholeBtc = absSats / BtcUnits.SATOSHIS_PER_BTC
        val remSats = absSats % BtcUnits.SATOSHIS_PER_BTC

        val divisor = pow10(8 - clampedPrecision)
        val roundedFraction = (remSats + divisor / 2) / divisor
        val maxFraction = pow10(clampedPrecision)
        val finalWhole = if (roundedFraction >= maxFraction) wholeBtc + 1 else wholeBtc
        val finalFraction = if (roundedFraction >= maxFraction) 0L else roundedFraction

        val sign = if (isNegative) "-" else ""
        val fracStr = finalFraction.toString().padStart(clampedPrecision, '0')
        val formattedNumber = "$sign$finalWhole.$fracStr"
        return if (includeSuffix) "$formattedNumber BTC" else formattedNumber
    }

    fun formatBtcCompact(satoshis: Long): String {
        val bd = BigDecimal(satoshis).divide(BigDecimal(BtcUnits.SATOSHIS_PER_BTC), 8, RoundingMode.HALF_UP)
        val stripped = bd.stripTrailingZeros()
        val scale = stripped.scale().coerceAtLeast(2).coerceAtMost(8)
        return "${bd.setScale(scale, RoundingMode.HALF_UP).toPlainString()} BTC"
    }

    fun formatSatoshis(satoshis: Long, includeSuffix: Boolean = true): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(satoshis)
        return if (includeSuffix) "$formatted sats" else formatted
    }

    fun formatPercentFromBps(bps: Int): String {
        val whole = bps / 100
        val frac = kotlin.math.abs(bps % 100)
        return "$whole.${frac.toString().padStart(2, '0')}%"
    }

    fun parseBtcToSatoshis(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) return null
            val satsBd = bd.multiply(BigDecimal(BtcUnits.SATOSHIS_PER_BTC))
            // Reject sub-satoshi fractional digits beyond 8 decimals
            if (satsBd.stripTrailingZeros().scale() > 0) return null
            satsBd.longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun parseSatoshisInput(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return cleaned.toLongOrNull()?.takeIf { it >= 0L }
    }

    fun satoshisToEditableBtc(satoshis: Long): String {
        if (satoshis == 0L) return "0"
        val bd = BigDecimal(satoshis).divide(BigDecimal(BtcUnits.SATOSHIS_PER_BTC), 8, RoundingMode.UNNECESSARY)
        return bd.stripTrailingZeros().toPlainString()
    }

    private fun pow10(exp: Int): Long {
        var result = 1L
        repeat(exp) { result *= 10L }
        return result
    }
}

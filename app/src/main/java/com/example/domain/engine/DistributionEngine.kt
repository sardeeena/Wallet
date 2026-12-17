package com.example.domain.engine

import com.example.domain.model.AutomatedRuleType
import com.example.domain.model.BtcFormatter
import com.example.domain.model.BtcUnits
import com.example.domain.model.DemoWallet
import com.example.domain.model.DistributionMethod
import com.example.domain.model.DistributionSimulationPlan
import com.example.domain.model.FeeTier
import com.example.domain.model.ScheduleFrequency
import com.example.domain.model.ScheduledEventPreview
import com.example.domain.model.WalletAllocationLine
import java.math.BigInteger
import java.util.Calendar
import kotlin.random.Random

object WalletValidator {
    private val validDemoIdRegex = Regex("^[A-Z0-9][A-Z0-9_-]{2,31}$")

    fun validateWalletInput(
        name: String,
        demoIdentifier: String,
        existingWallets: List<DemoWallet>,
        editingWalletId: Long? = null
    ): List<String> {
        val errors = mutableListOf<String>()
        val trimmedName = name.trim()
        val normalizedId = demoIdentifier.trim().uppercase()

        if (trimmedName.isEmpty()) {
            errors.add("Wallet name is required.")
        } else if (trimmedName.length < 2) {
            errors.add("Wallet name must be at least 2 characters.")
        }

        if (normalizedId.isEmpty()) {
            errors.add("Demo wallet identifier is required.")
        } else if (!validDemoIdRegex.matches(normalizedId)) {
            errors.add("Identifier must be 3–32 uppercase letters, digits, hyphens, or underscores (e.g., DEMO-WALLET-001).")
        } else {
            val duplicate = existingWallets.any {
                it.id != editingWalletId && it.demoIdentifier.equals(normalizedId, ignoreCase = true)
            }
            if (duplicate) {
                errors.add("Duplicate demo identifier: \"$normalizedId\" is already assigned.")
            }
        }

        return errors
    }

    fun isLikelyRealBitcoinAddress(identifier: String): Boolean {
        val trimmed = identifier.trim()
        return trimmed.startsWith("bc1", ignoreCase = true) ||
            trimmed.startsWith("tb1", ignoreCase = true) ||
            ((trimmed.startsWith("1") || trimmed.startsWith("3")) && trimmed.length in 26..35)
    }
}

object DistributionEngine {

    /**
     * Simulated SegWit vByte size calculation:
     * 10 vB header + 1 input (68 vB) + outputCount * 31 vB (+ 31 vB change output if change exists)
     */
    fun estimateTransactionVBytes(outputCount: Int, hasChangeOutput: Boolean): Int {
        val safeOutputs = outputCount.coerceAtLeast(1)
        val totalOutputs = safeOutputs + if (hasChangeOutput) 1 else 0
        return 10 + 68 + (totalOutputs * 31)
    }

    fun calculateSimulatedFeeSats(vBytes: Int, feeTier: FeeTier): Long {
        return vBytes.toLong() * feeTier.satPerVByte.toLong()
    }

    fun computePercentageBps(amountSats: Long, totalSats: Long): Int {
        if (totalSats <= 0L || amountSats <= 0L) return 0
        val numerator = BigInteger.valueOf(amountSats).multiply(BigInteger.valueOf(BtcUnits.MAX_BPS.toLong()))
        val denominator = BigInteger.valueOf(totalSats)
        return numerator.divide(denominator).toInt()
    }

    fun calculateEqual(
        sourceBalanceSats: Long,
        requestedAmountSats: Long,
        retainedAmountSats: Long,
        wallets: List<DemoWallet>,
        feeTier: FeeTier = FeeTier.STANDARD
    ): DistributionSimulationPlan {
        val errors = validateCommonInputs(sourceBalanceSats, requestedAmountSats, retainedAmountSats, wallets)
        if (errors.isNotEmpty()) {
            return invalidPlan(sourceBalanceSats, requestedAmountSats, retainedAmountSats, DistributionMethod.EQUAL, feeTier, errors)
        }

        val count = wallets.size.toLong()
        val baseSats = requestedAmountSats / count
        val remainderSats = (requestedAmountSats % count).toInt()

        val allocations = wallets.mapIndexed { index, wallet ->
            val extra = if (index < remainderSats) 1L else 0L
            val amount = baseSats + extra
            WalletAllocationLine(
                walletId = wallet.id,
                walletName = wallet.name,
                demoIdentifier = wallet.demoIdentifier,
                amountSats = amount,
                percentageBps = computePercentageBps(amount, requestedAmountSats)
            )
        }

        val warnings = if (remainderSats > 0) {
            listOf("$remainderSats remainder satoshi(s) assigned +1 sat each to the first $remainderSats destination(s) to preserve exact satoshi balance.")
        } else {
            emptyList()
        }

        return finalizePlan(
            sourceBalanceSats = sourceBalanceSats,
            requestedAmountSats = requestedAmountSats,
            retainedAmountSats = retainedAmountSats,
            method = DistributionMethod.EQUAL,
            ruleType = null,
            feeTier = feeTier,
            allocations = allocations,
            extraWarnings = warnings
        )
    }

    fun calculateRandom(
        sourceBalanceSats: Long,
        requestedAmountSats: Long,
        retainedAmountSats: Long,
        wallets: List<DemoWallet>,
        minAllocationSats: Long,
        maxAllocationSats: Long,
        seed: Long? = null,
        feeTier: FeeTier = FeeTier.STANDARD
    ): DistributionSimulationPlan {
        val errors = validateCommonInputs(sourceBalanceSats, requestedAmountSats, retainedAmountSats, wallets).toMutableList()

        if (minAllocationSats < 0L) {
            errors.add("Minimum allocation cannot be negative.")
        }
        if (maxAllocationSats < minAllocationSats) {
            errors.add("Maximum allocation must be greater than or equal to minimum allocation.")
        }
        if (wallets.isNotEmpty() && minAllocationSats >= 0L && maxAllocationSats >= minAllocationSats) {
            val count = BigInteger.valueOf(wallets.size.toLong())
            val req = BigInteger.valueOf(requestedAmountSats)
            val minTotal = BigInteger.valueOf(minAllocationSats).multiply(count)
            val maxTotal = BigInteger.valueOf(maxAllocationSats).multiply(count)
            if (minTotal > req) {
                errors.add(
                    "Impossible constraints: minimum allocation (${BtcFormatter.formatBtc(minAllocationSats)}) × ${wallets.size} wallets requires at least ${BtcFormatter.formatBtc(minTotal.toLong())}, exceeding requested ${BtcFormatter.formatBtc(requestedAmountSats)}."
                )
            }
            if (maxTotal < req) {
                errors.add(
                    "Impossible constraints: maximum allocation (${BtcFormatter.formatBtc(maxAllocationSats)}) × ${wallets.size} wallets caps out at ${BtcFormatter.formatBtc(maxTotal.toLong())}, below requested ${BtcFormatter.formatBtc(requestedAmountSats)}."
                )
            }
        }

        if (errors.isNotEmpty()) {
            return invalidPlan(sourceBalanceSats, requestedAmountSats, retainedAmountSats, DistributionMethod.RANDOM, feeTier, errors, seedUsed = seed)
        }

        val rng = if (seed != null) Random(seed) else Random.Default
        val n = wallets.size
        val spanPerWallet = maxAllocationSats - minAllocationSats
        var remainingToAssign = requestedAmountSats - (minAllocationSats * n)

        val assignedAmounts = LongArray(n) { minAllocationSats }
        val indices = (0 until n).toMutableList().apply { shuffle(rng) }

        for (pos in indices.indices) {
            val idx = indices[pos]
            val remainingSlots = (n - 1 - pos).toLong()
            val maxAbsorbableByRest = BigInteger.valueOf(spanPerWallet).multiply(BigInteger.valueOf(remainingSlots))
            val remBig = BigInteger.valueOf(remainingToAssign)
            val lowBig = remBig.subtract(maxAbsorbableByRest).max(BigInteger.ZERO)
            val low = lowBig.toLong()
            val high = minOf(spanPerWallet, remainingToAssign)
            val delta = if (high <= low) low else rng.nextLong(low, high + 1L)
            assignedAmounts[idx] += delta
            remainingToAssign -= delta
        }

        val allocations = wallets.mapIndexed { index, wallet ->
            val amt = assignedAmounts[index]
            WalletAllocationLine(
                walletId = wallet.id,
                walletName = wallet.name,
                demoIdentifier = wallet.demoIdentifier,
                amountSats = amt,
                percentageBps = computePercentageBps(amt, requestedAmountSats)
            )
        }

        return finalizePlan(
            sourceBalanceSats = sourceBalanceSats,
            requestedAmountSats = requestedAmountSats,
            retainedAmountSats = retainedAmountSats,
            method = DistributionMethod.RANDOM,
            ruleType = null,
            feeTier = feeTier,
            allocations = allocations,
            seedUsed = seed
        )
    }

    fun calculateCustom(
        sourceBalanceSats: Long,
        requestedAmountSats: Long,
        retainedAmountSats: Long,
        wallets: List<DemoWallet>,
        customAmountsSats: Map<Long, Long>,
        feeTier: FeeTier = FeeTier.STANDARD
    ): DistributionSimulationPlan {
        val errors = validateCommonInputs(sourceBalanceSats, requestedAmountSats, retainedAmountSats, wallets).toMutableList()

        var sumSats = 0L
        for (wallet in wallets) {
            val amt = customAmountsSats[wallet.id] ?: 0L
            if (amt < 0L) {
                errors.add("Allocation for ${wallet.name} cannot be negative.")
            }
            if (amt == 0L) {
                errors.add("${wallet.name} has a zero allocation. Enter a positive amount or deselect it.")
            }
            sumSats += amt.coerceAtLeast(0L)
        }

        if (sumSats != requestedAmountSats && requestedAmountSats > 0L) {
            val diff = requestedAmountSats - sumSats
            if (diff > 0L) {
                errors.add("Custom allocations are short by ${BtcFormatter.formatBtc(diff)} (${BtcFormatter.formatSatoshis(diff)}).")
            } else {
                errors.add("Custom allocations exceed requested amount by ${BtcFormatter.formatBtc(-diff)} (${BtcFormatter.formatSatoshis(-diff)}).")
            }
        }

        if (errors.isNotEmpty()) {
            return invalidPlan(sourceBalanceSats, requestedAmountSats, retainedAmountSats, DistributionMethod.CUSTOM, feeTier, errors)
        }

        val allocations = wallets.map { wallet ->
            val amt = customAmountsSats[wallet.id] ?: 0L
            WalletAllocationLine(
                walletId = wallet.id,
                walletName = wallet.name,
                demoIdentifier = wallet.demoIdentifier,
                amountSats = amt,
                percentageBps = computePercentageBps(amt, requestedAmountSats)
            )
        }

        return finalizePlan(
            sourceBalanceSats = sourceBalanceSats,
            requestedAmountSats = requestedAmountSats,
            retainedAmountSats = retainedAmountSats,
            method = DistributionMethod.CUSTOM,
            ruleType = null,
            feeTier = feeTier,
            allocations = allocations
        )
    }

    fun calculateAutomatedRule(
        sourceBalanceSats: Long,
        requestedAmountSats: Long,
        retainedAmountSats: Long,
        wallets: List<DemoWallet>,
        ruleType: AutomatedRuleType,
        percentagesBps: Map<Long, Int> = emptyMap(),
        weights: Map<Long, Int> = emptyMap(),
        fixedAmountsSats: Map<Long, Long> = emptyMap(),
        remainderWalletId: Long? = null,
        feeTier: FeeTier = FeeTier.STANDARD
    ): DistributionSimulationPlan {
        val errors = validateCommonInputs(sourceBalanceSats, requestedAmountSats, retainedAmountSats, wallets).toMutableList()
        if (errors.isNotEmpty()) {
            return invalidPlan(
                sourceBalanceSats, requestedAmountSats, retainedAmountSats,
                DistributionMethod.AUTOMATED_RULE, feeTier, errors, ruleType = ruleType
            )
        }

        return when (ruleType) {
            AutomatedRuleType.EQUAL_PERCENTAGES -> {
                val basePlan = calculateEqual(sourceBalanceSats, requestedAmountSats, retainedAmountSats, wallets, feeTier)
                basePlan.copy(method = DistributionMethod.AUTOMATED_RULE, ruleType = AutomatedRuleType.EQUAL_PERCENTAGES)
            }

            AutomatedRuleType.CUSTOM_PERCENTAGES -> {
                val bpsList = wallets.map { it to (percentagesBps[it.id] ?: 0) }
                bpsList.forEach { (w, bps) ->
                    if (bps <= 0) errors.add("Percentage for ${w.name} must be greater than 0.00%.")
                }
                val totalBps = bpsList.sumOf { it.second }
                if (totalBps != BtcUnits.MAX_BPS) {
                    errors.add("Percentages must total 100.00% (currently ${BtcFormatter.formatPercentFromBps(totalBps)}).")
                }
                if (errors.isNotEmpty()) {
                    return invalidPlan(
                        sourceBalanceSats, requestedAmountSats, retainedAmountSats,
                        DistributionMethod.AUTOMATED_RULE, feeTier, errors, ruleType = ruleType
                    )
                }
                val allocations = allocateByRatioLargestRemainder(
                    wallets = wallets,
                    weights = bpsList.map { it.second.toLong() },
                    totalAmountSats = requestedAmountSats
                )
                finalizePlan(
                    sourceBalanceSats, requestedAmountSats, retainedAmountSats,
                    DistributionMethod.AUTOMATED_RULE, ruleType, feeTier, allocations
                )
            }

            AutomatedRuleType.WEIGHTED -> {
                val weightList = wallets.map { it to (weights[it.id] ?: 0) }
                weightList.forEach { (w, weight) ->
                    if (weight <= 0) errors.add("Weight for ${w.name} must be at least 1.")
                }
                if (errors.isNotEmpty()) {
                    return invalidPlan(
                        sourceBalanceSats, requestedAmountSats, retainedAmountSats,
                        DistributionMethod.AUTOMATED_RULE, feeTier, errors, ruleType = ruleType
                    )
                }
                val allocations = allocateByRatioLargestRemainder(
                    wallets = wallets,
                    weights = weightList.map { it.second.toLong() },
                    totalAmountSats = requestedAmountSats
                )
                finalizePlan(
                    sourceBalanceSats, requestedAmountSats, retainedAmountSats,
                    DistributionMethod.AUTOMATED_RULE, ruleType, feeTier, allocations
                )
            }

            AutomatedRuleType.FIXED_AMOUNT -> {
                var sumFixed = 0L
                for (wallet in wallets) {
                    val fixed = fixedAmountsSats[wallet.id] ?: 0L
                    if (fixed <= 0L) {
                        errors.add("Fixed amount for ${wallet.name} must be greater than zero.")
                    }
                    sumFixed += fixed.coerceAtLeast(0L)
                }
                if (sumFixed > requestedAmountSats) {
                    errors.add(
                        "Fixed amounts total ${BtcFormatter.formatBtc(sumFixed)}, exceeding target ${BtcFormatter.formatBtc(requestedAmountSats)}."
                    )
                }
                if (errors.isNotEmpty()) {
                    return invalidPlan(
                        sourceBalanceSats, requestedAmountSats, retainedAmountSats,
                        DistributionMethod.AUTOMATED_RULE, feeTier, errors, ruleType = ruleType
                    )
                }
                val allocations = wallets.map { wallet ->
                    val amt = fixedAmountsSats[wallet.id] ?: 0L
                    WalletAllocationLine(
                        walletId = wallet.id,
                        walletName = wallet.name,
                        demoIdentifier = wallet.demoIdentifier,
                        amountSats = amt,
                        percentageBps = computePercentageBps(amt, requestedAmountSats)
                    )
                }
                val unallocated = requestedAmountSats - sumFixed
                val warnings = if (unallocated > 0L) {
                    listOf("Unallocated remainder of ${BtcFormatter.formatBtc(unallocated)} remains unspent in source demo balance.")
                } else emptyList()
                finalizePlan(
                    sourceBalanceSats, requestedAmountSats, retainedAmountSats,
                    DistributionMethod.AUTOMATED_RULE, ruleType, feeTier, allocations,
                    extraWarnings = warnings
                )
            }

            AutomatedRuleType.REMAINING_BALANCE -> {
                val targetRemainderWallet = wallets.firstOrNull { it.id == remainderWalletId }
                if (targetRemainderWallet == null) {
                    errors.add("Select a designated wallet to receive the remaining balance.")
                }
                var sumFixed = 0L
                for (wallet in wallets) {
                    if (wallet.id == remainderWalletId) continue
                    val fixed = fixedAmountsSats[wallet.id] ?: 0L
                    if (fixed <= 0L) {
                        errors.add("Fixed allocation for ${wallet.name} must be greater than zero.")
                    }
                    sumFixed += fixed.coerceAtLeast(0L)
                }
                val remainderSats = requestedAmountSats - sumFixed
                if (remainderSats <= 0L) {
                    errors.add("Remaining balance wallet must receive more than 0 satoshis. Reduce fixed allocations.")
                }
                if (errors.isNotEmpty()) {
                    return invalidPlan(
                        sourceBalanceSats, requestedAmountSats, retainedAmountSats,
                        DistributionMethod.AUTOMATED_RULE, feeTier, errors, ruleType = ruleType
                    )
                }
                val allocations = wallets.map { wallet ->
                    val amt = if (wallet.id == remainderWalletId) remainderSats else (fixedAmountsSats[wallet.id] ?: 0L)
                    WalletAllocationLine(
                        walletId = wallet.id,
                        walletName = wallet.name,
                        demoIdentifier = wallet.demoIdentifier,
                        amountSats = amt,
                        percentageBps = computePercentageBps(amt, requestedAmountSats)
                    )
                }
                finalizePlan(
                    sourceBalanceSats, requestedAmountSats, retainedAmountSats,
                    DistributionMethod.AUTOMATED_RULE, ruleType, feeTier, allocations
                )
            }
        }
    }

    fun calculateScheduled(
        sourceBalanceSats: Long,
        retainedAmountSats: Long,
        wallets: List<DemoWallet>,
        startDateMillis: Long,
        frequency: ScheduleFrequency,
        eventCount: Int,
        amountPerEventSats: Long,
        feeTier: FeeTier = FeeTier.STANDARD
    ): DistributionSimulationPlan {
        val totalRequestedSats = if (eventCount > 0 && amountPerEventSats > 0) {
            try {
                Math.multiplyExact(eventCount.toLong(), amountPerEventSats)
            } catch (_: ArithmeticException) {
                Long.MAX_VALUE
            }
        } else 0L

        val errors = mutableListOf<String>()
        if (wallets.isEmpty()) {
            errors.add("Select at least one enabled destination wallet.")
        }
        val disabledWallets = wallets.filter { !it.isEnabled }
        if (disabledWallets.isNotEmpty()) {
            errors.add("Disabled wallets cannot receive simulated distributions: ${disabledWallets.joinToString { it.name }}.")
        }
        if (eventCount !in 2..52) {
            errors.add("Number of simulated schedule events must be between 2 and 52.")
        }
        if (amountPerEventSats <= 0L) {
            errors.add("Amount per scheduled event must be greater than zero.")
        }
        if (retainedAmountSats < 0L) {
            errors.add("Retained amount cannot be negative.")
        }
        if (totalRequestedSats == Long.MAX_VALUE || totalRequestedSats + retainedAmountSats > sourceBalanceSats) {
            errors.add("Total scheduled commitment plus retained balance exceeds available simulated BTC.")
        }

        if (errors.isNotEmpty()) {
            return invalidPlan(
                sourceBalanceSats, totalRequestedSats, retainedAmountSats,
                DistributionMethod.SCHEDULED, feeTier, errors, scheduleFrequency = frequency
            )
        }

        val perEventPlan = calculateEqual(
            sourceBalanceSats = sourceBalanceSats,
            requestedAmountSats = amountPerEventSats,
            retainedAmountSats = 0L,
            wallets = wallets,
            feeTier = feeTier
        )

        val perEventVBytes = perEventPlan.estimatedVBytes
        val perEventFeeSats = perEventPlan.simulatedFeeSats
        val totalFeeSats = perEventFeeSats * eventCount.toLong()
        val totalVBytes = perEventVBytes * eventCount

        val events = (0 until eventCount).map { idx ->
            ScheduledEventPreview(
                eventIndex = idx + 1,
                scheduledDateMillis = advanceDateMillis(startDateMillis, frequency, idx),
                amountSats = amountPerEventSats,
                estimatedFeeSats = perEventFeeSats,
                allocations = perEventPlan.allocations
            )
        }

        // Aggregate per-wallet totals across all scheduled events
        val aggregatedPerWallet = wallets.mapIndexed { idx, wallet ->
            val singleAmount = perEventPlan.allocations[idx].amountSats
            val totalForWallet = singleAmount * eventCount.toLong()
            WalletAllocationLine(
                walletId = wallet.id,
                walletName = wallet.name,
                demoIdentifier = wallet.demoIdentifier,
                amountSats = totalForWallet,
                percentageBps = computePercentageBps(totalForWallet, totalRequestedSats)
            )
        }

        val totalDeduction = totalRequestedSats + totalFeeSats
        val remainingBalance = sourceBalanceSats - totalDeduction
        val finalErrors = mutableListOf<String>()
        if (remainingBalance < 0L) {
            finalErrors.add(
                "Insufficient simulated balance including simulated fees across $eventCount events (${BtcFormatter.formatBtc(totalDeduction)} needed, ${BtcFormatter.formatBtc(sourceBalanceSats)} available)."
            )
        }
        if (remainingBalance < retainedAmountSats && finalErrors.isEmpty()) {
            finalErrors.add("Simulated fees reduce remaining balance below your target retained amount.")
        }

        return DistributionSimulationPlan(
            sourceBalanceSats = sourceBalanceSats,
            requestedAmountSats = totalRequestedSats,
            retainedAmountSats = retainedAmountSats,
            method = DistributionMethod.SCHEDULED,
            feeTier = feeTier,
            estimatedVBytes = totalVBytes,
            simulatedFeeSats = totalFeeSats,
            totalRecipientAllocationsSats = totalRequestedSats,
            unallocatedRemainderSats = 0L,
            totalDeductionSats = totalDeduction,
            remainingBalanceSats = remainingBalance,
            allocations = aggregatedPerWallet,
            scheduledEvents = events,
            scheduleFrequency = frequency,
            validationErrors = finalErrors,
            warnings = listOf("Scheduled simulation generates a deterministic multi-event plan only. No background transfers are executed.")
        )
    }

    private fun allocateByRatioLargestRemainder(
        wallets: List<DemoWallet>,
        weights: List<Long>,
        totalAmountSats: Long
    ): List<WalletAllocationLine> {
        val totalWeight = BigInteger.valueOf(weights.sum())
        val totalBig = BigInteger.valueOf(totalAmountSats)
        val baseAllocations = LongArray(wallets.size)
        val remainders = Array(wallets.size) { BigInteger.ZERO }

        var allocatedSum = 0L
        for (i in wallets.indices) {
            val wBig = BigInteger.valueOf(weights[i])
            val product = totalBig.multiply(wBig)
            val divRem = product.divideAndRemainder(totalWeight)
            baseAllocations[i] = divRem[0].toLong()
            remainders[i] = divRem[1]
            allocatedSum += baseAllocations[i]
        }

        var leftover = (totalAmountSats - allocatedSum).toInt()
        if (leftover > 0) {
            val sortedIndices = wallets.indices.sortedByDescending { remainders[it] }
            for (idx in sortedIndices) {
                if (leftover <= 0) break
                baseAllocations[idx] += 1L
                leftover--
            }
        }

        return wallets.mapIndexed { index, wallet ->
            val amt = baseAllocations[index]
            WalletAllocationLine(
                walletId = wallet.id,
                walletName = wallet.name,
                demoIdentifier = wallet.demoIdentifier,
                amountSats = amt,
                percentageBps = computePercentageBps(amt, totalAmountSats)
            )
        }
    }

    private fun validateCommonInputs(
        sourceBalanceSats: Long,
        requestedAmountSats: Long,
        retainedAmountSats: Long,
        wallets: List<DemoWallet>
    ): List<String> {
        val errors = mutableListOf<String>()
        if (sourceBalanceSats <= 0L) {
            errors.add("Available simulated balance is zero. Reset demo balance to continue.")
        }
        if (requestedAmountSats <= 0L) {
            errors.add("Distribution amount must be greater than zero.")
        }
        if (retainedAmountSats < 0L) {
            errors.add("Retained amount cannot be negative.")
        }
        if (requestedAmountSats > sourceBalanceSats) {
            errors.add("Requested amount (${BtcFormatter.formatBtc(requestedAmountSats)}) exceeds available simulated balance (${BtcFormatter.formatBtc(sourceBalanceSats)}).")
        } else if (requestedAmountSats + retainedAmountSats > sourceBalanceSats) {
            errors.add("Distribution plus retained amount exceeds available simulated balance.")
        }
        if (wallets.isEmpty()) {
            errors.add("Select at least one destination wallet.")
        }
        val disabled = wallets.filter { !it.isEnabled }
        if (disabled.isNotEmpty()) {
            errors.add("Disabled wallets cannot receive simulated distributions: ${disabled.joinToString { it.name }}.")
        }
        return errors
    }

    private fun finalizePlan(
        sourceBalanceSats: Long,
        requestedAmountSats: Long,
        retainedAmountSats: Long,
        method: DistributionMethod,
        ruleType: AutomatedRuleType?,
        feeTier: FeeTier,
        allocations: List<WalletAllocationLine>,
        seedUsed: Long? = null,
        extraWarnings: List<String> = emptyList()
    ): DistributionSimulationPlan {
        val totalRecipients = allocations.sumOf { it.amountSats }
        val unallocatedRemainder = (requestedAmountSats - totalRecipients).coerceAtLeast(0L)
        val hasChange = sourceBalanceSats - totalRecipients > 0L
        val vBytes = estimateTransactionVBytes(allocations.size, hasChange)
        val feeSats = calculateSimulatedFeeSats(vBytes, feeTier)
        val totalDeduction = totalRecipients + feeSats
        val remainingBalance = sourceBalanceSats - totalDeduction

        val errors = mutableListOf<String>()
        if (totalRecipients <= 0L) {
            errors.add("Total recipient allocation must be greater than zero.")
        }
        if (remainingBalance < 0L) {
            errors.add(
                "Insufficient simulated balance after simulated network fee (${BtcFormatter.formatSatoshis(feeSats)}). Reduce distribution by ${BtcFormatter.formatSatoshis(-remainingBalance)}."
            )
        } else if (retainedAmountSats > 0L && remainingBalance < retainedAmountSats) {
            errors.add(
                "Simulated fee (${BtcFormatter.formatSatoshis(feeSats)}) reduces remaining balance below retained target (${BtcFormatter.formatBtc(retainedAmountSats)})."
            )
        }

        return DistributionSimulationPlan(
            sourceBalanceSats = sourceBalanceSats,
            requestedAmountSats = requestedAmountSats,
            retainedAmountSats = retainedAmountSats,
            method = method,
            ruleType = ruleType,
            feeTier = feeTier,
            estimatedVBytes = vBytes,
            simulatedFeeSats = feeSats,
            totalRecipientAllocationsSats = totalRecipients,
            unallocatedRemainderSats = unallocatedRemainder,
            totalDeductionSats = totalDeduction,
            remainingBalanceSats = remainingBalance,
            allocations = allocations,
            seedUsed = seedUsed,
            validationErrors = errors,
            warnings = extraWarnings
        )
    }

    private fun invalidPlan(
        sourceBalanceSats: Long,
        requestedAmountSats: Long,
        retainedAmountSats: Long,
        method: DistributionMethod,
        feeTier: FeeTier,
        errors: List<String>,
        ruleType: AutomatedRuleType? = null,
        scheduleFrequency: ScheduleFrequency? = null,
        seedUsed: Long? = null
    ): DistributionSimulationPlan = DistributionSimulationPlan(
        sourceBalanceSats = sourceBalanceSats,
        requestedAmountSats = requestedAmountSats,
        retainedAmountSats = retainedAmountSats,
        method = method,
        ruleType = ruleType,
        feeTier = feeTier,
        scheduleFrequency = scheduleFrequency,
        seedUsed = seedUsed,
        validationErrors = errors
    )

    fun advanceDateMillis(startDateMillis: Long, frequency: ScheduleFrequency, stepIndex: Int): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = startDateMillis }
        when (frequency) {
            ScheduleFrequency.DAILY -> cal.add(Calendar.DAY_OF_YEAR, stepIndex)
            ScheduleFrequency.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, stepIndex * 7)
            ScheduleFrequency.MONTHLY -> cal.add(Calendar.MONTH, stepIndex)
        }
        return cal.timeInMillis
    }
}

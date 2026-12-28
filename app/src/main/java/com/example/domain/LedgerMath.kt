package com.example.domain

import com.example.data.model.HomeSpendingTimeframe
import com.example.data.model.PaymentEntity
import com.example.data.model.PriceIncreaseRange
import com.example.data.model.PurchaseEntity
import com.example.data.model.UnitEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlin.math.roundToInt

data class NormalizedUnitPrice(
    val unitPrice: Double,
    val baseLabel: String
)

data class ProductUnitComparison(
    val hasHistory: Boolean,
    val latest: Double?,
    val previous: Double?,
    val diff: Double,
    val baseLabel: String,
    val latestPurchase: PurchaseEntity? = null
)

data class MonthGroup(
    val monthKey: String,
    val year: String,
    val items: List<PurchaseEntity>,
    val total: Double
)

data class MonthlyBalanceSummary(
    val monthSpent: Double,
    val monthPaid: Double,
    val previousBalance: Double,
    val remainingDue: Double,
    val advanceCredit: Double
)

data class HomeSpendingSummary(
    val title: String,
    val badge: String,
    val spent: Double,
    val paid: Double,
    val remainingDue: Double,
    val previousBalance: Double,
    val advanceCredit: Double,
    val entryCount: Int
)

data class PriceIncreaseSummary(
    val totalHikeAmount: Double,
    val increasedCount: Int,
    val comparedCount: Int
)

data class SettleRowPreview(
    val primaryUnitPrice: Double,
    val primaryBaseLabel: String,
    val perPackPrice: Double?,
    val perPackLabel: String?,
    val deltaVsLastExact: Double?,
    val deltaBaseLabel: String,
    val hasBaseline: Boolean
)

data class PurchaseEstimate(
    val estimatedAmount: Double,
    val unitRate: Double?,
    val unitRateBaseLabel: String?,
    val perQtyRate: Double?,
    val perQtyUnitLabel: String?,
    val isFromHistory: Boolean
)

object LedgerMath {
    const val CASH_ONLY_FILTER = "__cash_only__"

    private val indianLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()

    fun uid(prefix: String): String =
        "${prefix}_${System.currentTimeMillis().toString(36)}_${UUID.randomUUID().toString().take(6)}"

    fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun currentMonthKey(): String = todayIso().take(7)

    fun currentYearKey(): String = todayIso().take(4)

    fun nextMonthKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, 1)
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }

    fun previousMonthKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -1)
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }

    fun recentMonthKeys(count: Int): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
        return (count - 1 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.MONTH, -offset)
            fmt.format(cal.time)
        }
    }

    fun defaultDateForMonth(monthKey: String): String {
        if (monthKey.length < 7) return todayIso()
        return if (monthKey.take(7) == currentMonthKey()) todayIso() else "${monthKey.take(7)}-01"
    }

    fun formatLongDate(iso: String): String {
        return try {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: return iso
            SimpleDateFormat("EEEE, d MMMM yyyy", indianLocale).format(date)
        } catch (_: Exception) {
            iso
        }
    }

    fun formatShortDate(iso: String): String {
        return try {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: return iso
            SimpleDateFormat("d MMM yyyy", indianLocale).format(date)
        } catch (_: Exception) {
            iso
        }
    }

    fun formatMonthYear(ym: String): String {
        if (ym.length < 7) return ym
        return try {
            val date = SimpleDateFormat("yyyy-MM", Locale.US).parse(ym.take(7)) ?: return ym
            SimpleDateFormat("MMMM yyyy", indianLocale).format(date)
        } catch (_: Exception) {
            ym
        }
    }

    fun formatShortMonth(ym: String): String {
        if (ym.length < 7) return ym
        return try {
            val date = SimpleDateFormat("yyyy-MM", Locale.US).parse(ym.take(7)) ?: return ym
            SimpleDateFormat("MMM", indianLocale).format(date)
        } catch (_: Exception) {
            ym
        }
    }

    fun formatShortMonthYear(ym: String): String {
        if (ym.length < 7) return ym
        return try {
            val date = SimpleDateFormat("yyyy-MM", Locale.US).parse(ym.take(7)) ?: return ym
            SimpleDateFormat("MMM ''yy", indianLocale).format(date)
        } catch (_: Exception) {
            ym
        }
    }

    fun fmtMoney(value: Double, currencySymbol: String = "₹", forceDecimals: Boolean = false): String {
        val safe = if (value.isNaN() || value.isInfinite()) 0.0 else value
        val hasDecimals = forceDecimals || abs(safe % 1.0) > 0.004
        val nf = NumberFormat.getNumberInstance(indianLocale).apply {
            minimumFractionDigits = if (hasDecimals) 2 else 0
            maximumFractionDigits = 2
        }
        return "$currencySymbol${nf.format(safe)}"
    }

    fun fmtDelta(value: Double, currencySymbol: String = "₹", forceDecimals: Boolean = false): String {
        if (abs(value) < 0.005) return fmtMoney(0.0, currencySymbol, forceDecimals)
        val sign = if (value > 0) "+" else "-"
        return "$sign${fmtMoney(abs(value), currencySymbol, forceDecimals)}"
    }

    fun formatQuantity(qty: Double): String {
        return if (abs(qty % 1.0) < 0.0001) {
            qty.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
        }
    }

    fun formatBaseQuantityLabel(totalQty: Double, unitSymbol: String): String {
        val lower = unitSymbol.trim().lowercase(Locale.US)
        return when {
            lower == "g" && totalQty >= 1000.0 -> "${formatQuantity(totalQty / 1000.0)} kg"
            lower == "ml" && totalQty >= 1000.0 -> "${formatQuantity(totalQty / 1000.0)} L"
            else -> "${formatQuantity(totalQty)} $unitSymbol"
        }
    }

    fun formatPurchaseQuantity(purchase: PurchaseEntity): String {
        val base = "${formatQuantity(purchase.quantity)} ${purchase.unit}"
        if (!purchase.hasExactWeight) {
            return "$base (Weight unknown)"
        }
        val pw = purchase.effectivePackWeight
        val pu = purchase.effectivePackUnit
        return if (pw != null && pw > 0.0 && pu.isNotBlank()) {
            val totalQty = purchase.quantity * pw
            val totalLabel = formatBaseQuantityLabel(totalQty, pu)
            if (purchase.quantity > 1.0001) {
                "$base (${formatQuantity(pw)} $pu each = $totalLabel)"
            } else {
                "$base ($totalLabel)"
            }
        } else {
            base
        }
    }

    fun isScaleUnit(unitSymbol: String, scaleUnits: List<String>): Boolean {
        val clean = unitSymbol.trim()
        if (clean.isBlank()) return false
        if (scaleUnits.any { it.equals(clean, ignoreCase = true) }) return true
        // Treat "pack" as a scale unit when "packet" or default scale units are active
        if (clean.equals("pack", ignoreCase = true) && scaleUnits.any { it.equals("packet", ignoreCase = true) }) {
            return true
        }
        return false
    }

    fun unitFamily(unitSymbol: String, units: List<UnitEntity>): String {
        val lower = unitSymbol.trim().lowercase(Locale.US)
        return when (lower) {
            "kg", "g", "gram", "grams", "kilogram" -> "weight"
            "lit", "l", "ml", "litre", "liter", "millilitre" -> "volume"
            else -> {
                val u = getUnitBySymbol(unitSymbol, units)
                when (u.type.lowercase(Locale.US)) {
                    "weight", "volume" -> u.type.lowercase(Locale.US)
                    else -> "count:${lower}"
                }
            }
        }
    }

    fun recentPackWeightsForProduct(
        productName: String,
        purchases: List<PurchaseEntity>,
        limit: Int = 3
    ): List<Pair<Double, String>> {
        val key = productName.trim().lowercase(Locale.US)
        if (key.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<Pair<Double, String>>()
        purchases
            .filter { it.productName.trim().lowercase(Locale.US) == key && it.hasExactWeight }
            .sortedWith(compareByDescending<PurchaseEntity> { it.date }.thenByDescending { it.createdAt })
            .forEach { p ->
                val pw = p.effectivePackWeight ?: return@forEach
                val pu = p.effectivePackUnit
                if (pu.isNotBlank()) {
                    val dedupKey = "${formatQuantity(pw)}:${pu.lowercase(Locale.US)}"
                    if (seen.add(dedupKey)) {
                        result.add(pw to pu)
                        if (result.size >= limit) return result
                    }
                }
            }
        return result
    }

    /**
     * Looks up the latest saved exact pack weight for [productName]:
     * matches both [productName] and [selectedUnit] first, then falls back to
     * the product's most recent exact pack weight across any scale unit.
     */
    fun lastExactPackWeightForProduct(
        productName: String,
        selectedUnit: String,
        purchases: List<PurchaseEntity>
    ): Pair<Double, String>? {
        val key = productName.trim().lowercase(Locale.US)
        if (key.isBlank()) return null
        val exactSorted = purchases
            .filter {
                it.productName.trim().lowercase(Locale.US) == key &&
                    it.hasExactWeight &&
                    (it.effectivePackWeight ?: 0.0) > 0.0 &&
                    it.effectivePackUnit.isNotBlank()
            }
            .sortedWith(compareByDescending<PurchaseEntity> { it.date }.thenByDescending { it.createdAt })
        if (exactSorted.isEmpty()) return null

        val unitTrim = selectedUnit.trim()
        val match = (if (unitTrim.isNotBlank()) {
            exactSorted.firstOrNull { it.unit.equals(unitTrim, ignoreCase = true) }
        } else null) ?: exactSorted.first()
        val pw = match.effectivePackWeight ?: return null
        return pw to match.effectivePackUnit
    }

    fun previousExactUnitHint(
        productName: String,
        selectedNetUnit: String,
        purchases: List<PurchaseEntity>,
        units: List<UnitEntity>
    ): String? {
        val key = productName.trim().lowercase(Locale.US)
        if (key.isBlank() || selectedNetUnit.isBlank()) return null
        val selectedFamily = unitFamily(selectedNetUnit, units)
        val latestExact = purchases
            .filter { it.productName.trim().lowercase(Locale.US) == key && it.hasExactWeight }
            .sortedWith(compareByDescending<PurchaseEntity> { it.date }.thenByDescending { it.createdAt })
            .firstOrNull { p ->
                val prevUnit = p.effectivePackUnit.ifBlank { p.unit }
                val fam = unitFamily(prevUnit, units)
                fam == "weight" || fam == "volume"
            } ?: return null

        val prevUnit = latestExact.effectivePackUnit.ifBlank { latestExact.unit }
        val prevFamily = unitFamily(prevUnit, units)
        return if (prevFamily != selectedFamily) prevUnit else null
    }

    fun getUnitBySymbol(symbol: String, units: List<UnitEntity>): UnitEntity {
        val lower = symbol.trim().lowercase(Locale.US)
        return units.find { it.symbol.lowercase(Locale.US) == lower } ?: UnitEntity(
            id = "u_custom",
            symbol = symbol.ifBlank { "unit" },
            name = symbol.ifBlank { "Unit" },
            type = "count",
            baseLabel = "1 ${symbol.ifBlank { "unit" }}",
            factorToBase = 1.0
        )
    }

    fun shortBaseLabel(baseLabel: String): String {
        val trimmed = baseLabel.trim()
        return when {
            trimmed.equals("1 kg", ignoreCase = true) || trimmed.equals("kg", ignoreCase = true) -> "kg"
            trimmed.equals("1 l", ignoreCase = true) || trimmed.equals("l", ignoreCase = true) || trimmed.equals("1 lit", ignoreCase = true) -> "L"
            trimmed.startsWith("1 ") -> trimmed.removePrefix("1 ").trim()
            else -> trimmed
        }
    }

    fun computeNormalizedUnitPrice(
        purchase: PurchaseEntity,
        units: List<UnitEntity>
    ): NormalizedUnitPrice {
        if (purchase.isAwaitingPrice || !purchase.hasExactWeight) {
            val unit = getUnitBySymbol(purchase.unit, units)
            return NormalizedUnitPrice(0.0, shortBaseLabel(unit.baseLabel.ifBlank { "1 ${unit.symbol}" }))
        }
        return computeNormalizedUnitPrice(
            amount = purchase.amount,
            quantity = purchase.quantity,
            unitSymbol = purchase.unit,
            units = units,
            netWeightValue = purchase.effectivePackWeight,
            netWeightUnit = purchase.effectivePackUnit
        )
    }

    fun computeNormalizedUnitPrice(
        amount: Double,
        quantity: Double,
        unitSymbol: String,
        units: List<UnitEntity>,
        netWeightValue: Double? = null,
        netWeightUnit: String = ""
    ): NormalizedUnitPrice {
        val useNet = netWeightValue != null && netWeightValue > 0.0 && netWeightUnit.isNotBlank()
        val effectiveQty = if (useNet) quantity * netWeightValue!! else quantity
        val effectiveSymbol = (if (useNet) netWeightUnit else unitSymbol).trim()
        val lowerSym = effectiveSymbol.lowercase(Locale.US)

        // Normalize g -> kg and ml -> L when >= 1000 (or for kg/Lit), while showing 100 g / 100 ml for smaller g/ml
        if (lowerSym == "g") {
            if (effectiveQty >= 1000.0) {
                if (amount <= 0.0 || effectiveQty <= 0.0) return NormalizedUnitPrice(0.0, "kg")
                val kgQty = effectiveQty / 1000.0
                val rounded = round((amount / kgQty) * 100.0) / 100.0
                return NormalizedUnitPrice(rounded, "kg")
            }
            if (amount <= 0.0 || effectiveQty <= 0.0) return NormalizedUnitPrice(0.0, "100 g")
            val per100g = effectiveQty / 100.0
            val rounded = round((amount / per100g) * 100.0) / 100.0
            return NormalizedUnitPrice(rounded, "100 g")
        }

        if (lowerSym == "ml") {
            if (effectiveQty >= 1000.0) {
                if (amount <= 0.0 || effectiveQty <= 0.0) return NormalizedUnitPrice(0.0, "L")
                val lQty = effectiveQty / 1000.0
                val rounded = round((amount / lQty) * 100.0) / 100.0
                return NormalizedUnitPrice(rounded, "L")
            }
            if (amount <= 0.0 || effectiveQty <= 0.0) return NormalizedUnitPrice(0.0, "100 ml")
            val per100ml = effectiveQty / 100.0
            val rounded = round((amount / per100ml) * 100.0) / 100.0
            return NormalizedUnitPrice(rounded, "100 ml")
        }

        val unit = getUnitBySymbol(effectiveSymbol, units)
        val rawLabel = unit.baseLabel.ifBlank { "1 ${unit.symbol}" }
        val baseLabel = shortBaseLabel(rawLabel)
        if (amount <= 0.0 || effectiveQty <= 0.0) {
            return NormalizedUnitPrice(0.0, baseLabel)
        }
        val factor = if (unit.factorToBase > 0.0) unit.factorToBase else 1.0
        val normalizedQty = effectiveQty * factor
        val raw = if (normalizedQty > 0.0) amount / normalizedQty else 0.0
        val rounded = round(raw * 100.0) / 100.0
        return NormalizedUnitPrice(rounded, baseLabel)
    }

    fun convertPriceToTargetBase(norm: NormalizedUnitPrice, targetBase: String): Double? {
        val src = shortBaseLabel(norm.baseLabel).lowercase(Locale.US)
        val dst = shortBaseLabel(targetBase).lowercase(Locale.US)
        if (src == dst) return norm.unitPrice
        return when {
            src == "100 g" && dst == "kg" -> round(norm.unitPrice * 10.0 * 100.0) / 100.0
            src == "kg" && dst == "100 g" -> round((norm.unitPrice / 10.0) * 100.0) / 100.0
            src == "100 ml" && dst == "l" -> round(norm.unitPrice * 10.0 * 100.0) / 100.0
            src == "l" && dst == "100 ml" -> round((norm.unitPrice / 10.0) * 100.0) / 100.0
            else -> null
        }
    }

    fun getProductPurchases(productName: String, purchases: List<PurchaseEntity>): List<PurchaseEntity> {
        val key = productName.trim().lowercase(Locale.US)
        return purchases
            .filter { it.productName.trim().lowercase(Locale.US) == key }
            .sortedWith(compareBy<PurchaseEntity> { it.date }.thenBy { it.createdAt })
    }

    /**
     * Returns ONLY entries eligible for unit-price & inflation math:
     * priceStatus === 'priced' AND weightConfidence === 'exact'.
     */
    fun getExactPricedProductPurchases(
        productName: String,
        purchases: List<PurchaseEntity>
    ): List<PurchaseEntity> {
        return getProductPurchases(productName, purchases)
            .filter { it.isPriced && it.hasExactWeight && it.amount > 0.0 }
    }

    fun getProductUnitComparison(
        productName: String,
        purchases: List<PurchaseEntity>,
        units: List<UnitEntity>
    ): ProductUnitComparison {
        val list = getExactPricedProductPurchases(productName, purchases)
        if (list.isEmpty()) {
            return ProductUnitComparison(false, null, null, 0.0, "")
        }
        val latest = list.last()
        val latestNorm = computeNormalizedUnitPrice(latest, units)
        if (list.size < 2) {
            return ProductUnitComparison(
                hasHistory = false,
                latest = latestNorm.unitPrice,
                previous = null,
                diff = 0.0,
                baseLabel = latestNorm.baseLabel,
                latestPurchase = latest
            )
        }
        var prev: Double? = null
        for (i in list.size - 2 downTo 0) {
            val candNorm = computeNormalizedUnitPrice(list[i], units)
            val converted = convertPriceToTargetBase(candNorm, latestNorm.baseLabel)
            if (converted != null) {
                prev = converted
                break
            }
        }
        if (prev == null) {
            return ProductUnitComparison(
                hasHistory = false,
                latest = latestNorm.unitPrice,
                previous = null,
                diff = 0.0,
                baseLabel = latestNorm.baseLabel,
                latestPurchase = latest
            )
        }
        val diff = round((latestNorm.unitPrice - prev) * 100.0) / 100.0
        return ProductUnitComparison(
            hasHistory = true,
            latest = latestNorm.unitPrice,
            previous = prev,
            diff = diff,
            baseLabel = latestNorm.baseLabel,
            latestPurchase = latest
        )
    }

    fun computeSettlePreview(
        purchase: PurchaseEntity,
        enteredAmount: Double,
        packWeight: Double?,
        packUnit: String,
        weightUnknown: Boolean,
        purchases: List<PurchaseEntity>,
        units: List<UnitEntity>
    ): SettleRowPreview {
        val effectivePw = if (weightUnknown) null else packWeight?.takeIf { it > 0.0 }
        val effectivePu = if (effectivePw != null) packUnit.trim() else ""
        val perPack = if (enteredAmount > 0.0 && purchase.quantity > 0.0 && effectivePw != null) {
            round((enteredAmount / purchase.quantity) * 100.0) / 100.0
        } else null
        val perPackLabel = if (perPack != null) purchase.unit else null

        if (enteredAmount <= 0.0 || weightUnknown) {
            val unitLabel = shortBaseLabel(getUnitBySymbol(purchase.unit, units).baseLabel)
            val fallbackRate = if (enteredAmount > 0.0 && purchase.quantity > 0.0) {
                round((enteredAmount / purchase.quantity) * 100.0) / 100.0
            } else 0.0
            return SettleRowPreview(
                primaryUnitPrice = fallbackRate,
                primaryBaseLabel = unitLabel,
                perPackPrice = null,
                perPackLabel = null,
                deltaVsLastExact = null,
                deltaBaseLabel = unitLabel,
                hasBaseline = false
            )
        }

        val currentNorm = computeNormalizedUnitPrice(
            amount = enteredAmount,
            quantity = purchase.quantity,
            unitSymbol = purchase.unit,
            units = units,
            netWeightValue = effectivePw,
            netWeightUnit = effectivePu
        )

        val exactHistory = getExactPricedProductPurchases(purchase.productName, purchases)
            .filter { it.id != purchase.id }
        var lastCompatible: Double? = null
        for (i in exactHistory.indices.reversed()) {
            val candNorm = computeNormalizedUnitPrice(exactHistory[i], units)
            val converted = convertPriceToTargetBase(candNorm, currentNorm.baseLabel)
            if (converted != null) {
                lastCompatible = converted
                break
            }
        }

        val delta = lastCompatible?.let { round((currentNorm.unitPrice - it) * 100.0) / 100.0 }
        return SettleRowPreview(
            primaryUnitPrice = currentNorm.unitPrice,
            primaryBaseLabel = currentNorm.baseLabel,
            perPackPrice = perPack,
            perPackLabel = perPackLabel,
            deltaVsLastExact = delta,
            deltaBaseLabel = currentNorm.baseLabel,
            hasBaseline = lastCompatible != null
        )
    }

    private fun normalizedCountAndBase(
        quantity: Double,
        unitSymbol: String,
        units: List<UnitEntity>,
        netWeightValue: Double? = null,
        netWeightUnit: String = ""
    ): Pair<Double, String> {
        val useNet = netWeightValue != null && netWeightValue > 0.0 && netWeightUnit.isNotBlank()
        val effectiveQty = if (useNet) quantity * netWeightValue!! else quantity
        val effectiveSymbol = (if (useNet) netWeightUnit else unitSymbol).trim()
        val lowerSym = effectiveSymbol.lowercase(Locale.US)

        if (lowerSym == "g") {
            return if (effectiveQty >= 1000.0) {
                (effectiveQty / 1000.0) to "kg"
            } else {
                (effectiveQty / 100.0) to "100 g"
            }
        }
        if (lowerSym == "ml") {
            return if (effectiveQty >= 1000.0) {
                (effectiveQty / 1000.0) to "L"
            } else {
                (effectiveQty / 100.0) to "100 ml"
            }
        }
        val unit = getUnitBySymbol(effectiveSymbol, units)
        val baseLabel = shortBaseLabel(unit.baseLabel.ifBlank { "1 ${unit.symbol}" })
        val factor = if (unit.factorToBase > 0.0) unit.factorToBase else 1.0
        return (effectiveQty * factor) to baseLabel
    }

    fun computePurchaseEstimate(
        productName: String,
        quantity: Double,
        unitSymbol: String,
        enteredAmount: Double,
        packWeight: Double?,
        packUnit: String,
        isScaleUnit: Boolean,
        pricePending: Boolean,
        weightUnknown: Boolean,
        purchases: List<PurchaseEntity>,
        units: List<UnitEntity>,
        excludePurchaseId: String? = null
    ): PurchaseEstimate? {
        if (quantity <= 0.0) return null

        val effectivePw = if (!weightUnknown && isScaleUnit) packWeight?.takeIf { it > 0.0 } else null
        val effectivePu = if (effectivePw != null) packUnit.trim() else ""

        // Live unit rate when user typed an explicit amount
        if (!pricePending && enteredAmount > 0.0) {
            if (weightUnknown) return null
            if (isScaleUnit && effectivePw == null) return null
            val norm = computeNormalizedUnitPrice(
                amount = enteredAmount,
                quantity = quantity,
                unitSymbol = unitSymbol,
                units = units,
                netWeightValue = effectivePw,
                netWeightUnit = effectivePu
            )
            return PurchaseEstimate(
                estimatedAmount = enteredAmount,
                unitRate = norm.unitPrice,
                unitRateBaseLabel = norm.baseLabel,
                perQtyRate = null,
                perQtyUnitLabel = null,
                isFromHistory = false
            )
        }

        // Historical estimate when Price pending / amount blank (or even when Weight unknown)
        val key = productName.trim().lowercase(Locale.US)
        if (key.isBlank()) return null

        val pricedHistory = purchases
            .filter {
                it.id != excludePurchaseId &&
                    it.productName.trim().lowercase(Locale.US) == key &&
                    it.isPriced &&
                    it.amount > 0.0 &&
                    it.quantity > 0.0
            }
            .sortedWith(compareByDescending<PurchaseEntity> { it.date }.thenByDescending { it.createdAt })

        if (pricedHistory.isEmpty()) return null

        val canUseWeightRate = !weightUnknown && (!isScaleUnit || effectivePw != null)
        if (canUseWeightRate) {
            val (curBaseCount, curBaseLabel) = normalizedCountAndBase(
                quantity = quantity,
                unitSymbol = unitSymbol,
                units = units,
                netWeightValue = effectivePw,
                netWeightUnit = effectivePu
            )
            if (curBaseCount > 0.0) {
                val exactHistory = pricedHistory.filter { it.hasExactWeight }
                for (cand in exactHistory) {
                    val candNorm = computeNormalizedUnitPrice(cand, units)
                    val convertedRate = convertPriceToTargetBase(candNorm, curBaseLabel)
                    if (convertedRate != null && convertedRate > 0.0) {
                        val est = round((convertedRate * curBaseCount) * 100.0) / 100.0
                        return PurchaseEstimate(
                            estimatedAmount = est,
                            unitRate = convertedRate,
                            unitRateBaseLabel = curBaseLabel,
                            perQtyRate = null,
                            perQtyUnitLabel = null,
                            isFromHistory = true
                        )
                    }
                }
            }
        }

        // Fallback: use last paid price per quantity / pack (handles Weight unknown or unit changes)
        val fallbackEntry = pricedHistory.firstOrNull { it.unit.equals(unitSymbol.trim(), ignoreCase = true) }
            ?: pricedHistory.first()
        val rawPerQty = fallbackEntry.amount / fallbackEntry.quantity
        val perQtyRounded = round(rawPerQty * 100.0) / 100.0
        val estAmount = round((rawPerQty * quantity) * 100.0) / 100.0
        return PurchaseEstimate(
            estimatedAmount = estAmount,
            unitRate = null,
            unitRateBaseLabel = null,
            perQtyRate = perQtyRounded,
            perQtyUnitLabel = fallbackEntry.unit,
            isFromHistory = true
        )
    }

    fun computePriceIncreaseSummary(
        purchases: List<PurchaseEntity>,
        units: List<UnitEntity>,
        range: PriceIncreaseRange
    ): PriceIncreaseSummary {
        val exactPurchases = purchases.filter { it.isPriced && it.hasExactWeight && it.amount > 0.0 }
        val windowMonths = when (range) {
            PriceIncreaseRange.ONE_MONTH -> recentMonthKeys(1).toSet()
            PriceIncreaseRange.THREE_MONTHS -> recentMonthKeys(3).toSet()
        }
        val windowProductNames = exactPurchases
            .filter { it.date.length >= 7 && it.date.take(7) in windowMonths }
            .map { it.productName.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.US) }

        var comparedCount = 0
        var increasedCount = 0
        var totalHike = 0.0
        windowProductNames.forEach { name ->
            val comp = getProductUnitComparison(name, exactPurchases, units)
            if (comp.hasHistory) {
                comparedCount++
                if (comp.diff > 0.005) {
                    increasedCount++
                    totalHike += comp.diff
                }
            }
        }
        return PriceIncreaseSummary(
            totalHikeAmount = round(totalHike * 100.0) / 100.0,
            increasedCount = increasedCount,
            comparedCount = comparedCount
        )
    }

    fun estimatePlanItemCost(
        productName: String,
        quantity: Double,
        unitSymbol: String,
        purchases: List<PurchaseEntity>,
        units: List<UnitEntity>
    ): Double {
        val comp = getProductUnitComparison(productName, purchases, units)
        val unit = getUnitBySymbol(unitSymbol, units)
        if (comp.latestPurchase == null || comp.latest == null || quantity <= 0.0) return 0.0
        val factor = if (unit.factorToBase > 0.0) unit.factorToBase else 1.0
        val normalizedQty = quantity * factor
        val convertedLatest = convertPriceToTargetBase(
            NormalizedUnitPrice(comp.latest, comp.baseLabel),
            shortBaseLabel(unit.baseLabel)
        ) ?: comp.latest
        return round(convertedLatest * normalizedQty * 100.0) / 100.0
    }

    fun groupPurchasesByMonth(purchases: List<PurchaseEntity>): List<MonthGroup> {
        val grouped = purchases.groupBy { it.date.take(7).ifBlank { currentMonthKey() } }
        return grouped.entries
            .sortedByDescending { it.key }
            .map { (ym, items) ->
                MonthGroup(
                    monthKey = ym,
                    year = ym.take(4),
                    items = items.sortedWith(compareByDescending<PurchaseEntity> { it.date }.thenByDescending { it.createdAt }),
                    total = items.filter { it.isPriced }.sumOf { it.amount }
                )
            }
    }

    /**
     * Computes monthly spending, payments, and carried-forward remaining due.
     * Only entries with priceStatus === 'priced' count toward spending and dues.
     * Purchases with no store selected (storeId.isBlank()) are automatically counted as Cash Paid
     * (fully paid with zero remaining due).
     */
    fun computeMonthlyBalance(
        monthKey: String,
        purchases: List<PurchaseEntity>,
        payments: List<PaymentEntity>,
        storeIdFilter: String? = null
    ): MonthlyBalanceSummary {
        val pricedPurchases = purchases.filter { it.isPriced }
        if (storeIdFilter == CASH_ONLY_FILTER) {
            val monthSpent = pricedPurchases
                .filter { it.date.startsWith(monthKey) && it.storeId.isBlank() }
                .sumOf { it.amount }
            return MonthlyBalanceSummary(
                monthSpent = monthSpent,
                monthPaid = monthSpent,
                previousBalance = 0.0,
                remainingDue = 0.0,
                advanceCredit = 0.0
            )
        }

        val scopedPurchases = if (!storeIdFilter.isNullOrBlank()) {
            pricedPurchases.filter { it.storeId == storeIdFilter }
        } else {
            pricedPurchases
        }
        val scopedPayments = if (!storeIdFilter.isNullOrBlank()) {
            payments.filter { it.storeId == storeIdFilter }
        } else {
            payments
        }

        val prevPurchases = scopedPurchases
            .filter { it.date.length >= 7 && it.date.take(7) < monthKey }
            .sumOf { it.amount }
        val prevCashPaid = if (storeIdFilter.isNullOrBlank()) {
            scopedPurchases
                .filter { it.date.length >= 7 && it.date.take(7) < monthKey && it.storeId.isBlank() }
                .sumOf { it.amount }
        } else 0.0
        val prevPayments = scopedPayments
            .filter { it.date.length >= 7 && it.date.take(7) < monthKey }
            .sumOf { it.amount } + prevCashPaid
        val previousBalance = prevPurchases - prevPayments

        val monthSpent = scopedPurchases
            .filter { it.date.startsWith(monthKey) }
            .sumOf { it.amount }
        val monthCashPaid = if (storeIdFilter.isNullOrBlank()) {
            scopedPurchases
                .filter { it.date.startsWith(monthKey) && it.storeId.isBlank() }
                .sumOf { it.amount }
        } else 0.0
        val monthPaid = scopedPayments
            .filter { it.date.startsWith(monthKey) }
            .sumOf { it.amount } + monthCashPaid

        val netDue = previousBalance + monthSpent - monthPaid
        return MonthlyBalanceSummary(
            monthSpent = monthSpent,
            monthPaid = monthPaid,
            previousBalance = previousBalance,
            remainingDue = max(0.0, netDue),
            advanceCredit = max(0.0, -netDue)
        )
    }

    fun computeHomeSpendingSummary(
        timeframe: HomeSpendingTimeframe,
        purchases: List<PurchaseEntity>,
        payments: List<PaymentEntity>
    ): HomeSpendingSummary {
        val pricedPurchases = purchases.filter { it.isPriced }
        return when (timeframe) {
            HomeSpendingTimeframe.CURRENT_MONTH -> {
                val ym = currentMonthKey()
                val bal = computeMonthlyBalance(ym, pricedPurchases, payments)
                val count = pricedPurchases.count { it.date.startsWith(ym) }
                HomeSpendingSummary(
                    title = "${formatMonthYear(ym)} spending",
                    badge = formatMonthYear(ym),
                    spent = bal.monthSpent,
                    paid = bal.monthPaid,
                    remainingDue = bal.remainingDue,
                    previousBalance = bal.previousBalance,
                    advanceCredit = bal.advanceCredit,
                    entryCount = count
                )
            }
            HomeSpendingTimeframe.PREVIOUS_MONTH -> {
                val ym = previousMonthKey()
                val bal = computeMonthlyBalance(ym, pricedPurchases, payments)
                val count = pricedPurchases.count { it.date.startsWith(ym) }
                HomeSpendingSummary(
                    title = "${formatMonthYear(ym)} spending",
                    badge = "Previous month",
                    spent = bal.monthSpent,
                    paid = bal.monthPaid,
                    remainingDue = bal.remainingDue,
                    previousBalance = bal.previousBalance,
                    advanceCredit = bal.advanceCredit,
                    entryCount = count
                )
            }
            HomeSpendingTimeframe.THIS_QUARTER -> {
                val months = recentMonthKeys(3)
                val monthSet = months.toSet()
                val startYM = months.first()
                val prevPurchases = pricedPurchases.filter { it.date.length >= 7 && it.date.take(7) < startYM }.sumOf { it.amount }
                val prevCash = pricedPurchases.filter { it.date.length >= 7 && it.date.take(7) < startYM && it.storeId.isBlank() }.sumOf { it.amount }
                val prevPay = payments.filter { it.date.length >= 7 && it.date.take(7) < startYM }.sumOf { it.amount } + prevCash
                val previousBalance = prevPurchases - prevPay

                val periodPurchases = pricedPurchases.filter { it.date.length >= 7 && it.date.take(7) in monthSet }
                val spent = periodPurchases.sumOf { it.amount }
                val cashPaid = periodPurchases.filter { it.storeId.isBlank() }.sumOf { it.amount }
                val paid = payments.filter { it.date.length >= 7 && it.date.take(7) in monthSet }.sumOf { it.amount } + cashPaid
                val netDue = previousBalance + spent - paid

                HomeSpendingSummary(
                    title = "This quarter spending",
                    badge = "Last 3 months",
                    spent = spent,
                    paid = paid,
                    remainingDue = max(0.0, netDue),
                    previousBalance = previousBalance,
                    advanceCredit = max(0.0, -netDue),
                    entryCount = periodPurchases.size
                )
            }
            HomeSpendingTimeframe.THIS_YEAR -> {
                val year = currentYearKey()
                val startYM = "$year-01"
                val prevPurchases = pricedPurchases.filter { it.date.length >= 7 && it.date.take(7) < startYM }.sumOf { it.amount }
                val prevCash = pricedPurchases.filter { it.date.length >= 7 && it.date.take(7) < startYM && it.storeId.isBlank() }.sumOf { it.amount }
                val prevPay = payments.filter { it.date.length >= 7 && it.date.take(7) < startYM }.sumOf { it.amount } + prevCash
                val previousBalance = prevPurchases - prevPay

                val yearPurchases = pricedPurchases.filter { it.date.startsWith(year) }
                val spent = yearPurchases.sumOf { it.amount }
                val cashPaid = yearPurchases.filter { it.storeId.isBlank() }.sumOf { it.amount }
                val paid = payments.filter { it.date.startsWith(year) }.sumOf { it.amount } + cashPaid
                val netDue = previousBalance + spent - paid

                HomeSpendingSummary(
                    title = "$year spending",
                    badge = "This year",
                    spent = spent,
                    paid = paid,
                    remainingDue = max(0.0, netDue),
                    previousBalance = previousBalance,
                    advanceCredit = max(0.0, -netDue),
                    entryCount = yearPurchases.size
                )
            }
        }
    }
}

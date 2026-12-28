package com.example

import com.example.data.BasketBackupCodec
import com.example.data.model.AccentColor
import com.example.data.model.AppSettings
import com.example.data.model.BasketDataSnapshot
import com.example.data.model.HomeSpendingTimeframe
import com.example.data.model.PaymentEntity
import com.example.data.model.PriceIncreaseRange
import com.example.data.model.PurchaseEntity
import com.example.data.model.StoreEntity
import com.example.data.model.defaultUnits
import com.example.domain.LedgerMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TwoStageKhataTest {

    private val units = defaultUnits()

    @Test
    fun `acceptance scenario shrinkflation caught across two stage khata`() {
        val storeId = "store_kirana"
        val prevMonth = LedgerMath.previousMonthKey()
        val curMonth = LedgerMath.currentMonthKey()

        // 1. Previous month priced entry: Refined oil, 2 pack, 910 g each (1.82 kg), ₹320 -> ₹175.82/kg (₹160/pack)
        val prevOil = PurchaseEntity(
            id = "pur_prev",
            productName = "Refined oil",
            quantity = 2.0,
            unit = "pack",
            amount = 320.0,
            date = "$prevMonth-10",
            storeId = storeId,
            netWeightValue = 910.0,
            netWeightUnit = "g",
            priceStatus = PurchaseEntity.PRICE_STATUS_PRICED,
            packWeight = 910.0,
            packUnit = "g",
            baseQty = 1820.0,
            weightConfidence = PurchaseEntity.WEIGHT_CONFIDENCE_EXACT
        )
        val prevNorm = LedgerMath.computeNormalizedUnitPrice(prevOil, units)
        assertEquals(175.82, prevNorm.unitPrice, 0.01)
        assertEquals("kg", prevNorm.baseLabel)
        assertEquals("2 pack (910 g each = 1.82 kg)", LedgerMath.formatPurchaseQuantity(prevOil))

        // 2. Current month delivery entry: Refined oil, 2 pack, 750 g each (1.5 kg), Price pending ON
        val pendingOil = PurchaseEntity(
            id = "pur_cur_pending",
            productName = "Refined oil",
            quantity = 2.0,
            unit = "pack",
            amount = 0.0,
            date = "$curMonth-05",
            storeId = storeId,
            netWeightValue = 750.0,
            netWeightUnit = "g",
            priceStatus = PurchaseEntity.PRICE_STATUS_AWAITING,
            packWeight = 750.0,
            packUnit = "g",
            baseQty = 1500.0,
            weightConfidence = PurchaseEntity.WEIGHT_CONFIDENCE_EXACT
        )

        val beforeSettlePurchases = listOf(prevOil, pendingOil)
        val curBalBefore = LedgerMath.computeMonthlyBalance(curMonth, beforeSettlePurchases, emptyList(), storeId)
        assertEquals(0.0, curBalBefore.monthSpent, 0.001)
        assertEquals(320.0, curBalBefore.remainingDue, 0.001)

        val hikeBefore = LedgerMath.computePriceIncreaseSummary(beforeSettlePurchases, units, PriceIncreaseRange.ONE_MONTH)
        assertEquals(0, hikeBefore.comparedCount)

        // 3. Live preview in Settle Khata when user types ₹320 -> ₹213.33/kg · ₹160/pack and +₹37.51/kg
        val preview = LedgerMath.computeSettlePreview(
            purchase = pendingOil,
            enteredAmount = 320.0,
            packWeight = 750.0,
            packUnit = "g",
            weightUnknown = false,
            purchases = beforeSettlePurchases,
            units = units
        )
        assertEquals(213.33, preview.primaryUnitPrice, 0.01)
        assertEquals("kg", preview.primaryBaseLabel)
        assertEquals(160.0, preview.perPackPrice ?: 0.0, 0.01)
        assertEquals("pack", preview.perPackLabel)
        assertTrue(preview.hasBaseline)
        assertEquals(37.51, preview.deltaVsLastExact ?: 0.0, 0.01)

        // Settled entry saves ₹320 without creating any payment record
        val settledOil = pendingOil.copy(
            amount = 320.0,
            priceStatus = PurchaseEntity.PRICE_STATUS_PRICED
        )
        val afterSettlePurchases = listOf(prevOil, settledOil)
        val payments = emptyList<PaymentEntity>()
        val curBalAfter = LedgerMath.computeMonthlyBalance(curMonth, afterSettlePurchases, payments, storeId)
        assertEquals(320.0, curBalAfter.monthSpent, 0.001)
        assertEquals(0.0, curBalAfter.monthPaid, 0.001)
        assertEquals(640.0, curBalAfter.remainingDue, 0.001)

        val homeSummary = LedgerMath.computeHomeSpendingSummary(
            HomeSpendingTimeframe.CURRENT_MONTH,
            afterSettlePurchases,
            payments
        )
        assertEquals(320.0, homeSummary.spent, 0.001)
        assertEquals(640.0, homeSummary.remainingDue, 0.001)

        val comp = LedgerMath.getProductUnitComparison("Refined oil", afterSettlePurchases, units)
        assertTrue(comp.hasHistory)
        assertEquals(213.33, comp.latest ?: 0.0, 0.01)
        assertEquals(175.82, comp.previous ?: 0.0, 0.01)
        assertEquals(37.51, comp.diff, 0.01)

        // 4. Weight unknown test: another ₹400 entry with weightConfidence == "unknown"
        val unknownWeightOil = PurchaseEntity(
            id = "pur_unknown_wt",
            productName = "Refined oil",
            quantity = 2.0,
            unit = "pack",
            amount = 400.0,
            date = "$curMonth-12",
            storeId = storeId,
            priceStatus = PurchaseEntity.PRICE_STATUS_PRICED,
            packWeight = null,
            packUnit = null,
            baseQty = null,
            weightConfidence = PurchaseEntity.WEIGHT_CONFIDENCE_UNKNOWN
        )
        val withUnknown = afterSettlePurchases + unknownWeightOil
        val balWithUnknown = LedgerMath.computeMonthlyBalance(curMonth, withUnknown, payments, storeId)
        assertEquals(720.0, balWithUnknown.monthSpent, 0.001)
        assertEquals(1040.0, balWithUnknown.remainingDue, 0.001)

        // Unit price comparison & exact history ignore the unknown-weight entry
        val exactOnly = LedgerMath.getExactPricedProductPurchases("Refined oil", withUnknown)
        assertEquals(2, exactOnly.size)
        val compWithUnknown = LedgerMath.getProductUnitComparison("Refined oil", withUnknown, units)
        assertEquals(213.33, compWithUnknown.latest ?: 0.0, 0.01)
        assertEquals(37.51, compWithUnknown.diff, 0.01)
    }

    @Test
    fun `normalization converts g to kg above 1000g and shows 100g below 1000g`() {
        val smallG = LedgerMath.computeNormalizedUnitPrice(
            amount = 50.0,
            quantity = 1.0,
            unitSymbol = "g",
            units = units
        )
        // Wait: 1 g at ₹50 is ₹5000 per 100 g
        assertEquals("100 g", smallG.baseLabel)

        val smallPackG = PurchaseEntity(
            id = "p_small",
            productName = "Spices",
            quantity = 2.0,
            unit = "pack",
            amount = 100.0,
            date = "2026-05-01",
            storeId = "s1",
            netWeightValue = 250.0,
            netWeightUnit = "g",
            packWeight = 250.0,
            packUnit = "g",
            baseQty = 500.0
        )
        val normSmall = LedgerMath.computeNormalizedUnitPrice(smallPackG, units)
        assertEquals("100 g", normSmall.baseLabel)
        assertEquals(20.0, normSmall.unitPrice, 0.01)

        val largePackG = smallPackG.copy(
            id = "p_large",
            quantity = 2.0,
            amount = 400.0,
            packWeight = 1000.0,
            netWeightValue = 1000.0,
            baseQty = 2000.0
        )
        val normLarge = LedgerMath.computeNormalizedUnitPrice(largePackG, units)
        assertEquals("kg", normLarge.baseLabel)
        assertEquals(200.0, normLarge.unitPrice, 0.01)

        val converted = LedgerMath.convertPriceToTargetBase(normSmall, "kg")
        assertNotNull(converted)
        assertEquals(200.0, converted ?: 0.0, 0.01)
    }

    @Test
    fun `recent pack weights and unit consistency hint work cleanly`() {
        val storeId = "s1"
        val purchases = listOf(
            PurchaseEntity(
                id = "1", productName = "Refined oil", quantity = 1.0, unit = "pack",
                amount = 150.0, date = "2026-01-01", storeId = storeId, createdAt = 100L,
                netWeightValue = 910.0, netWeightUnit = "g", packWeight = 910.0, packUnit = "g", baseQty = 910.0
            ),
            PurchaseEntity(
                id = "2", productName = "Refined oil", quantity = 2.0, unit = "pack",
                amount = 300.0, date = "2026-02-01", storeId = storeId, createdAt = 200L,
                netWeightValue = 850.0, netWeightUnit = "g", packWeight = 850.0, packUnit = "g", baseQty = 1700.0
            ),
            PurchaseEntity(
                id = "3", productName = "Refined oil", quantity = 1.0, unit = "pack",
                amount = 0.0, date = "2026-03-01", storeId = storeId, createdAt = 300L,
                netWeightValue = 750.0, netWeightUnit = "g", packWeight = 750.0, packUnit = "g", baseQty = 750.0,
                priceStatus = PurchaseEntity.PRICE_STATUS_AWAITING
            )
        )
        val recent = LedgerMath.recentPackWeightsForProduct("Refined oil", purchases, limit = 3)
        assertEquals(listOf(750.0 to "g", 850.0 to "g", 910.0 to "g"), recent)

        val mismatchHint = LedgerMath.previousExactUnitHint("Refined oil", "ml", purchases, units)
        assertNotNull(mismatchHint)
        assertTrue(mismatchHint!!.contains("g"))

        val sameFamilyHint = LedgerMath.previousExactUnitHint("Refined oil", "Kg", purchases, units)
        assertNull(sameFamilyHint)
    }

    @Test
    fun `json and csv backup codecs migrate legacy records and preserve awaiting price`() {
        // Legacy JSON missing new fields
        val legacyJson = """
            {
              "purchases": [
                {
                  "id": "old_1",
                  "productName": "Sugar",
                  "quantity": 2,
                  "unit": "Kg",
                  "amount": 90,
                  "date": "2025-11-10",
                  "storeId": "s1",
                  "netWeightValue": 500,
                  "netWeightUnit": "g"
                }
              ],
              "stores": [{"id": "s1", "name": "Kirana", "category": "Grocery shop"}]
            }
        """.trimIndent()
        val parsedLegacy = BasketBackupCodec.fromJson(legacyJson)
        assertEquals(1, parsedLegacy.purchases.size)
        val oldP = parsedLegacy.purchases.first()
        assertEquals(PurchaseEntity.PRICE_STATUS_PRICED, oldP.priceStatus)
        assertEquals(PurchaseEntity.WEIGHT_CONFIDENCE_EXACT, oldP.weightConfidence)
        assertEquals(500.0, oldP.packWeight ?: 0.0, 0.001)
        assertEquals("g", oldP.packUnit)
        assertEquals(1000.0, oldP.baseQty ?: 0.0, 0.001)

        // Roundtrip with awaiting_price & unknown weight
        val awaiting = PurchaseEntity(
            id = "pending_1",
            productName = "Atta",
            quantity = 2.0,
            unit = "pack",
            amount = 0.0,
            date = "2026-04-01",
            storeId = "s1",
            priceStatus = PurchaseEntity.PRICE_STATUS_AWAITING,
            packWeight = 5.0,
            packUnit = "Kg",
            baseQty = 10.0,
            weightConfidence = PurchaseEntity.WEIGHT_CONFIDENCE_EXACT
        )
        val snapshot = BasketDataSnapshot(
            purchases = listOf(oldP, awaiting),
            stores = listOf(StoreEntity(id = "s1", name = "Kirana"))
        )
        val exportedJson = BasketBackupCodec.toJson(snapshot)
        val reimported = BasketBackupCodec.fromJson(exportedJson)
        assertEquals(2, reimported.purchases.size)
        val rePending = reimported.purchases.find { it.id == "pending_1" }!!
        assertTrue(rePending.isAwaitingPrice)
        assertEquals(0.0, rePending.amount, 0.001)
        assertEquals(5.0, rePending.packWeight ?: 0.0, 0.001)
        assertEquals(10.0, rePending.baseQty ?: 0.0, 0.001)

        val csv = BasketBackupCodec.purchasesToCsv(snapshot.purchases, snapshot.stores, emptyList(), units)
        val parsedCsv = BasketBackupCodec.parseCsvPurchases(csv)
        assertEquals(2, parsedCsv.size)
        assertFalse(parsedCsv[0].isAwaitingPrice)
        assertTrue(parsedCsv[1].isAwaitingPrice)
        assertEquals(0.0, parsedCsv[1].amount, 0.001)
        assertEquals(5.0, parsedCsv[1].packWeight ?: 0.0, 0.001)
    }

    @Test
    fun `last exact pack weight prioritizes matching product and unit then falls back across scale units`() {
        val purchases = listOf(
            PurchaseEntity(
                id = "o1", productName = "Refined oil", quantity = 1.0, unit = "carton",
                amount = 1500.0, date = "2026-01-10", storeId = "s1", createdAt = 100L,
                netWeightValue = 1000.0, netWeightUnit = "ml", packWeight = 1000.0, packUnit = "ml", baseQty = 1000.0
            ),
            PurchaseEntity(
                id = "o2", productName = "Refined oil", quantity = 2.0, unit = "pouch",
                amount = 320.0, date = "2026-02-10", storeId = "s1", createdAt = 200L,
                netWeightValue = 910.0, netWeightUnit = "g", packWeight = 910.0, packUnit = "g", baseQty = 1820.0
            ),
            PurchaseEntity(
                id = "o3", productName = "Refined oil", quantity = 1.0, unit = "pouch",
                amount = 180.0, date = "2026-03-10", storeId = "s1", createdAt = 300L,
                weightConfidence = PurchaseEntity.WEIGHT_CONFIDENCE_UNKNOWN
            ),
            PurchaseEntity(
                id = "other", productName = "Atta", quantity = 1.0, unit = "pouch",
                amount = 250.0, date = "2026-04-01", storeId = "s1", createdAt = 400L,
                netWeightValue = 5.0, netWeightUnit = "Kg", packWeight = 5.0, packUnit = "Kg", baseQty = 5.0
            )
        )

        // Exact (product + unit) match returns 910 g (ignores unknown-weight o3 and other product)
        val pouchWeight = LedgerMath.lastExactPackWeightForProduct("Refined oil", "pouch", purchases)
        assertEquals(910.0 to "g", pouchWeight)

        // Different unit on same product prioritizes that unit's latest exact weight
        val cartonWeight = LedgerMath.lastExactPackWeightForProduct("Refined oil", "carton", purchases)
        assertEquals(1000.0 to "ml", cartonWeight)

        // New scale unit for same product falls back to most recent exact pack weight across any unit (o2)
        val lotWeight = LedgerMath.lastExactPackWeightForProduct("Refined oil", "lot", purchases)
        assertEquals(910.0 to "g", lotWeight)

        // Unrecorded product returns null
        assertNull(LedgerMath.lastExactPackWeightForProduct("Sugar", "pouch", purchases))
    }

    @Test
    fun `computePurchaseEstimate calculates live rate, weight-based estimate, and weight-unknown fallback`() {
        val history = listOf(
            PurchaseEntity(
                id = "h1", productName = "Refined oil", quantity = 2.0, unit = "pouch",
                amount = 360.0, date = "2026-02-01", storeId = "s1", createdAt = 100L,
                netWeightValue = 900.0, netWeightUnit = "g", packWeight = 900.0, packUnit = "g", baseQty = 1800.0
            ),
            PurchaseEntity(
                id = "h_pending", productName = "Refined oil", quantity = 1.0, unit = "pouch",
                amount = 0.0, date = "2026-03-01", storeId = "s1", createdAt = 200L,
                netWeightValue = 800.0, netWeightUnit = "g", packWeight = 800.0, packUnit = "g", baseQty = 800.0,
                priceStatus = PurchaseEntity.PRICE_STATUS_AWAITING
            )
        )

        // 1. Live priced mode: computes unit rate
        val live = LedgerMath.computePurchaseEstimate(
            productName = "Refined oil",
            quantity = 2.0,
            unitSymbol = "pouch",
            enteredAmount = 320.0,
            packWeight = 800.0,
            packUnit = "g",
            isScaleUnit = true,
            pricePending = false,
            weightUnknown = false,
            purchases = history,
            units = units
        )
        assertNotNull(live)
        assertFalse(live!!.isFromHistory)
        assertEquals(200.0, live.unitRate ?: 0.0, 0.01)
        assertEquals("kg", live.unitRateBaseLabel)

        // 2. Price pending with known weight (2 x 800 g = 1.6 kg at historical ₹200/kg -> Est ₹320)
        val pendingWithWeight = LedgerMath.computePurchaseEstimate(
            productName = "Refined oil",
            quantity = 2.0,
            unitSymbol = "pouch",
            enteredAmount = 0.0,
            packWeight = 800.0,
            packUnit = "g",
            isScaleUnit = true,
            pricePending = true,
            weightUnknown = false,
            purchases = history,
            units = units
        )
        assertNotNull(pendingWithWeight)
        assertTrue(pendingWithWeight!!.isFromHistory)
        assertEquals(320.0, pendingWithWeight.estimatedAmount, 0.01)
        assertEquals(200.0, pendingWithWeight.unitRate ?: 0.0, 0.01)

        // 3. Price pending & Weight unknown (3 pouches at last ₹180/pouch -> Est ₹540)
        val unknownWeightEst = LedgerMath.computePurchaseEstimate(
            productName = "Refined oil",
            quantity = 3.0,
            unitSymbol = "pouch",
            enteredAmount = 0.0,
            packWeight = null,
            packUnit = "",
            isScaleUnit = true,
            pricePending = true,
            weightUnknown = true,
            purchases = history,
            units = units
        )
        assertNotNull(unknownWeightEst)
        assertTrue(unknownWeightEst!!.isFromHistory)
        assertEquals(540.0, unknownWeightEst.estimatedAmount, 0.01)
        assertNull(unknownWeightEst.unitRate)
        assertEquals(180.0, unknownWeightEst.perQtyRate ?: 0.0, 0.01)
        assertEquals("pouch", unknownWeightEst.perQtyUnitLabel)
    }

    @Test
    fun `advance awaiting bill setting defaults off, preserves blue default accent, and roundtrips in json`() {
        val defaults = AppSettings()
        assertFalse(defaults.advanceAwaitingBill)
        assertEquals(AccentColor.BLUE, defaults.accentColor)

        val enabledSnapshot = BasketDataSnapshot(
            settings = defaults.copy(advanceAwaitingBill = true)
        )
        val json = BasketBackupCodec.toJson(enabledSnapshot)
        val restored = BasketBackupCodec.fromJson(json)
        assertTrue(restored.settings.advanceAwaitingBill)

        val legacyWithoutField = BasketBackupCodec.fromJson("""{"purchases": [], "stores": []}""")
        assertFalse(legacyWithoutField.settings.advanceAwaitingBill)
    }
}

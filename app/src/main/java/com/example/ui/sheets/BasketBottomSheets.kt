package com.example.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BasketDataSnapshot
import com.example.data.model.DefaultDateMode
import com.example.data.model.PurchaseEntity
import com.example.domain.LedgerMath
import com.example.ui.components.AmbientMintBackdrop
import com.example.ui.components.GlassListRow
import com.example.ui.components.GlassSubCard
import com.example.ui.components.OneUiDangerButton
import com.example.ui.components.OneUiIconButton
import com.example.ui.components.OneUiPickerField
import com.example.ui.components.OneUiPickerOption
import com.example.ui.components.OneUiPrimaryButton
import com.example.ui.components.OneUiSecondaryButton
import com.example.ui.components.OneUiTextField
import com.example.ui.theme.BasketThemeTokens
import com.example.viewmodel.BasketSheet
import com.example.viewmodel.BasketViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasketSheetHost(
    sheet: BasketSheet?,
    data: BasketDataSnapshot,
    viewModel: BasketViewModel,
    onExportJson: () -> Unit,
    onExportAllCsv: () -> Unit
) {
    if (sheet == null) return
    val palette = BasketThemeTokens.palette

    if (sheet is BasketSheet.SettleKhata) {
        SettleKhataModalSheet(
            sheet = sheet,
            data = data,
            viewModel = viewModel
        )
        return
    }

    if (sheet is BasketSheet.PurchaseForm) {
        PurchaseFullScreenOverlay(
            sheet = sheet,
            data = data,
            viewModel = viewModel
        )
        return
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val title = when (sheet) {
        is BasketSheet.PurchaseForm -> if (sheet.existing != null) "Edit Purchase" else "Add Purchase"
        is BasketSheet.ProductForm -> if (sheet.existing != null) "Edit Product" else "Add Product"
        is BasketSheet.ProductHoldActions -> data.products.find { it.id == sheet.productId }?.name ?: "Product"
        is BasketSheet.CategoryForm -> if (sheet.existing != null) "Edit Category" else "Add Category"
        is BasketSheet.CategoryHoldActions -> data.categories.find { it.id == sheet.categoryId }?.name ?: "Category"
        is BasketSheet.CategoryAddProducts -> {
            val name = data.categories.find { it.id == sheet.categoryId }?.name ?: "Category"
            "Add products to $name"
        }
        is BasketSheet.StoreForm -> if (sheet.existing != null) "Edit Store" else "Add store"
        is BasketSheet.StoreHoldActions -> data.stores.find { it.id == sheet.storeId }?.name ?: "Store"
        is BasketSheet.PaymentForm -> {
            val stName = data.stores.find { it.id == sheet.storeId }?.name.orEmpty()
            if (sheet.existing != null) "Edit payment" else "Add payment · $stName"
        }
        is BasketSheet.ShoppingPlanForm -> "Add to shopping plan"
        is BasketSheet.NoteForm -> if (sheet.existing != null) "Edit note" else "New note"
        is BasketSheet.BudgetForm -> if (sheet.existing != null) "Edit Budget" else "Add Budget"
        is BasketSheet.PriceWatchForm -> "Add to Price Watch"
        is BasketSheet.ReminderForm -> if (sheet.existing != null) "Edit Reminder" else "Add Reminder"
        is BasketSheet.UnitForm -> if (sheet.existing != null) "Edit Unit" else "Add Unit"
        is BasketSheet.SettleKhata -> "Settle Khata"
        is BasketSheet.ExportOptions -> "Export Data"
        is BasketSheet.ClearDataConfirm -> "Manage Data"
    }

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeSheet() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = palette.glassSheet,
        scrimColor = Color.Black.copy(alpha = 0.56f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.textMuted.copy(alpha = 0.55f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                OneUiIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    size = 36.dp,
                    onClick = { viewModel.closeSheet() }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (sheet) {
                    is BasketSheet.PurchaseForm -> Unit
                    is BasketSheet.ProductForm -> ProductFormContent(sheet, data, viewModel)
                    is BasketSheet.ProductHoldActions -> ProductHoldContent(sheet, viewModel)
                    is BasketSheet.CategoryForm -> CategoryFormContent(sheet, viewModel)
                    is BasketSheet.CategoryHoldActions -> CategoryHoldContent(sheet, viewModel)
                    is BasketSheet.CategoryAddProducts -> CategoryAddProductsContent(sheet, data, viewModel)
                    is BasketSheet.StoreForm -> StoreFormContent(sheet, data, viewModel)
                    is BasketSheet.StoreHoldActions -> StoreHoldContent(sheet, viewModel)
                    is BasketSheet.PaymentForm -> PaymentFormContent(sheet, data, viewModel)
                    is BasketSheet.ShoppingPlanForm -> ShoppingPlanFormContent(data, viewModel)
                    is BasketSheet.NoteForm -> NoteFormContent(sheet, viewModel)
                    is BasketSheet.BudgetForm -> BudgetFormContent(sheet, data, viewModel)
                    is BasketSheet.PriceWatchForm -> PriceWatchFormContent(data, viewModel)
                    is BasketSheet.ReminderForm -> ReminderFormContent(sheet, viewModel)
                    is BasketSheet.UnitForm -> UnitFormContent(sheet, viewModel)
                    is BasketSheet.SettleKhata -> Unit
                    is BasketSheet.ExportOptions -> ExportOptionsContent(
                        onExportJson = {
                            viewModel.closeSheet()
                            onExportJson()
                        },
                        onExportCsv = {
                            viewModel.closeSheet()
                            onExportAllCsv()
                        }
                    )
                    is BasketSheet.ClearDataConfirm -> ClearDataContent(viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PurchaseFullScreenOverlay(
    sheet: BasketSheet.PurchaseForm,
    data: BasketDataSnapshot,
    viewModel: BasketViewModel
) {
    val palette = BasketThemeTokens.palette
    val sym = data.settings.currencySymbol
    val existing = sheet.existing
    val defaultUnit = data.units.firstOrNull()?.symbol ?: "Kg"

    val scaleUnits = data.settings.scaleUnits
    val scaleLower = remember(scaleUnits) { scaleUnits.map { it.lowercase() }.toSet() }
    val standardUnitChips = remember(data.units, scaleLower) {
        data.units.map { it.symbol }
            .filterNot { it.lowercase() in scaleLower }
            .distinctBy { it.lowercase() }
    }
    val scaleUnitChips = remember(data.units, scaleUnits, scaleLower) {
        (data.units.map { it.symbol }.filter { it.lowercase() in scaleLower } + scaleUnits)
            .distinctBy { it.lowercase() }
    }
    val measurementUnitOptions = remember(data.units, scaleLower) {
        val nonScale = data.units.filterNot { it.symbol.lowercase() in scaleLower }
        val base = nonScale.ifEmpty { data.units }
        base.map { OneUiPickerOption(it.symbol, "${it.symbol} (${it.name})") }
    }

    val initialDate = remember(sheet, data.settings.defaultDateMode, data.settings.lastPurchaseDate) {
        when {
            existing != null -> existing.date
            sheet.presetDate.isNotBlank() -> sheet.presetDate
            data.settings.defaultDateMode == DefaultDateMode.LAST_CHOSEN &&
                data.settings.lastPurchaseDate.isNotBlank() -> data.settings.lastPurchaseDate
            else -> LedgerMath.todayIso()
        }
    }

    var productName by remember(sheet) { mutableStateOf(existing?.productName ?: sheet.presetProductName) }
    var quantityText by remember(sheet) {
        mutableStateOf(LedgerMath.formatQuantity(existing?.quantity ?: sheet.presetQuantity))
    }
    var selectedUnit by remember(sheet) {
        mutableStateOf(existing?.unit ?: sheet.presetUnit.ifBlank { defaultUnit })
    }
    var netWeightText by remember(sheet) {
        mutableStateOf(existing?.effectivePackWeight?.let { LedgerMath.formatQuantity(it) } ?: "")
    }
    var netWeightUnit by remember(sheet) {
        mutableStateOf(
            existing?.effectivePackUnit?.takeIf { it.isNotBlank() }
                ?: measurementUnitOptions.find { it.id.equals("g", ignoreCase = true) }?.id
                ?: measurementUnitOptions.firstOrNull()?.id
                ?: "g"
        )
    }
    var weightTouchedByUser by remember(sheet) {
        mutableStateOf(existing != null && (existing.effectivePackWeight != null || existing.hasExactWeight == false))
    }
    var autoFilledForKey by remember(sheet) { mutableStateOf("") }

    var amountText by remember(sheet) {
        mutableStateOf(
            when {
                existing != null && existing.isAwaitingPrice -> ""
                existing != null -> LedgerMath.formatQuantity(existing.amount)
                sheet.presetAmount != null -> LedgerMath.formatQuantity(sheet.presetAmount)
                else -> ""
            }
        )
    }
    var dateText by remember(sheet) { mutableStateOf(initialDate) }
    val recentStoreId = remember(data.stores, data.settings.lastStoreId, data.purchases) {
        val validIds = data.stores.map { it.id }.toSet()
        val saved = data.settings.lastStoreId
        when {
            saved.isNotBlank() && validIds.contains(saved) -> saved
            else -> data.purchases
                .filter { it.storeId.isNotBlank() && validIds.contains(it.storeId) }
                .maxByOrNull { it.createdAt }
                ?.storeId
                .orEmpty()
        }
    }
    var storeId by remember(sheet) {
        mutableStateOf(
            when {
                existing != null -> existing.storeId
                sheet.presetStoreId.isNotBlank() -> sheet.presetStoreId
                else -> recentStoreId
            }
        )
    }
    var pricePending by remember(sheet) {
        mutableStateOf(
            existing?.isAwaitingPrice == true && storeId.isNotBlank()
        )
    }
    var weightUnknown by remember(sheet) {
        mutableStateOf(existing?.hasExactWeight == false)
    }
    var isPaid by remember(sheet) {
        mutableStateOf(
            when {
                existing != null -> {
                    existing.storeId.isBlank() ||
                        existing.isPaid ||
                        (existing.linkedPaymentId.isNotBlank() && data.payments.any { it.id == existing.linkedPaymentId })
                }
                storeId.isBlank() -> true
                else -> false
            }
        )
    }
    var userToggledPaid by remember(sheet) { mutableStateOf(false) }
    var categoryId by remember(sheet) { mutableStateOf(existing?.categoryId ?: "") }

    val effectivePricePending = storeId.isNotBlank() && pricePending

    val isScaleUnitSelected = remember(selectedUnit, scaleUnits) {
        LedgerMath.isScaleUnit(selectedUnit, scaleUnits)
    }

    // Per-product + unit auto-fill for last saved pack weight (only if user hasn't manually edited weight)
    LaunchedEffect(productName, selectedUnit, isScaleUnitSelected, weightTouchedByUser, data.purchases) {
        if (existing == null && isScaleUnitSelected && !weightTouchedByUser) {
            val autoWeight = LedgerMath.lastExactPackWeightForProduct(productName, selectedUnit, data.purchases)
            if (autoWeight != null) {
                netWeightText = LedgerMath.formatQuantity(autoWeight.first)
                netWeightUnit = autoWeight.second
                autoFilledForKey = productName.trim().lowercase()
            } else if (autoFilledForKey.isNotBlank()) {
                netWeightText = ""
                autoFilledForKey = ""
            }
        }
    }

    val effectiveWeightUnknown = isScaleUnitSelected && weightUnknown
    val effectiveNetWeight = if (isScaleUnitSelected && !effectiveWeightUnknown) {
        netWeightText.toDoubleOrNull()?.takeIf { it > 0.0 }
    } else null
    val effectiveNetUnit = if (effectiveNetWeight != null) netWeightUnit else ""

    val recentPackWeights = remember(productName, data.purchases, isScaleUnitSelected) {
        if (!isScaleUnitSelected) emptyList()
        else LedgerMath.recentPackWeightsForProduct(productName, data.purchases, limit = 3)
    }
    val unitConsistencyHint = remember(productName, netWeightUnit, data.purchases, data.units, isScaleUnitSelected, effectiveWeightUnknown) {
        if (!isScaleUnitSelected || effectiveWeightUnknown) null
        else LedgerMath.previousExactUnitHint(productName, netWeightUnit, data.purchases, data.units)
    }

    val suggestions = remember(productName, data.products) {
        val q = productName.trim().lowercase()
        if (q.isBlank()) data.products.take(6)
        else data.products.filter { it.name.lowercase().contains(q) && !it.name.equals(q, ignoreCase = true) }.take(5)
    }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val parsedQty = quantityText.toDoubleOrNull() ?: 0.0

    val liveEstimate = remember(
        productName,
        parsedQty,
        selectedUnit,
        parsedAmount,
        effectiveNetWeight,
        effectiveNetUnit,
        isScaleUnitSelected,
        effectivePricePending,
        effectiveWeightUnknown,
        data.purchases,
        data.units,
        existing?.id
    ) {
        LedgerMath.computePurchaseEstimate(
            productName = productName,
            quantity = parsedQty,
            unitSymbol = selectedUnit,
            enteredAmount = parsedAmount,
            packWeight = effectiveNetWeight,
            packUnit = effectiveNetUnit,
            isScaleUnit = isScaleUnitSelected,
            pricePending = effectivePricePending,
            weightUnknown = effectiveWeightUnknown,
            purchases = data.purchases,
            units = data.units,
            excludePurchaseId = existing?.id
        )
    }

    val effectiveIsPaid = when {
        storeId.isBlank() -> true
        effectivePricePending -> false
        else -> isPaid
    }

    val autoPendingOnSave = storeId.isNotBlank() && (effectivePricePending || (amountText.isBlank() && parsedAmount <= 0.0))
    val amountRuleOk = autoPendingOnSave || parsedAmount > 0.0
    val scaleWeightRuleOk = !isScaleUnitSelected || effectiveWeightUnknown || (effectiveNetWeight != null && effectiveNetWeight > 0.0)
    val canSubmit = productName.isNotBlank() && parsedQty > 0.0 && amountRuleOk && scaleWeightRuleOk

    val submitAction = {
        val saveAsPending = storeId.isNotBlank() && (effectivePricePending || amountText.isBlank() || parsedAmount <= 0.0)
        if (saveAsPending && !pricePending) {
            pricePending = true
        }
        viewModel.savePurchase(
            id = existing?.id,
            productName = productName,
            quantity = parsedQty,
            unit = selectedUnit,
            amount = if (saveAsPending) 0.0 else parsedAmount,
            date = dateText,
            storeId = storeId,
            categoryId = categoryId,
            netWeightValue = effectiveNetWeight,
            netWeightUnit = effectiveNetUnit,
            isPaid = effectiveIsPaid,
            priceStatus = if (saveAsPending) PurchaseEntity.PRICE_STATUS_AWAITING else PurchaseEntity.PRICE_STATUS_PRICED,
            weightConfidence = if (effectiveWeightUnknown) PurchaseEntity.WEIGHT_CONFIDENCE_UNKNOWN else PurchaseEntity.WEIGHT_CONFIDENCE_EXACT
        )
    }

    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("purchase_fullscreen_view")
    ) {
        AmbientMintBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Clean non-blurred top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing != null) "Edit Purchase" else "Add Purchase",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                OneUiIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    size = 48.dp,
                    onClick = { viewModel.closeSheet() },
                    modifier = Modifier.testTag("purchase_fullscreen_close")
                )
            }

            // Scrollable form body cleanly bounded between header and bottom bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 18.dp)
                    .padding(top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OneUiTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = "Product name",
                    placeholder = "e.g. Refined oil, Salt, Rice",
                    modifier = Modifier.testTag("input_purchase_product")
                )

                if (suggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestions.forEach { prod ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(palette.bgPill)
                                    .border(1.dp, palette.glassBorder, CircleShape)
                                    .clickable {
                                        productName = prod.name
                                        if (prod.preferredUnit.isNotBlank()) selectedUnit = prod.preferredUnit
                                        if (prod.categoryId.isNotBlank() && categoryId.isBlank()) categoryId = prod.categoryId
                                        if (existing == null) weightTouchedByUser = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(prod.name, style = MaterialTheme.typography.labelMedium, color = palette.accentMint)
                            }
                        }
                    }
                }

                // Symmetrical Quantity & Amount row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    OneUiTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = "Quantity",
                        placeholder = "1",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("input_purchase_quantity")
                    )
                    OneUiTextField(
                        value = if (effectivePricePending) "" else amountText,
                        onValueChange = { amountText = it },
                        label = "Amount ($sym)",
                        placeholder = if (effectivePricePending) "Awaiting bill" else "0.00",
                        enabled = !effectivePricePending,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("input_purchase_amount")
                    )
                }

                // Inline live rate or quantity estimate (no tile card view)
                val estimateInline = when {
                    !effectivePricePending && parsedAmount > 0.0 && liveEstimate?.unitRate != null -> {
                        Triple(
                            "Unit rate: ${LedgerMath.fmtMoney(liveEstimate.unitRate, sym, forceDecimals = true)} per ${liveEstimate.unitRateBaseLabel}",
                            palette.accentMint,
                            Icons.AutoMirrored.Rounded.TrendingUp
                        )
                    }
                    !effectivePricePending && parsedAmount > 0.0 && effectiveWeightUnknown -> {
                        Triple(
                            "Weight unknown — tracks spend only (excluded from inflation)",
                            palette.accentAmber,
                            Icons.Rounded.Scale
                        )
                    }
                    liveEstimate != null && liveEstimate.isFromHistory && parsedQty > 0.0 -> {
                        val qtyLabel = "${LedgerMath.formatQuantity(parsedQty)} $selectedUnit"
                        val estMoney = LedgerMath.fmtMoney(liveEstimate.estimatedAmount, sym, forceDecimals = true)
                        val msg = if (liveEstimate.unitRate != null && !liveEstimate.unitRateBaseLabel.isNullOrBlank()) {
                            "Est. ~$estMoney for $qtyLabel (${LedgerMath.fmtMoney(liveEstimate.unitRate, sym, forceDecimals = true)}/${liveEstimate.unitRateBaseLabel})"
                        } else if (liveEstimate.perQtyRate != null && !liveEstimate.perQtyUnitLabel.isNullOrBlank()) {
                            "Est. ~$estMoney for $qtyLabel (last ${LedgerMath.fmtMoney(liveEstimate.perQtyRate, sym)}/${liveEstimate.perQtyUnitLabel})"
                        } else {
                            "Est. ~$estMoney for $qtyLabel"
                        }
                        Triple(msg, palette.accentAmber, Icons.AutoMirrored.Rounded.TrendingUp)
                    }
                    effectivePricePending -> {
                        Triple(
                            "Pending bill — settles when khata arrives",
                            palette.accentAmber,
                            Icons.AutoMirrored.Rounded.ReceiptLong
                        )
                    }
                    else -> null
                }
                if (estimateInline != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .testTag("purchase_inline_estimate"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = estimateInline.third,
                            contentDescription = null,
                            tint = estimateInline.second,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = estimateInline.first,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = estimateInline.second
                        )
                    }
                }

                // Framed Price Pending toggle card (available whenever a store is selected)
                AnimatedVisibility(
                    visible = storeId.isNotBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val amberSoft = palette.accentAmber.copy(alpha = if (palette.isDark) 0.16f else 0.12f)
                    val amberBorder = palette.accentAmber.copy(alpha = if (palette.isDark) 0.58f else 0.48f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("toggle_price_pending")
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (effectivePricePending) amberSoft else palette.bgInput)
                            .border(
                                1.dp,
                                if (effectivePricePending) amberBorder else palette.glassBorder,
                                RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                val next = !pricePending
                                pricePending = next
                                if (next) {
                                    isPaid = false
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (effectivePricePending) palette.accentAmber.copy(alpha = 0.22f)
                                        else palette.glassSubCard
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = if (effectivePricePending) palette.accentAmber else palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Price pending",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (effectivePricePending) palette.accentAmber else palette.textPrimary
                                )
                                Text(
                                    text = if (effectivePricePending) {
                                        "Logs delivery now; settles price when khata arrives"
                                    } else {
                                        "Turn on if bill amount isn't known yet"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = effectivePricePending,
                            onCheckedChange = { next ->
                                pricePending = next
                                if (next) {
                                    isPaid = false
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accentAmber,
                                checkedBorderColor = Color.Transparent,
                                uncheckedThumbColor = palette.textSecondary,
                                uncheckedTrackColor = palette.glassSubCard,
                                uncheckedBorderColor = palette.glassBorder
                            )
                        )
                    }
                }

                // Unit & Scale Unit sections separated by a semi-visible dotted line (horizontal swipeable rows)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Unit",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textSecondary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        standardUnitChips.forEach { symText ->
                            val active = symText.equals(selectedUnit, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(if (active) palette.accentMint else palette.bgInput)
                                    .border(1.dp, if (active) palette.accentMint else palette.glassBorder, CircleShape)
                                    .clickable { selectedUnit = symText }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = symText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) palette.onAccent else palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Semi-visible dotted divider separating Units from Scale Units
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("unit_scale_dotted_divider"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                        ) {
                            drawLine(
                                color = palette.textMuted.copy(alpha = 0.42f),
                                start = Offset(0f, size.height / 2f),
                                end = Offset(size.width, size.height / 2f),
                                strokeWidth = 1.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 9f), 0f)
                            )
                        }
                        Text(
                            text = "Scale units",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted.copy(alpha = 0.82f)
                        )
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                        ) {
                            drawLine(
                                color = palette.textMuted.copy(alpha = 0.42f),
                                start = Offset(0f, size.height / 2f),
                                end = Offset(size.width, size.height / 2f),
                                strokeWidth = 1.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 9f), 0f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        scaleUnitChips.forEach { symText ->
                            val active = symText.equals(selectedUnit, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(if (active) palette.accentMint else palette.bgInput)
                                    .border(1.dp, if (active) palette.accentMint else palette.glassBorder, CircleShape)
                                    .clickable { selectedUnit = symText }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = symText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) palette.onAccent else palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(palette.bgInput)
                                .border(1.dp, palette.glassBorder, CircleShape)
                                .clickable { viewModel.openSheet(BasketSheet.UnitForm(returnToPurchase = true)) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", style = MaterialTheme.typography.labelMedium, color = palette.accentMint)
                        }
                    }
                }

                // Net Weight / Volume frame for Scale Units (pack, packet, carton, lot, pouch, etc.)
                AnimatedVisibility(
                    visible = isScaleUnitSelected,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    GlassSubCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Pack weight / volume per $selectedUnit",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OneUiTextField(
                                value = if (effectiveWeightUnknown) "" else netWeightText,
                                onValueChange = {
                                    netWeightText = it
                                    weightTouchedByUser = true
                                },
                                placeholder = if (effectiveWeightUnknown) "Weight unknown" else "e.g. 750",
                                enabled = !effectiveWeightUnknown,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("input_purchase_net_weight")
                            )
                            Box(modifier = Modifier.weight(0.9f)) {
                                OneUiPickerField(
                                    label = null,
                                    pickerTitle = "Net weight / volume unit",
                                    selectedId = netWeightUnit,
                                    selectedLabel = measurementUnitOptions.find { it.id.equals(netWeightUnit, ignoreCase = true) }?.id ?: netWeightUnit,
                                    options = measurementUnitOptions,
                                    onSelect = {
                                        if (!effectiveWeightUnknown) {
                                            netWeightUnit = it
                                            weightTouchedByUser = true
                                        }
                                    },
                                    modifier = Modifier.testTag("picker_net_weight_unit")
                                )
                            }
                        }

                        if (!effectiveWeightUnknown && recentPackWeights.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Recent pack weights",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                recentPackWeights.forEach { (wVal, wUnit) ->
                                    val chipLabel = "${LedgerMath.formatQuantity(wVal)} $wUnit"
                                    val isSelected = netWeightText == LedgerMath.formatQuantity(wVal) &&
                                        netWeightUnit.equals(wUnit, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("recent_pack_chip_${LedgerMath.formatQuantity(wVal)}_$wUnit")
                                            .clip(CircleShape)
                                            .background(if (isSelected) palette.accentMintSoft else palette.bgPill)
                                            .border(
                                                1.dp,
                                                if (isSelected) palette.accentMint else palette.glassBorder,
                                                CircleShape
                                            )
                                            .clickable {
                                                netWeightText = LedgerMath.formatQuantity(wVal)
                                                netWeightUnit = wUnit
                                                weightTouchedByUser = true
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isSelected) palette.accentMint else palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (!unitConsistencyHint.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = unitConsistencyHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentAmber,
                                modifier = Modifier.testTag("unit_consistency_hint")
                            )
                        } else if (!effectiveWeightUnknown && (effectiveNetWeight == null || effectiveNetWeight <= 0.0)) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Enter pack weight/volume or turn on Weight unknown below",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val amberSoft = palette.accentAmber.copy(alpha = if (palette.isDark) 0.16f else 0.12f)
                        val amberBorder = palette.accentAmber.copy(alpha = if (palette.isDark) 0.58f else 0.48f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("toggle_weight_unknown")
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (effectiveWeightUnknown) amberSoft else palette.bgInput)
                                .border(
                                    1.dp,
                                    if (effectiveWeightUnknown) amberBorder else palette.glassBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    weightUnknown = !weightUnknown
                                    weightTouchedByUser = true
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Scale,
                                    contentDescription = null,
                                    tint = if (effectiveWeightUnknown) palette.accentAmber else palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Weight unknown",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (effectiveWeightUnknown) palette.accentAmber else palette.textPrimary
                                    )
                                    Text(
                                        text = "Tracks dues only; skips unit-rate inflation",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = effectiveWeightUnknown,
                                onCheckedChange = {
                                    weightUnknown = it
                                    weightTouchedByUser = true
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accentAmber,
                                    checkedBorderColor = Color.Transparent,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.glassSubCard,
                                    uncheckedBorderColor = palette.glassBorder
                                )
                            )
                        }
                    }
                }

                SheetDatePickerField(
                    label = "Date",
                    isoDate = dateText,
                    onDateSelected = { dateText = it },
                    modifier = Modifier.testTag("input_purchase_date")
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Brought from",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textSecondary
                        )
                        Text(
                            text = when {
                                effectivePricePending -> "Pending bill"
                                effectiveIsPaid -> "Paid"
                                else -> "Unpaid"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                effectivePricePending -> palette.accentAmber
                                effectiveIsPaid -> palette.accentMint
                                else -> palette.accentRed
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OneUiPickerField(
                                label = null,
                                pickerTitle = "Brought from",
                                selectedId = storeId,
                                selectedLabel = data.stores.find { it.id == storeId }?.name ?: "None",
                                options = listOf(OneUiPickerOption("", "None")) + data.stores.map { OneUiPickerOption(it.id, it.name, it.category) },
                                onSelect = { chosen ->
                                    val wasBlank = storeId.isBlank()
                                    storeId = chosen
                                    if (chosen.isBlank()) {
                                        pricePending = false
                                        isPaid = true
                                    } else if (wasBlank && !userToggledPaid) {
                                        isPaid = false
                                    }
                                },
                                modifier = Modifier.testTag("picker_purchase_store")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.bgInput)
                                .border(
                                    width = 1.dp,
                                    color = if (effectiveIsPaid) palette.accentMint.copy(alpha = 0.55f) else palette.glassBorder,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Switch(
                                checked = effectiveIsPaid,
                                enabled = !effectivePricePending,
                                onCheckedChange = { checked ->
                                    if (storeId.isBlank()) {
                                        isPaid = true
                                        viewModel.showToast("Purchases with no store are always Cash Paid")
                                    } else {
                                        userToggledPaid = true
                                        isPaid = checked
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accentMint,
                                    checkedBorderColor = Color.Transparent,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.glassSubCard,
                                    uncheckedBorderColor = palette.glassBorder
                                ),
                                modifier = Modifier.testTag("switch_purchase_paid")
                            )
                        }
                    }
                }

                OneUiPickerField(
                    label = "Category (Optional)",
                    pickerTitle = "Select category",
                    selectedId = categoryId,
                    selectedLabel = data.categories.find { it.id == categoryId }?.name ?: "Select category (optional)",
                    options = listOf(OneUiPickerOption("", "None")) + data.categories.map { OneUiPickerOption(it.id, it.name) },
                    onSelect = { categoryId = it },
                    modifier = Modifier.testTag("picker_purchase_category")
                )
            }

            // Clean framed bottom bar (no blur) lifted well clear of the Android chin / navigation bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(top = 6.dp, bottom = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.glassCard)
                        .border(1.dp, palette.glassBorder, RoundedCornerShape(24.dp))
                        .padding(10.dp)
                ) {
                    if (existing != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OneUiDangerButton(
                                text = "Delete",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("delete_purchase_button"),
                                onClick = { viewModel.deletePurchase(existing.id) }
                            )
                            OneUiPrimaryButton(
                                text = "Update",
                                enabled = canSubmit,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("submit_purchase_button"),
                                onClick = submitAction
                            )
                        }
                    } else {
                        OneUiPrimaryButton(
                            text = "Save",
                            enabled = canSubmit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_purchase_button"),
                            onClick = submitAction
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductFormContent(
    sheet: BasketSheet.ProductForm,
    data: BasketDataSnapshot,
    viewModel: BasketViewModel
) {
    val existing = sheet.existing
    var name by remember(sheet) { mutableStateOf(existing?.name ?: "") }
    var preferredUnit by remember(sheet) { mutableStateOf(existing?.preferredUnit ?: (data.units.firstOrNull()?.symbol ?: "Kg")) }
    var categoryId by remember(sheet) { mutableStateOf(existing?.categoryId ?: "") }
    var brand by remember(sheet) { mutableStateOf(existing?.brand ?: "") }

    val unitOptions = remember(data.units, data.settings.scaleUnits) {
        val base = data.units.map { OneUiPickerOption(it.symbol, "${it.symbol} (${it.name})") }
        val existingSyms = data.units.map { it.symbol.lowercase() }.toSet()
        val extraScale = data.settings.scaleUnits
            .filterNot { it.lowercase() in existingSyms }
            .map { OneUiPickerOption(it, it, "Scale unit") }
        base + extraScale
    }

    OneUiTextField(value = name, onValueChange = { name = it }, label = "Product name", placeholder = "e.g. Mustard oil")
    OneUiPickerField(
        label = "Preferred unit",
        pickerTitle = "Preferred unit",
        selectedId = preferredUnit,
        selectedLabel = unitOptions.find { it.id.equals(preferredUnit, ignoreCase = true) }?.label ?: preferredUnit,
        options = unitOptions,
        onSelect = { preferredUnit = it }
    )
    OneUiPickerField(
        label = "Category (Optional)",
        pickerTitle = "Select category",
        selectedId = categoryId,
        selectedLabel = data.categories.find { it.id == categoryId }?.name ?: "None",
        options = listOf(OneUiPickerOption("", "None")) + data.categories.map { OneUiPickerOption(it.id, it.name) },
        onSelect = { categoryId = it }
    )
    OneUiTextField(value = brand, onValueChange = { brand = it }, label = "Brand (Optional)", placeholder = "Optional")
    OneUiPrimaryButton(
        text = if (existing != null) "Save changes" else "Add product",
        enabled = name.isNotBlank(),
        onClick = { viewModel.saveProduct(existing?.id, name, preferredUnit, categoryId, brand) }
    )
}

@Composable
private fun ProductHoldContent(sheet: BasketSheet.ProductHoldActions, viewModel: BasketViewModel) {
    val prod = viewModel.uiState.value.data.products.find { it.id == sheet.productId } ?: return
    OneUiPrimaryButton(
        text = "Edit product",
        onClick = { viewModel.openSheet(BasketSheet.ProductForm(prod)) }
    )
    if (!sheet.categoryId.isNullOrBlank()) {
        OneUiSecondaryButton(
            text = "Remove from this category",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                viewModel.toggleProductInCategory(prod, sheet.categoryId, assign = false)
                viewModel.closeSheet()
                viewModel.showToast("Removed from category")
            }
        )
    }
    OneUiDangerButton(
        text = "Delete product permanently",
        onClick = { viewModel.deleteProduct(prod.id) }
    )
}

@Composable
private fun CategoryFormContent(sheet: BasketSheet.CategoryForm, viewModel: BasketViewModel) {
    val existing = sheet.existing
    var name by remember(sheet) { mutableStateOf(existing?.name ?: "") }
    var note by remember(sheet) { mutableStateOf(existing?.note ?: "") }
    OneUiTextField(value = name, onValueChange = { name = it }, label = "Category name", placeholder = "e.g. Cooking essentials")
    OneUiTextField(value = note, onValueChange = { note = it }, label = "Description (Optional)", placeholder = "Short note...")
    OneUiPrimaryButton(
        text = if (existing != null) "Save category" else "Create category",
        enabled = name.isNotBlank(),
        onClick = { viewModel.saveCategory(existing?.id, name, note) }
    )
}

@Composable
private fun CategoryHoldContent(sheet: BasketSheet.CategoryHoldActions, viewModel: BasketViewModel) {
    val cat = viewModel.uiState.value.data.categories.find { it.id == sheet.categoryId } ?: return
    OneUiPrimaryButton(
        text = "Edit category",
        onClick = { viewModel.openSheet(BasketSheet.CategoryForm(cat)) }
    )
    OneUiDangerButton(
        text = "Delete category",
        onClick = { viewModel.deleteCategory(cat.id) }
    )
}

@Composable
private fun CategoryAddProductsContent(
    sheet: BasketSheet.CategoryAddProducts,
    data: BasketDataSnapshot,
    viewModel: BasketViewModel
) {
    val palette = BasketThemeTokens.palette
    val cat = data.categories.find { it.id == sheet.categoryId } ?: return
    var quickName by remember { mutableStateOf("") }
    var quickUnit by remember { mutableStateOf(data.units.firstOrNull()?.symbol ?: "Kg") }

    Text(
        text = "Create new product directly in ${cat.name}",
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
        color = palette.textSecondary
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OneUiTextField(
            value = quickName,
            onValueChange = { quickName = it },
            placeholder = "New product name",
            modifier = Modifier.weight(1.3f)
        )
        Box(modifier = Modifier.weight(0.75f)) {
            OneUiPickerField(
                label = null,
                pickerTitle = "Select unit",
                selectedId = quickUnit,
                selectedLabel = quickUnit,
                options = data.units.map { OneUiPickerOption(it.symbol, it.symbol, it.name) },
                onSelect = { quickUnit = it }
            )
        }
        OneUiIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = "Add product",
            tint = palette.onAccent,
            containerColor = palette.accentMint,
            size = 48.dp,
            onClick = {
                if (quickName.isNotBlank()) {
                    viewModel.quickCreateProductInCategory(quickName, quickUnit, cat.id)
                    quickName = ""
                }
            }
        )
    }

    if (data.products.isNotEmpty()) {
        Text(
            text = "Or select from your products",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textSecondary
        )
        GlassSubCard(modifier = Modifier.fillMaxWidth()) {
            data.products.forEachIndexed { idx, p ->
                val checked = p.categoryId == cat.id
                GlassListRow(
                    showDivider = idx < data.products.lastIndex,
                    onClick = { viewModel.toggleProductInCategory(p, cat.id, !checked) }
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Text("Unit: ${p.preferredUnit}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { viewModel.toggleProductInCategory(p, cat.id, it) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = palette.accentMint,
                            checkmarkColor = palette.onAccent
                        )
                    )
                }
            }
        }
    }

    OneUiPrimaryButton(text = "Done", onClick = { viewModel.closeSheet() })
}

@Composable
private fun StoreFormContent(
    sheet: BasketSheet.StoreForm,
    data: BasketDataSnapshot,
    viewModel: BasketViewModel
) {
    val palette = BasketThemeTokens.palette
    val existing = sheet.existing
    val categories = remember(data.settings.allStoreCategories, existing?.category) {
        (data.settings.allStoreCategories + listOfNotNull(existing?.category?.takeIf { it.isNotBlank() }))
            .distinctBy { it.lowercase() }
    }
    var name by remember(sheet) { mutableStateOf(existing?.name ?: "") }
    var category by remember(sheet) { mutableStateOf(existing?.category ?: (categories.firstOrNull() ?: "Supermarket")) }
    var note by remember(sheet) { mutableStateOf(existing?.note ?: "") }
    var addingCategory by remember(sheet) { mutableStateOf(false) }
    var newCategoryInput by remember(sheet) { mutableStateOf("") }

    OneUiTextField(value = name, onValueChange = { name = it }, label = "Store name", placeholder = "e.g. Reliance Smart, Local Kirana")

    OneUiPickerField(
        label = "Store category",
        pickerTitle = "Store category",
        selectedId = category,
        selectedLabel = category,
        options = categories.map { OneUiPickerOption(it, it) },
        onSelect = { category = it },
        onAddNewClick = { addingCategory = !addingCategory },
        addNewContentDescription = "Add store category",
        modifier = Modifier.testTag("picker_store_category")
    )

    AnimatedVisibility(
        visible = addingCategory,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        GlassSubCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "New store category",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OneUiTextField(
                    value = newCategoryInput,
                    onValueChange = { newCategoryInput = it },
                    placeholder = "e.g. Pharmacy, Fruits & Veg",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_new_store_category")
                )
                OneUiIconButton(
                    icon = Icons.Rounded.Check,
                    contentDescription = "Save store category",
                    tint = palette.onAccent,
                    containerColor = palette.accentMint,
                    size = 48.dp,
                    modifier = Modifier.testTag("save_new_store_category"),
                    onClick = {
                        val trimmed = newCategoryInput.trim()
                        if (trimmed.isNotBlank()) {
                            viewModel.addStoreCategory(trimmed)
                            category = trimmed
                            newCategoryInput = ""
                            addingCategory = false
                        }
                    }
                )
            }
        }
    }

    OneUiTextField(value = note, onValueChange = { note = it }, label = "Note (Optional)", placeholder = "Add a note about this store...", singleLine = false, minLines = 3)
    OneUiPrimaryButton(
        text = if (existing != null) "Save changes" else "Save store",
        enabled = name.isNotBlank(),
        onClick = { viewModel.saveStore(existing?.id, name, category, note, sheet.returnToPurchase) }
    )
}

@Composable
private fun StoreHoldContent(sheet: BasketSheet.StoreHoldActions, viewModel: BasketViewModel) {
    val st = viewModel.uiState.value.data.stores.find { it.id == sheet.storeId } ?: return
    OneUiPrimaryButton(text = "Edit store", onClick = { viewModel.openSheet(BasketSheet.StoreForm(st)) })
    OneUiDangerButton(text = "Delete store", onClick = { viewModel.deleteStore(st.id) })
}

@Composable
private fun PaymentFormContent(
    sheet: BasketSheet.PaymentForm,
    data: BasketDataSnapshot,
    viewModel: BasketViewModel
) {
    val existing = sheet.existing
    val sym = data.settings.currencySymbol
    var date by remember(sheet) { mutableStateOf(existing?.date ?: LedgerMath.todayIso()) }
    var amount by remember(sheet) { mutableStateOf(existing?.amount?.let { LedgerMath.formatQuantity(it) } ?: "") }

    SheetDatePickerField(
        label = "Payment date",
        isoDate = date,
        onDateSelected = { date = it }
    )
    OneUiTextField(
        value = amount,
        onValueChange = { amount = it },
        label = "Amount ($sym)",
        placeholder = "0.00",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
    OneUiPrimaryButton(
        text = if (existing != null) "Update payment" else "Save payment",
        enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0,
        onClick = { viewModel.savePayment(existing?.id, sheet.storeId, date, amount.toDoubleOrNull() ?: 0.0) }
    )
}

@Composable
private fun ShoppingPlanFormContent(data: BasketDataSnapshot, viewModel: BasketViewModel) {
    val palette = BasketThemeTokens.palette
    val sym = data.settings.currencySymbol
    var productName by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf(data.units.firstOrNull()?.symbol ?: "Kg") }
    var month by remember { mutableStateOf(LedgerMath.nextMonthKey()) }
    var note by remember { mutableStateOf("") }

    val est = LedgerMath.estimatePlanItemCost(
        productName = productName,
        quantity = quantityText.toDoubleOrNull() ?: 0.0,
        unitSymbol = unit,
        purchases = data.purchases,
        units = data.units
    )

    val suggestions = remember(productName, data.products) {
        val q = productName.trim().lowercase()
        if (q.isBlank()) data.products.take(6)
        else data.products.filter { it.name.lowercase().contains(q) && !it.name.equals(q, ignoreCase = true) }.take(5)
    }

    OneUiTextField(
        value = productName,
        onValueChange = { productName = it },
        label = "Product name",
        placeholder = "Enter product name",
        modifier = Modifier.testTag("input_plan_product")
    )

    if (suggestions.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { prod ->
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.bgPill)
                        .border(1.dp, palette.glassBorder, CircleShape)
                        .clickable {
                            productName = prod.name
                            if (prod.preferredUnit.isNotBlank()) unit = prod.preferredUnit
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(prod.name, style = MaterialTheme.typography.labelMedium, color = palette.accentMint)
                }
            }
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OneUiTextField(
            value = quantityText,
            onValueChange = { quantityText = it },
            label = "Quantity",
            placeholder = "1",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f)
        )
        Box(modifier = Modifier.weight(1f)) {
            OneUiPickerField(
                label = "Unit",
                pickerTitle = "Select unit",
                selectedId = unit,
                selectedLabel = unit,
                options = data.units.map { OneUiPickerOption(it.symbol, it.symbol, it.name) },
                onSelect = { unit = it }
            )
        }
    }

    GlassSubCard(modifier = Modifier.fillMaxWidth()) {
        Text("Estimated price (auto-calculated, read-only)", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(LedgerMath.fmtMoney(est, sym), style = MaterialTheme.typography.headlineMedium, color = palette.accentMint)
        Text("Derived from your latest recorded unit price", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
    }

    OneUiTextField(value = month, onValueChange = { month = it }, label = "Shopping month (YYYY-MM)", placeholder = LedgerMath.nextMonthKey())
    OneUiTextField(value = note, onValueChange = { note = it }, label = "Note (Optional)", placeholder = "Add a note...")

    OneUiPrimaryButton(
        text = "Save to shopping plan",
        enabled = productName.isNotBlank(),
        modifier = Modifier.testTag("submit_plan_button"),
        onClick = {
            viewModel.addShoppingPlanItem(
                productName = productName,
                quantity = quantityText.toDoubleOrNull() ?: 1.0,
                unit = unit,
                month = month,
                note = note
            )
        }
    )
}

@Composable
private fun NoteFormContent(sheet: BasketSheet.NoteForm, viewModel: BasketViewModel) {
    val existing = sheet.existing
    var title by remember(sheet) { mutableStateOf(existing?.title ?: "") }
    var body by remember(sheet) { mutableStateOf(existing?.body ?: "") }

    OneUiTextField(value = title, onValueChange = { title = it }, label = "Title", placeholder = "e.g. Monthly grocery list")
    OneUiTextField(value = body, onValueChange = { body = it }, label = "Note", placeholder = "Write your note...", singleLine = false, minLines = 4)
    OneUiPrimaryButton(
        text = "Save note",
        enabled = title.isNotBlank(),
        onClick = { viewModel.saveNote(existing?.id, title, body) }
    )
    if (existing != null) {
        OneUiDangerButton(text = "Delete note", onClick = { viewModel.deleteNote(existing.id) })
    }
}

@Composable
private fun BudgetFormContent(
    sheet: BasketSheet.BudgetForm,
    data: BasketDataSnapshot,
    viewModel: BasketViewModel
) {
    val existing = sheet.existing
    val sym = data.settings.currencySymbol
    var name by remember(sheet) { mutableStateOf(existing?.name ?: "") }
    var amount by remember(sheet) { mutableStateOf(existing?.amount?.let { LedgerMath.formatQuantity(it) } ?: "") }
    var categoryId by remember(sheet) { mutableStateOf(existing?.categoryId ?: "") }
    var period by remember(sheet) { mutableStateOf(existing?.period ?: "Monthly") }

    OneUiTextField(value = name, onValueChange = { name = it }, label = "Budget name", placeholder = "e.g. Monthly Grocery")
    OneUiTextField(
        value = amount,
        onValueChange = { amount = it },
        label = "Budget amount ($sym)",
        placeholder = "8000",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
    OneUiPickerField(
        label = "Category scope",
        pickerTitle = "Category scope",
        selectedId = categoryId,
        selectedLabel = data.categories.find { it.id == categoryId }?.name ?: "All household purchases",
        options = listOf(OneUiPickerOption("", "All household purchases")) + data.categories.map { OneUiPickerOption(it.id, it.name) },
        onSelect = { categoryId = it }
    )
    OneUiPickerField(
        label = "Budget period",
        pickerTitle = "Budget period",
        selectedId = period,
        selectedLabel = period,
        options = listOf(OneUiPickerOption("Monthly", "Monthly"), OneUiPickerOption("Weekly", "Weekly")),
        onSelect = { period = it }
    )
    OneUiPrimaryButton(
        text = "Save Budget",
        enabled = name.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
        onClick = { viewModel.saveBudget(existing?.id, name, amount.toDoubleOrNull() ?: 0.0, period, categoryId) }
    )
    if (existing != null) {
        OneUiDangerButton(text = "Delete Budget", onClick = { viewModel.deleteBudget(existing.id) })
    }
}

@Composable
private fun PriceWatchFormContent(data: BasketDataSnapshot, viewModel: BasketViewModel) {
    val palette = BasketThemeTokens.palette
    if (data.products.isEmpty()) {
        Text("No registered products yet", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Text("Add a product or log a purchase first.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        OneUiPrimaryButton(text = "Add product", onClick = { viewModel.openSheet(BasketSheet.ProductForm()) })
        return
    }
    var productId by remember { mutableStateOf(data.products.first().id) }
    var storeId by remember { mutableStateOf("") }

    OneUiPickerField(
        label = "Select product",
        pickerTitle = "Select product",
        selectedId = productId,
        selectedLabel = data.products.find { it.id == productId }?.name ?: "",
        options = data.products.map { OneUiPickerOption(it.id, it.name) },
        onSelect = { productId = it }
    )
    OneUiPickerField(
        label = "Store (Optional)",
        pickerTitle = "Select store",
        selectedId = storeId,
        selectedLabel = data.stores.find { it.id == storeId }?.name ?: "Any store",
        options = listOf(OneUiPickerOption("", "Any store")) + data.stores.map { OneUiPickerOption(it.id, it.name) },
        onSelect = { storeId = it }
    )
    OneUiPrimaryButton(
        text = "Add to Price Watch",
        onClick = { viewModel.addPriceWatch(productId, storeId) }
    )
}

@Composable
private fun ReminderFormContent(sheet: BasketSheet.ReminderForm, viewModel: BasketViewModel) {
    val existing = sheet.existing
    var title by remember(sheet) { mutableStateOf(existing?.title ?: "") }
    var date by remember(sheet) { mutableStateOf(existing?.date ?: LedgerMath.todayIso()) }
    var time by remember(sheet) { mutableStateOf(existing?.time ?: "09:00") }
    var note by remember(sheet) { mutableStateOf(existing?.note ?: "") }

    OneUiTextField(value = title, onValueChange = { title = it }, label = "Reminder title", placeholder = "e.g. Buy groceries")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
        SheetDatePickerField(
            label = "Date",
            isoDate = date,
            onDateSelected = { date = it },
            modifier = Modifier.weight(1.25f)
        )
        OneUiTextField(value = time, onValueChange = { time = it }, label = "Time", placeholder = "09:00", modifier = Modifier.weight(0.75f))
    }
    OneUiTextField(value = note, onValueChange = { note = it }, label = "Note (Optional)", placeholder = "Add a note...")
    OneUiPrimaryButton(
        text = "Save Reminder",
        enabled = title.isNotBlank(),
        onClick = { viewModel.saveReminder(existing?.id, title, date, time, note) }
    )
}

@Composable
private fun UnitFormContent(sheet: BasketSheet.UnitForm, viewModel: BasketViewModel) {
    val existing = sheet.existing
    var symbol by remember(sheet) { mutableStateOf(existing?.symbol ?: "") }
    var name by remember(sheet) { mutableStateOf(existing?.name ?: "") }
    var baseLabel by remember(sheet) { mutableStateOf(existing?.baseLabel ?: "") }
    var factorText by remember(sheet) { mutableStateOf(existing?.factorToBase?.toString() ?: "1") }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OneUiTextField(value = symbol, onValueChange = { symbol = it }, label = "Symbol", placeholder = "e.g. tray", modifier = Modifier.weight(1f))
        OneUiTextField(value = name, onValueChange = { name = it }, label = "Full name", placeholder = "e.g. Egg Tray", modifier = Modifier.weight(1f))
    }
    OneUiTextField(value = baseLabel, onValueChange = { baseLabel = it }, label = "Normalized price label", placeholder = "e.g. 1 tray or 100 g")
    OneUiTextField(
        value = factorText,
        onValueChange = { factorText = it },
        label = "Factor to base (1 standard, 0.01 for g/ml per 100)",
        placeholder = "1",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
    OneUiPrimaryButton(
        text = if (existing != null) "Save unit" else "Add unit",
        enabled = symbol.isNotBlank() && name.isNotBlank(),
        onClick = {
            viewModel.saveUnit(
                id = existing?.id,
                symbol = symbol,
                name = name,
                baseLabel = baseLabel,
                factorToBase = factorText.toDoubleOrNull() ?: 1.0,
                returnToPurchase = sheet.returnToPurchase
            )
        }
    )
}

@Composable
private fun ExportOptionsContent(onExportJson: () -> Unit, onExportCsv: () -> Unit) {
    val palette = BasketThemeTokens.palette
    GlassSubCard(modifier = Modifier.fillMaxWidth(), onClick = onExportJson) {
        Text("Full JSON Backup (.json)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            "Exports all purchases, products, categories, stores, payments, plans, notes, budgets, and units.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
    }
    GlassSubCard(modifier = Modifier.fillMaxWidth(), onClick = onExportCsv) {
        Text("Purchases Spreadsheet (.csv)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            "Exports your itemized household purchase ledger for Excel or Google Sheets.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
    }
}

@Composable
private fun ClearDataContent(viewModel: BasketViewModel) {
    val palette = BasketThemeTokens.palette
    Text(
        text = "This will permanently delete all recorded purchases, products, categories, stores, payment records, shopping plans, notes, budgets, and reminders, returning Basket to a clean slate.",
        style = MaterialTheme.typography.bodySmall,
        color = palette.textSecondary
    )
    Spacer(modifier = Modifier.height(6.dp))
    OneUiDangerButton(
        text = "Confirm & Clear All Data",
        onClick = { viewModel.clearAllData() }
    )
}

private fun isoDateToUtcMillis(iso: String): Long {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return runCatching { fmt.parse(iso.trim())?.time }.getOrNull()
        ?: runCatching { fmt.parse(LedgerMath.todayIso())?.time }.getOrNull()
        ?: System.currentTimeMillis()
}

private fun utcMillisToIsoDate(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(Date(millis))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetDatePickerField(
    label: String,
    isoDate: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = BasketThemeTokens.palette
    var showCalendar by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textSecondary,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.bgInput)
                .border(1.dp, palette.glassBorder, RoundedCornerShape(18.dp))
                .clickable { showCalendar = true }
                .padding(horizontal = 15.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Choose date",
                    tint = palette.accentMint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = LedgerMath.formatShortDate(isoDate.ifBlank { LedgerMath.todayIso() }),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary
                )
            }
            Text(
                text = "Change",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accentMint
            )
        }
    }

    if (showCalendar) {
        val initialMillis = remember(isoDate) { isoDateToUtcMillis(isoDate) }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        val pickerColors = DatePickerDefaults.colors(
            containerColor = palette.glassSheet,
            titleContentColor = palette.textSecondary,
            headlineContentColor = palette.textPrimary,
            weekdayContentColor = palette.textSecondary,
            subheadContentColor = palette.textPrimary,
            navigationContentColor = palette.textPrimary,
            yearContentColor = palette.textPrimary,
            currentYearContentColor = palette.accentMint,
            selectedYearContentColor = palette.onAccent,
            selectedYearContainerColor = palette.accentMint,
            dayContentColor = palette.textPrimary,
            disabledDayContentColor = palette.textMuted,
            selectedDayContentColor = palette.onAccent,
            selectedDayContainerColor = palette.accentMint,
            todayContentColor = palette.accentMint,
            todayDateBorderColor = palette.accentMint,
            dividerColor = palette.glassBorder
        )

        DatePickerDialog(
            onDismissRequest = { showCalendar = false },
            shape = RoundedCornerShape(28.dp),
            colors = pickerColors,
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(utcMillisToIsoDate(millis))
                        }
                        showCalendar = false
                    }
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accentMint
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalendar = false }) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary
                    )
                }
            }
        ) {
            DatePicker(
                state = pickerState,
                colors = pickerColors,
                showModeToggle = true
            )
        }
    }
}

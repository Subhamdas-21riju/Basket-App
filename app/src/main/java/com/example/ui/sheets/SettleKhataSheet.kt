package com.example.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BasketDataSnapshot
import com.example.data.model.PurchaseEntity
import com.example.domain.LedgerMath
import com.example.ui.components.BadgeTone
import com.example.ui.components.GlassSubCard
import com.example.ui.components.OneUiBadge
import com.example.ui.components.OneUiEmptyState
import com.example.ui.components.OneUiIconButton
import com.example.ui.components.OneUiPickerField
import com.example.ui.components.OneUiPickerOption
import com.example.ui.components.OneUiPrimaryButton
import com.example.ui.components.OneUiRollingText
import com.example.ui.components.OneUiTextField
import com.example.ui.theme.BasketThemeTokens
import com.example.viewmodel.BasketSheet
import com.example.viewmodel.BasketViewModel
import com.example.viewmodel.PendingBillSettlement
import kotlin.math.abs

private data class SettleDraftState(
    val amountText: String = "",
    val packWeightText: String = "",
    val packUnit: String = "g",
    val weightUnknown: Boolean = false,
    val editingWeight: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettleKhataModalSheet(
    sheet: BasketSheet.SettleKhata,
    data: BasketDataSnapshot,
    viewModel: BasketViewModel
) {
    val palette = BasketThemeTokens.palette
    val sym = data.settings.currencySymbol
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val storeMap = remember(data.stores) { data.stores.associateBy { it.id } }

    val pendingItems = remember(data.purchases, sheet.storeIdFilter, sheet.monthKeyFilter) {
        data.purchases
            .filter { p ->
                p.isAwaitingPrice &&
                    (sheet.storeIdFilter.isBlank() || p.storeId == sheet.storeIdFilter) &&
                    (sheet.monthKeyFilter.isBlank() || p.date.startsWith(sheet.monthKeyFilter))
            }
            .sortedWith(compareBy<PurchaseEntity> { it.date }.thenBy { it.createdAt })
    }

    val measurementUnitOptions = remember(data.units, data.settings.scaleUnits) {
        val scaleLower = data.settings.scaleUnits.map { it.lowercase() }.toSet()
        val nonScale = data.units.filterNot { it.symbol.lowercase() in scaleLower }
        val base = nonScale.ifEmpty { data.units }
        base.map { OneUiPickerOption(it.symbol, "${it.symbol} (${it.name})") }
    }

    val drafts = remember(sheet, pendingItems.map { it.id }) {
        mutableStateMapOf<String, SettleDraftState>().apply {
            pendingItems.forEach { p ->
                val defaultUnit = p.effectivePackUnit.ifBlank {
                    measurementUnitOptions.find { it.id.equals("g", ignoreCase = true) }?.id
                        ?: measurementUnitOptions.firstOrNull()?.id
                        ?: "g"
                }
                put(
                    p.id,
                    SettleDraftState(
                        amountText = "",
                        packWeightText = p.effectivePackWeight?.let { LedgerMath.formatQuantity(it) } ?: "",
                        packUnit = defaultUnit,
                        weightUnknown = !p.hasExactWeight,
                        editingWeight = false
                    )
                )
            }
        }
    }

    val enteredTotal = pendingItems.sumOf { p ->
        drafts[p.id]?.amountText?.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
    }
    val enteredCount = pendingItems.count { p ->
        (drafts[p.id]?.amountText?.toDoubleOrNull() ?: 0.0) > 0.0
    }

    val subtitleText = buildString {
        if (sheet.storeIdFilter.isNotBlank()) {
            append(storeMap[sheet.storeIdFilter]?.name ?: "Store")
        } else {
            append("All stores")
        }
        if (sheet.monthKeyFilter.isNotBlank()) {
            append(" · ${LedgerMath.formatMonthYear(sheet.monthKeyFilter)}")
        }
    }

    val groupedByStore = remember(pendingItems, storeMap) {
        pendingItems.groupBy { it.storeId }
    }
    val showStoreGroupHeaders = sheet.storeIdFilter.isBlank() && groupedByStore.size >= 1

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
                .testTag("settle_khata_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settle Khata",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                OneUiIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close Settle Khata",
                    size = 38.dp,
                    onClick = { viewModel.closeSheet() },
                    modifier = Modifier.testTag("settle_khata_close")
                )
            }

            if (pendingItems.isEmpty()) {
                Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    OneUiEmptyState(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "No bills awaiting settlement",
                        subtitle = "All pending delivery entries in this view have been priced."
                    )
                }
            } else {
                // Scrollable items list
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    groupedByStore.forEach { (storeId, items) ->
                        if (showStoreGroupHeaders) {
                            val storeName = storeMap[storeId]?.name ?: "Store"
                            Text(
                                text = "$storeName (${items.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.accentMint,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }

                        items.forEach { p ->
                            val draft = drafts[p.id] ?: SettleDraftState()
                            val enteredAmt = draft.amountText.toDoubleOrNull() ?: 0.0
                            val draftWeight = if (draft.weightUnknown) null else draft.packWeightText.toDoubleOrNull()?.takeIf { it > 0.0 }
                            val effectivePurchase = p.copy(
                                packWeight = draftWeight,
                                packUnit = if (draftWeight != null) draft.packUnit else null,
                                netWeightValue = draftWeight,
                                netWeightUnit = if (draftWeight != null) draft.packUnit else "",
                                baseQty = draftWeight?.let { p.quantity * it },
                                weightConfidence = if (draft.weightUnknown) {
                                    PurchaseEntity.WEIGHT_CONFIDENCE_UNKNOWN
                                } else {
                                    PurchaseEntity.WEIGHT_CONFIDENCE_EXACT
                                }
                            )
                            val preview = LedgerMath.computeSettlePreview(
                                purchase = effectivePurchase,
                                enteredAmount = enteredAmt,
                                packWeight = draftWeight,
                                packUnit = draft.packUnit,
                                weightUnknown = draft.weightUnknown,
                                purchases = data.purchases,
                                units = data.units
                            )

                            GlassSubCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settle_row_${p.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = p.productName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${LedgerMath.formatPurchaseQuantity(effectivePurchase)} · ${LedgerMath.formatShortDate(p.date)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OneUiBadge(text = "Pending", tone = BadgeTone.AMBER)
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Compact weight edit & Weight unknown controls
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .background(if (draft.editingWeight) palette.accentMintSoft else palette.bgInput)
                                            .border(
                                                1.dp,
                                                if (draft.editingWeight) palette.accentMint else palette.glassBorder,
                                                CircleShape
                                            )
                                            .clickable {
                                                drafts[p.id] = draft.copy(editingWeight = !draft.editingWeight)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit pack weight",
                                            tint = if (draft.editingWeight) palette.accentMint else palette.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (draft.editingWeight) "Done weight" else "Edit weight",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (draft.editingWeight) palette.accentMint else palette.textSecondary
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("settle_weight_unknown_${p.id}")
                                            .clip(CircleShape)
                                            .background(
                                                if (draft.weightUnknown) {
                                                    palette.accentAmber.copy(alpha = if (palette.isDark) 0.22f else 0.16f)
                                                } else palette.bgInput
                                            )
                                            .border(
                                                1.dp,
                                                if (draft.weightUnknown) palette.accentAmber else palette.glassBorder,
                                                CircleShape
                                            )
                                            .clickable {
                                                drafts[p.id] = draft.copy(weightUnknown = !draft.weightUnknown)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (draft.weightUnknown) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = palette.accentAmber,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = "Weight unknown",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (draft.weightUnknown) palette.accentAmber else palette.textSecondary
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = draft.editingWeight && !draft.weightUnknown,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OneUiTextField(
                                            value = draft.packWeightText,
                                            onValueChange = { drafts[p.id] = draft.copy(packWeightText = it) },
                                            placeholder = "Weight",
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Box(modifier = Modifier.weight(1f)) {
                                            OneUiPickerField(
                                                label = null,
                                                pickerTitle = "Pack unit",
                                                selectedId = draft.packUnit,
                                                selectedLabel = draft.packUnit,
                                                options = measurementUnitOptions,
                                                onSelect = { drafts[p.id] = draft.copy(packUnit = it) }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OneUiTextField(
                                    value = draft.amountText,
                                    onValueChange = { drafts[p.id] = draft.copy(amountText = it) },
                                    label = "Amount ($sym)",
                                    placeholder = "Enter bill amount",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.testTag("settle_amount_input_${p.id}")
                                )

                                if (enteredAmt > 0.0) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (draft.weightUnknown) {
                                        Text(
                                            text = "Weight unknown — spending & due will update, excluded from inflation",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accentAmber
                                        )
                                    } else {
                                        val rateLine = buildString {
                                            append("${LedgerMath.fmtMoney(preview.primaryUnitPrice, sym, forceDecimals = true)}/${preview.primaryBaseLabel}")
                                            if (preview.perPackPrice != null && !preview.perPackLabel.isNullOrBlank()) {
                                                append(" · ${LedgerMath.fmtMoney(preview.perPackPrice, sym)}/${preview.perPackLabel}")
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rateLine,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            val delta = preview.deltaVsLastExact
                                            when {
                                                delta == null || !preview.hasBaseline -> {
                                                    Text(
                                                        text = "No prior rate",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                                abs(delta) < 0.01 -> {
                                                    Text(
                                                        text = "Unchanged",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.textSecondary
                                                    )
                                                }
                                                delta > 0.0 -> {
                                                    Text(
                                                        text = "${LedgerMath.fmtDelta(delta, sym, forceDecimals = true)}/${preview.deltaBaseLabel}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.accentRed
                                                    )
                                                }
                                                else -> {
                                                    Text(
                                                        text = "${LedgerMath.fmtDelta(delta, sym, forceDecimals = true)}/${preview.deltaBaseLabel}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.accentMint
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Sticky Bottom Footer
                HorizontalDivider(color = palette.glassBorder, thickness = 1.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.glassSheet)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Entered Total",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Text(
                                text = "$enteredCount of ${pendingItems.size} entered",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                        OneUiRollingText(
                            text = LedgerMath.fmtMoney(enteredTotal, sym, forceDecimals = true),
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                            color = palette.accentMint,
                            modifier = Modifier.testTag("settle_entered_total")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OneUiPrimaryButton(
                        text = if (enteredCount > 0) "Save Entered Bills ($enteredCount)" else "Save Entered Bills",
                        enabled = enteredCount > 0,
                        modifier = Modifier.testTag("save_entered_bills_button"),
                        onClick = {
                            val settlements = pendingItems.mapNotNull { p ->
                                val draft = drafts[p.id] ?: return@mapNotNull null
                                val amt = draft.amountText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return@mapNotNull null
                                val pw = if (draft.weightUnknown) null else draft.packWeightText.toDoubleOrNull()?.takeIf { it > 0.0 }
                                PendingBillSettlement(
                                    purchase = p,
                                    enteredAmount = amt,
                                    packWeight = pw,
                                    packUnit = if (pw != null) draft.packUnit else "",
                                    weightUnknown = draft.weightUnknown
                                )
                            }
                            viewModel.settlePendingBills(settlements)
                        }
                    )
                }
            }
        }
    }
}

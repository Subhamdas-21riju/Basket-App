package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BasketDataSnapshot
import com.example.data.model.PurchaseEntity
import com.example.domain.LedgerMath
import com.example.ui.components.BadgeTone
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassListRow
import com.example.ui.components.OneUiBadge
import com.example.ui.components.OneUiEmptyState
import com.example.ui.components.OneUiHeader
import com.example.ui.components.OneUiPrimaryButton
import com.example.ui.components.OneUiSectionHeader
import com.example.ui.components.OneUiSubScreenNav
import com.example.ui.theme.BasketThemeTokens

@Composable
fun AwaitingBillsScreen(
    data: BasketDataSnapshot,
    onBack: () -> Unit,
    onOpenSettleKhata: (storeIdFilter: String, monthKeyFilter: String) -> Unit,
    onEditPurchase: (PurchaseEntity) -> Unit
) {
    val palette = BasketThemeTokens.palette
    val storeMap = remember(data.stores) { data.stores.associateBy { it.id } }

    val pendingItems = remember(data.purchases) {
        data.purchases
            .filter { it.isAwaitingPrice }
            .sortedWith(compareByDescending<PurchaseEntity> { it.date }.thenByDescending { it.createdAt })
    }
    val groupedByStore = remember(pendingItems) {
        pendingItems.groupBy { it.storeId }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("awaiting_bills_screen")
    ) {
        OneUiSubScreenNav(onBack = onBack)
        OneUiHeader(
            title = "Awaiting Bills",
            subtitle = "Delivery-day logs waiting for final kirana khata pricing"
        )

        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "UNBILLED DELIVERIES",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textSecondary
                )
                OneUiBadge(
                    text = if (pendingItems.isEmpty()) "All settled" else "${pendingItems.size} pending",
                    tone = if (pendingItems.isEmpty()) BadgeTone.MINT else BadgeTone.AMBER
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${pendingItems.size}",
                style = MaterialTheme.typography.displayMedium,
                color = if (pendingItems.isEmpty()) palette.textPrimary else palette.accentAmber
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (pendingItems.isEmpty()) {
                    "All store deliveries currently have final bill prices recorded."
                } else {
                    "Excluded from spending, store dues, budgets & price charts until settled."
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
            if (pendingItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                OneUiPrimaryButton(
                    text = "Settle Khata (${pendingItems.size})",
                    icon = Icons.Rounded.ReceiptLong,
                    onClick = { onOpenSettleKhata("", "") },
                    modifier = Modifier.testTag("awaiting_bills_settle_all")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (pendingItems.isEmpty()) {
            GlassCard {
                OneUiEmptyState(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No awaiting bills",
                    subtitle = "When unpacking deliveries with a store selected, toggle Price pending to log pack weights now and fill in prices later."
                )
            }
        } else {
            groupedByStore.forEach { (storeId, items) ->
                val storeName = storeMap[storeId]?.name ?: "Store"
                OneUiSectionHeader(
                    title = "$storeName (${items.size})",
                    trailingText = "Settle store →",
                    onTrailingClick = { onOpenSettleKhata(storeId, "") }
                )
                GlassCard {
                    items.forEachIndexed { idx, p ->
                        val meta = buildString {
                            append(LedgerMath.formatPurchaseQuantity(p))
                            append(" · ")
                            append(LedgerMath.formatShortDate(p.date))
                            if (!p.hasExactWeight) append(" · Weight unknown")
                        }
                        GlassListRow(
                            showDivider = idx < items.lastIndex,
                            onClick = { onEditPurchase(p) }
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.productName,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OneUiBadge(text = "Pending", tone = BadgeTone.AMBER)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

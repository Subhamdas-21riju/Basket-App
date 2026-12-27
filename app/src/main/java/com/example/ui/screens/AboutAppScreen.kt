package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.BasketDataSnapshot
import com.example.ui.components.BadgeTone
import com.example.ui.components.GlassCard
import com.example.ui.components.OneUiBadge
import com.example.ui.components.OneUiHeader
import com.example.ui.components.OneUiSecondaryButton
import com.example.ui.components.OneUiSectionHeader
import com.example.ui.components.OneUiSubScreenNav
import com.example.ui.theme.BasketThemeTokens

private const val DEVELOPER_NAME = "Subham Das"
private const val DEVELOPER_GITHUB_URL = "https://github.com/Subhamdas-21riju"
private const val DEVELOPER_GITHUB_DISPLAY = "github.com/Subhamdas-21riju"

private enum class AboutSectionTab(val label: String) {
    FEATURES("All Features"),
    MANUAL("User Manual")
}

private data class FeatureGuideItem(
    val icon: ImageVector,
    val title: String,
    val description: String
)

private data class ManualStepItem(
    val stepNumber: String,
    val title: String,
    val details: String
)

@Composable
fun AboutAppScreen(
    data: BasketDataSnapshot,
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSaveGithubProfile: (String) -> Unit
) {
    val palette = BasketThemeTokens.palette
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(AboutSectionTab.FEATURES) }

    val openDeveloperGithub = {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(DEVELOPER_GITHUB_URL)))
        }
        Unit
    }

    val features = remember {
        listOf(
            FeatureGuideItem(
                Icons.AutoMirrored.Rounded.ReceiptLong,
                "Two-Stage Kirana Khata (Awaiting Bill) — v 2.0",
                "Log product pack weights on delivery day with 'Price pending' ON (whenever a store is selected) and settle exact prices weeks later when your physical khata returns. Pending entries show an amber Pending badge and stay strictly excluded from spending, dues, budgets, and price charts until settled. Tap the 'X items awaiting bill' banner in Months, Stores, or Menu → Awaiting Bills to open the Settle Khata sheet with live unit-rate previews, shrinkflation delta alerts, and a sticky Entered Total cross-check footer."
            ),
            FeatureGuideItem(
                Icons.Rounded.ShoppingBasket,
                "Full-Screen Add Purchase & Paid/Unpaid Toggle",
                "Opens Add and Edit Purchase in a spacious full-screen view. Includes an ON/OFF Paid/Unpaid switch right next to the 'Brought from' store selector (ON records the store payment automatically as Paid; OFF logs it as Unpaid in store dues). Leaving 'Brought from' unselected counts the purchase as Cash Paid with zero due and requires an immediate amount."
            ),
            FeatureGuideItem(
                Icons.Rounded.Straighten,
                "Scale Units, Recent Weight Quick-Chips & Weight Unknown",
                "Create custom scale/container units (pack, carton, lot, etc.) under Settings → Customization → Scale Unit. Picking a scale unit reveals pack-weight inputs plus up to 3 tappable recent pack-weight quick-chips from past purchases, an inline unit-consistency hint if the base unit family differs, and an optional 'Weight unknown' toggle when a label is missing (tracks rupees in spending/dues while excluding from inflation math). Unit rates normalize g to kg (displaying per 100 g below 1000 g) and ml to L everywhere."
            ),
            FeatureGuideItem(
                Icons.Rounded.DashboardCustomize,
                "Home Top-Right Priority Button & Customizable Overview",
                "Shows a round, icon-only Priority shortcut button in the top-right corner of Home for instant access to any Menu tile (including Awaiting Bills) configured under Settings → Customization → Choose Priority. Also lets you set the Home top spending panel timeframe and view red positive-only Price Increase totals over 1 Month or 3 Months."
            ),
            FeatureGuideItem(
                Icons.Rounded.CurrencyRupee,
                "Monthly Ledger & Carried-Forward Balance",
                "Tracks monthly spending, recorded store payments, Cash Paid entries, and carries unpaid balances or advance credits into future months automatically. Settling awaiting bills updates itemized Purchase History and Store Dues only—never auto-creating Payment Records."
            ),
            FeatureGuideItem(
                Icons.Rounded.AccountBalance,
                "Combined Payment Records & Store Dues",
                "Payment Records and Dues are unified in one screen displaying each store's Total Purchase, Total Paid, and Dues with All, Dues, and Settled filters, quick Pay due, and each store's individual All payments history."
            ),
            FeatureGuideItem(
                Icons.Rounded.Storefront,
                "Stores Yearly Spend, Custom Categories & Monthly Drill-Down",
                "View every store's total spending for this year at a glance. Tap a store to browse month-by-month totals, tap a month to see its purchases and awaiting bills banner, and tap + in the top-right corner to add a purchase directly for that store and month. Add custom Store Categories anytime using + when adding or editing a store."
            ),
            FeatureGuideItem(
                Icons.Rounded.PictureAsPdf,
                "Months Store Filter & Filtered PDF Export",
                "Open any month, filter purchases by All stores, a specific store, or Cash paid using the top selector bar, settle pending khata items from the top banner, and tap Download PDF to export that exact filtered statement as a multi-page A4 PDF."
            ),
            FeatureGuideItem(
                Icons.Rounded.Analytics,
                "Swipeable Spending Graph, Price History & Store Donut Chart",
                "Swipe horizontally across all recorded months in the Monthly Spending bar graph (6 months visible per frame), inspect normalized unit trends in the Product Price History panel (4th panel, built exclusively from priced & exact-weight entries), and explore store distribution in the Store Expenses Donut Chart (5th panel)."
            ),
            FeatureGuideItem(
                Icons.Rounded.Search,
                "All-Products Price Watch with Search Bar",
                "Price Watch automatically displays every registered product with previous vs. latest normalized unit prices (excluding awaiting-bill and unknown-weight entries) and a built-in search bar at the top."
            ),
            FeatureGuideItem(
                Icons.Rounded.CalendarMonth,
                "Default Date Option, Calendar & Modern Pop-Up Pickers",
                "Choose between 'Today as default date' and 'Last chosen date as default date' under Settings → Customization, pick any date manually from the pop-up calendar, enjoy recent store auto-selection, and select options through modern frosted-glass pop-up lists everywhere in the app."
            ),
            FeatureGuideItem(
                Icons.Rounded.ShoppingBasket,
                "Interactive Shopping Plan, Budgets, Notes & Reminders",
                "Plan upcoming groceries with live +/− quantity steppers and auto-estimated costs, set monthly or category spending budgets, and save household notes and alerts."
            ),
            FeatureGuideItem(
                Icons.Rounded.Palette,
                "7 Accent Themes & Frosted Glass UI",
                "System, Dark, or Light appearance paired with Mint, Red, Yellow, Blue, Purple, Stone Beige, and Black & White monochrome glass themes."
            ),
            FeatureGuideItem(
                Icons.Rounded.Lock,
                "100% Offline Privacy & Full Backups",
                "All records stay privately on your device with full JSON backup/restore and CSV spreadsheet export—including priceStatus, packWeight, packUnit, baseQty, and weightConfidence fields with backward-compatible import migration."
            )
        )
    }

    val manualSteps = remember {
        listOf(
            ManualStepItem(
                "01",
                "Delivery-Day Logging, Pack Weights & Price Pending",
                "Tap 'Add purchase +' at the bottom of Home. Enter the product name and quantity. Selecting a scale unit (pack, carton, lot, or custom units) shows up to 3 recent pack-weight quick-chips from prior buys—enter the net weight or toggle 'Weight unknown' if no label is available, and watch for any unit-consistency hint if the unit family changed. With a store selected under 'Brought from', flip 'Price pending' ON (or leave Amount blank) to log the delivery now without a price, or enter an Amount and use the Paid/Unpaid toggle. Purchases without a store are Cash Paid and always require an amount."
            ),
            ManualStepItem(
                "02",
                "Settle Kirana Khata & Catch Shrinkflation",
                "Pending deliveries display an amber 'Pending' badge in Home Recent Purchases, Months, Stores, and Menu → Awaiting Bills, and count ₹0 toward spending, dues, and charts. When your physical khata returns, tap the frosted-glass 'X items awaiting bill' banner in Months, Stores, or Menu → Awaiting Bills to open Settle Khata. Adjust pack weight or 'Weight unknown' if needed, enter exact ₹ amounts to preview live normalized unit prices (₹/kg or ₹/100 g, ₹/L) and red/green price changes vs. the last exact entry, verify the sticky Entered Total footer, and tap 'Save Entered Bills'. Blank rows stay awaiting for partial settlement."
            ),
            ManualStepItem(
                "03",
                "Home Priority Button & Customizable Overview",
                "Tap the round icon-only Priority button in the top-right corner of Home to jump straight into your chosen Menu section (configured in Settings → Customization → Choose Priority). Visit Menu → Settings → Home & Overview to pick the Home top spending timeframe (Current month, Previous month, This quarter, or This year) and the 1 Month or 3 Months window for the red Price Increase tile."
            ),
            ManualStepItem(
                "04",
                "Explore Stores, Custom Categories & Monthly Drill-Down",
                "Open Menu → Stores to add or edit stores and view each store's yearly spending on the right. Tap any store to view its monthly spending list, then tap a month to see that store's purchases and awaiting bills banner, or tap + in the top-right corner to add a purchase directly to that store and month. To add a new Store Category, tap + right next to the Store Category selector when creating or editing a store."
            ),
            ManualStepItem(
                "05",
                "Track Combined Payment Records & Store Dues",
                "Open Menu → Payment records to view every store's Total Purchase, Total Paid, and Dues in one place. Switch between All, Dues, and Settled filters, tap 'Pay due' to settle a balance quickly, or tap any store card to open its full 'All payments' history. Settling pending khata items updates Store Dues automatically without touching Payment Records."
            ),
            ManualStepItem(
                "06",
                "Filter a Month by Store & Download PDF",
                "Go to the Months tab and open any month. Use the Store selector bar at the top to filter by All stores, a specific store, or Cash paid, settle any pending items via the top banner, or tap 'Download PDF' in the top-right corner to export that exact filtered view as an A4 PDF."
            ),
            ManualStepItem(
                "07",
                "Read Analysis Graphs & Search Price Watch",
                "In Analysis, swipe left or right across the Monthly Spending bar graph to browse all recorded months (6 months fit on screen at once). Scroll down to view Product Price History (4th panel) and the Store Expenses Donut Chart (5th panel). Only settled entries with exact weights feed Product Price History, Price Watch, and Price Increase inflation numbers. Open Menu → Price Watch to search and track normalized prices across all registered products."
            ),
            ManualStepItem(
                "08",
                "Choose Priority, Scale Units, Default Date & Themes",
                "Go to Menu → Settings → Customization to select which Menu tile appears in Home's top-right Priority button ('Choose Priority'), add custom Scale Units via +, choose 'Today as default date' or 'Last chosen date as default date', or manage Units & Categories. Switch System/Dark/Light mode and 7 accent colors (including Black & White) under Preferences."
            ),
            ManualStepItem(
                "09",
                "Backup & Restore Your Ledger",
                "Open Menu → Settings → Export Data to save a complete .json backup or a .csv spreadsheet (preserving pending khata status and pack-weight metadata). Tap Import File anytime to restore all purchases, stores, payments, scale units, Priority setting, and preferences on a new device—older backups safely default to priced and exact weight."
            )
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OneUiSubScreenNav(onBack = onBack)
        OneUiHeader(
            title = "About App",
            subtitle = "Features, user manual & developer info"
        )

        // App Identity Card
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_basket_logo),
                    contentDescription = stringResource(id = R.string.cd_basket_logo),
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, palette.glassSpecular, RoundedCornerShape(18.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Basket",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        OneUiBadge(text = "v ${BuildConfig.VERSION_NAME}", tone = BadgeTone.MINT)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Offline Household Purchase, Khata & Unit-Price Ledger",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Embedded Developer GitHub Card
        OneUiSectionHeader(title = "Developer GitHub")
        GlassCard(
            modifier = Modifier.testTag("about_github_card"),
            onClick = openDeveloperGithub
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.accentMintSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = "GitHub",
                            tint = palette.accentMint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GitHub • $DEVELOPER_NAME",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = DEVELOPER_GITHUB_DISPLAY,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accentMint
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open GitHub profile",
                    tint = palette.accentMint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = palette.glassBorder, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            OneUiSecondaryButton(
                text = "Open GitHub • $DEVELOPER_NAME",
                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_github_open"),
                onClick = openDeveloperGithub
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Interactive Segmented Switcher: All Features | User Manual
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(palette.bgInput)
                .border(1.dp, palette.glassBorder, CircleShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AboutSectionTab.entries.forEach { tab ->
                val active = activeTab == tab
                val bg by animateColorAsState(
                    targetValue = if (active) palette.accentMint else Color.Transparent,
                    animationSpec = tween(180),
                    label = "aboutTabBg_${tab.name}"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("about_tab_${tab.name.lowercase()}")
                        .clip(CircleShape)
                        .background(bg)
                        .clickable { activeTab = tab }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) palette.onAccent else palette.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (activeTab == AboutSectionTab.FEATURES) {
            OneUiSectionHeader(
                title = "All Features",
                trailingText = "${features.size} built-in"
            )
            GlassCard {
                features.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accentMintSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = palette.accentMint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    if (idx < features.lastIndex) {
                        HorizontalDivider(color = palette.glassBorder, thickness = 1.dp)
                    }
                }
            }
        } else {
            OneUiSectionHeader(
                title = "User Manual",
                trailingText = "Step-by-step guide"
            )
            manualSteps.forEach { step ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.accentMint),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = step.stepNumber,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.onAccent
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = step.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

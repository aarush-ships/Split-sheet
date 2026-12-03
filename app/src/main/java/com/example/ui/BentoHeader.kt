package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.CurrencyCode
import com.example.engine.ExpenseStatus
import com.example.ui.theme.SplitTheme
import com.example.ui.theme.TabularHeroStyle

@Composable
fun BentoHeader(
    plainBalance: String,
    selfNetMinor: Long,
    monthlyTotalMinor: Long,
    monthlySelfShareMinor: Long,
    pendingCount: Int,
    flaggedCount: Int,
    currency: CurrencyCode,
    onSettleUpClick: () -> Unit,
    onFilterPendingClick: () -> Unit,
    onFilterFlaggedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 680.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NetBalanceCard(
                    plainBalance = plainBalance,
                    selfNetMinor = selfNetMinor,
                    onSettleUpClick = onSettleUpClick,
                    modifier = Modifier.weight(1.35f)
                )
                MonthlySpendCard(
                    monthlyTotalMinor = monthlyTotalMinor,
                    monthlySelfShareMinor = monthlySelfShareMinor,
                    currency = currency,
                    modifier = Modifier.weight(1f)
                )
                ActionQueueCard(
                    pendingCount = pendingCount,
                    flaggedCount = flaggedCount,
                    onFilterPendingClick = onFilterPendingClick,
                    onFilterFlaggedClick = onFilterFlaggedClick,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NetBalanceCard(
                    plainBalance = plainBalance,
                    selfNetMinor = selfNetMinor,
                    onSettleUpClick = onSettleUpClick,
                    modifier = Modifier.widthIn(min = 248.dp, max = 280.dp)
                )
                MonthlySpendCard(
                    monthlyTotalMinor = monthlyTotalMinor,
                    monthlySelfShareMinor = monthlySelfShareMinor,
                    currency = currency,
                    modifier = Modifier.width(196.dp)
                )
                ActionQueueCard(
                    pendingCount = pendingCount,
                    flaggedCount = flaggedCount,
                    onFilterPendingClick = onFilterPendingClick,
                    onFilterFlaggedClick = onFilterFlaggedClick,
                    modifier = Modifier.width(204.dp)
                )
            }
        }
    }
}

@Composable
private fun BentoCardSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = SplitTheme.colors
    Surface(
        modifier = modifier.height(106.dp),
        shape = RoundedCornerShape(14.dp),
        color = c.elevatedCard,
        border = BorderStroke(1.dp, c.divider)
    ) {
        content()
    }
}

@Composable
private fun NetBalanceCard(
    plainBalance: String,
    selfNetMinor: Long,
    onSettleUpClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    val statusTone = when {
        selfNetMinor > 0L -> c.statusPill(ExpenseStatus.SETTLED).fg
        selfNetMinor < 0L -> c.statusPill(ExpenseStatus.FLAGGED).fg
        else -> c.primaryInk
    }

    BentoCardSurface(modifier = modifier.testTag("bento_net_balance_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Net Balance",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.secondaryInk
                )
                Button(
                    onClick = onSettleUpClick,
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("settle_up_button"),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accent,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    elevation = null
                ) {
                    Text(
                        text = "Settle Up",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = plainBalance,
                style = TabularHeroStyle,
                color = statusTone,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MonthlySpendCard(
    monthlyTotalMinor: Long,
    monthlySelfShareMinor: Long,
    currency: CurrencyCode,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    BentoCardSurface(modifier = modifier.testTag("bento_monthly_spend_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "This Month",
                style = MaterialTheme.typography.labelMedium,
                color = c.secondaryInk
            )
            Column {
                Text(
                    text = currency.format(monthlyTotalMinor),
                    style = TabularHeroStyle,
                    color = c.primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Your share ${currency.format(monthlySelfShareMinor)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ActionQueueCard(
    pendingCount: Int,
    flaggedCount: Int,
    onFilterPendingClick: () -> Unit,
    onFilterFlaggedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = SplitTheme.colors
    val pendingColors = c.statusPill(ExpenseStatus.PENDING)
    val flaggedColors = c.statusPill(ExpenseStatus.FLAGGED)

    BentoCardSurface(modifier = modifier.testTag("bento_action_queue_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Action Queue",
                style = MaterialTheme.typography.labelMedium,
                color = c.secondaryInk
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onFilterPendingClick)
                        .testTag("queue_pending_chip"),
                    shape = RoundedCornerShape(10.dp),
                    color = pendingColors.bg
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(
                            text = pendingCount.toString(),
                            style = TabularHeroStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                            color = pendingColors.fg
                        )
                        Text(
                            text = "Pending",
                            style = MaterialTheme.typography.labelSmall,
                            color = pendingColors.fg
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onFilterFlaggedClick)
                        .testTag("queue_flagged_chip"),
                    shape = RoundedCornerShape(10.dp),
                    color = flaggedColors.bg
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(
                            text = flaggedCount.toString(),
                            style = TabularHeroStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                            color = flaggedColors.fg
                        )
                        Text(
                            text = "Flagged",
                            style = MaterialTheme.typography.labelSmall,
                            color = flaggedColors.fg
                        )
                    }
                }
            }
        }
    }
}

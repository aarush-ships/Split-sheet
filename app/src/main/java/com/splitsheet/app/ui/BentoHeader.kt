package com.splitsheet.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.splitsheet.app.engine.CurrencyCode
import com.splitsheet.app.ui.theme.SplitTheme
import com.splitsheet.app.ui.theme.TabularAmountStyle
import com.splitsheet.app.ui.theme.TabularHeroStyle

@Composable
fun BentoHeader(
    plainBalance: String,
    selfNetMinor: Long,
    monthlyTotalMinor: Long,
    monthlySelfShareMinor: Long,
    pendingCount: Int,
    flaggedCount: Int,
    currency: CurrencyCode,
    horizontalPadding: Dp,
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
                    .padding(horizontal = horizontalPadding),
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
                    .padding(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NetBalanceCard(
                    plainBalance = plainBalance,
                    selfNetMinor = selfNetMinor,
                    onSettleUpClick = onSettleUpClick,
                    modifier = Modifier.widthIn(min = 256.dp, max = 290.dp)
                )
                MonthlySpendCard(
                    monthlyTotalMinor = monthlyTotalMinor,
                    monthlySelfShareMinor = monthlySelfShareMinor,
                    currency = currency,
                    modifier = Modifier.width(204.dp)
                )
                ActionQueueCard(
                    pendingCount = pendingCount,
                    flaggedCount = flaggedCount,
                    onFilterPendingClick = onFilterPendingClick,
                    onFilterFlaggedClick = onFilterFlaggedClick,
                    modifier = Modifier.width(216.dp)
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
        modifier = modifier.height(116.dp),
        shape = RoundedCornerShape(12.dp),
        color = c.bgSecondary,
        border = BorderStroke(0.5.dp, c.separatorOpaque)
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
    val balanceColor = when {
        selfNetMinor > 0L -> c.positiveText
        selfNetMinor < 0L -> c.negativeText
        else -> c.labelPrimary
    }

    BentoCardSurface(modifier = modifier.testTag("bento_net_balance_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Net balance",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.labelSecondary
                )
                Button(
                    onClick = onSettleUpClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .defaultMinSize(minHeight = 32.dp)
                        .testTag("settle_up_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.accentBlue,
                        contentColor = c.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    elevation = null
                ) {
                    Text(
                        text = "Settle up",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                text = plainBalance,
                style = TabularHeroStyle,
                color = balanceColor,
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
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "This month",
                style = MaterialTheme.typography.labelMedium,
                color = c.labelSecondary
            )
            Column {
                Text(
                    text = currency.format(monthlyTotalMinor),
                    style = TabularHeroStyle,
                    color = c.labelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Your share ${currency.format(monthlySelfShareMinor)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.labelSecondary,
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

    BentoCardSurface(modifier = modifier.testTag("bento_action_queue_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Action queue",
                style = MaterialTheme.typography.labelMedium,
                color = c.labelSecondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onFilterPendingClick)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("queue_pending_chip"),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = pendingCount.toString(),
                        style = TabularAmountStyle,
                        color = if (pendingCount > 0) c.warningText else c.labelPrimary
                    )
                    Text(
                        text = "Pending",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.labelSecondary
                    )
                }
                VerticalDivider(
                    thickness = 1.dp,
                    color = c.separatorOpaque,
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onFilterFlaggedClick)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("queue_flagged_chip"),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = flaggedCount.toString(),
                        style = TabularAmountStyle,
                        color = if (flaggedCount > 0) c.negativeText else c.labelPrimary
                    )
                    Text(
                        text = "Flagged",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.labelSecondary
                    )
                }
            }
        }
    }
}

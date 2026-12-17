package top.role.android.feature.credit

import java.util.Locale

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import top.role.android.core.model.account.MobileRecentCreditPurchase

// ============================================================
// Recent Purchases
// ============================================================

@Composable
fun RecentCreditPurchasesSection(
    loading: Boolean,
    purchases: List<MobileRecentCreditPurchase>,
    purchasingKey: String?,
    purchaseEnabled: Boolean,
    onContinuePurchase: (MobileRecentCreditPurchase) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        tonalElevation = 1.dp,
    ) {
        when {
            loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "正在加载最近购买…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            purchases.isEmpty() -> {
                Text(
                    text = "暂无购买记录",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            else -> {
                Column {
                    purchases.forEachIndexed { index, purchase ->
                        RecentCreditPurchaseRow(
                            purchase = purchase,
                            isContinuing =
                                purchasingKey == continuePurchaseKey(purchase),
                            purchaseEnabled = purchaseEnabled,
                            onContinuePurchase = onContinuePurchase,
                        )

                        if (index < purchases.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// Purchase Row
// ============================================================

@Composable
private fun RecentCreditPurchaseRow(
    purchase: MobileRecentCreditPurchase,
    isContinuing: Boolean,
    purchaseEnabled: Boolean,
    onContinuePurchase: (MobileRecentCreditPurchase) -> Unit,
) {
    val canContinue = canContinuePurchase(purchase)

    val title = purchase.packTitle
        ?.takeIf { it.isNotBlank() }
        ?: if (purchase.isCustom) {
            "自定义充值"
        } else {
            "购买 Credits"
        }

    val amountText = purchase.amountText
        ?.takeIf { it.isNotBlank() }
        ?: formatAmountMinor(purchase.amountMinor)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
                vertical = 14.dp,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 购买信息
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = creditPurchaseStatusLabel(purchase),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // 金额及 Credits
            Column(
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = "${formatCredits(purchase.credits)} C",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 继续支付
        if (canContinue) {
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = purchaseEnabled,
                onClick = { onContinuePurchase(purchase) },
            ) {
                if (isContinuing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text("正在继续支付…")
                } else {
                    Text("继续支付")
                }
            }
        }
    }
}

// ============================================================
// Purchase Helpers
// ============================================================

private fun canContinuePurchase(
    purchase: MobileRecentCreditPurchase,
): Boolean {
    if (purchase.status != "pending") {
        return false
    }

    val dueAt = purchase.dueAt ?: return true

    return System.currentTimeMillis() < dueAt.toLong()
}

private fun creditPurchaseStatusLabel(
    purchase: MobileRecentCreditPurchase,
): String {
    if (purchase.status == "pending") {
        val dueAt = purchase.dueAt

        if (
            dueAt != null &&
            System.currentTimeMillis() >= dueAt.toLong()
        ) {
            return "已过期"
        }
    }

    return when (purchase.status) {
        "pending" -> "待支付"
        "paid" -> "已支付"
        "settled" -> "已入账"
        "failed" -> "支付失败"
        "canceled" -> "已取消"
        else -> purchase.status.ifBlank { "处理中" }
    }
}

private fun continuePurchaseKey(
    purchase: MobileRecentCreditPurchase,
): String {
    return "continue:${purchase.outTradeNo}"
}

// ============================================================
// Format Helpers
// ============================================================

private fun formatCredits(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        value.toString()
    }
}

private fun formatAmountMinor(amountMinor: Double): String {
    val yuan = amountMinor / 100.0

    return if (yuan % 1.0 == 0.0) {
        "¥${yuan.toLong()}"
    } else {
        "¥${String.format(Locale.US, "%.2f", yuan)}"
    }
}
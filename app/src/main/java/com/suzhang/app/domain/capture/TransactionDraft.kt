package com.suzhang.app.domain.capture

import com.suzhang.app.data.local.entity.TransactionType

/**
 * 统一的待入账草稿标准模型（V1 手动录入 / 账单导入 / 周期记账 与 V2 无障碍支付页自动识别共享同一入口契约）。
 */
data class TransactionDraft(
    val editingTransactionId: Long? = null,
    val ledgerId: Long,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountCents: Long,
    val categoryId: Long? = null,
    val accountId: Long,
    val targetAccountId: Long? = null,
    val relatedTransactionId: Long? = null,
    val tagIds: List<Long> = emptyList(),
    val occurredAt: Long = System.currentTimeMillis(),
    val note: String = "",
    val excludeFromStats: Boolean = false,
    val externalSource: String? = null,
    val externalTradeNo: String? = null
)

/**
 * V2 预留：Android AccessibilityService 识别微信/支付宝「支付成功」页面后向业务层投递的结构化结果契约。
 */
data class PaymentPageCapturePayload(
    val appChannel: String,        // "WECHAT_PAY" or "ALIPAY"
    val rawAmountText: String,     // e.g. "28.50"
    val amountCents: Long,         // 2850L
    val merchantName: String?,     // e.g. "瑞幸咖啡"
    val paymentMethodHint: String?,// e.g. "花呗" / "零钱" / "招商银行储蓄卡(8888)"
    val capturedAtMillis: Long = System.currentTimeMillis()
)

interface PaymentSuccessAccessibilityBridge {
    fun onPaymentResultCaptured(payload: PaymentPageCapturePayload)
}

package com.suzhang.app.data.local.entity

import androidx.room.TypeConverter

enum class AccountType {
    DEBIT,   // 普通资金账户（现金/微信/支付宝/储蓄卡）：balanceCents 代表当前可用余额
    CREDIT   // 信用账户（花呗/白条/信用卡）：balanceCents 代表当前待还欠款（正数为欠款）
}

enum class CategoryType {
    EXPENSE,
    INCOME
}

enum class TransactionType {
    EXPENSE,     // 支出
    INCOME,      // 收入
    TRANSFER,    // 转账 / 信用还款
    REFUND,      // 退款冲销（抵扣原支出统计，不虚增收入）
    ADJUSTMENT   // 余额校准平账（绝不计入任何收支与预算统计）
}

enum class LedgerTemplateType(val title: String, val subtitle: String, val iconKey: String, val colorIndex: Int) {
    DAILY("日常账本", "涵盖餐饮、通勤、购物、居住、人情等完整日常二级分类", "book", 0),
    TRAVEL("旅行账本", "针对机酒交通、当地美食、门票玩乐、伴手礼专项定制", "flight", 2),
    RENOVATION("装修账本", "包含硬装施工、主材选购、家具软装、全屋家电细分项", "home", 4)
}

class RoomConverters {
    @TypeConverter
    fun fromAccountType(value: AccountType): String = value.name

    @TypeConverter
    fun toAccountType(value: String): AccountType = AccountType.valueOf(value)

    @TypeConverter
    fun fromCategoryType(value: CategoryType): String = value.name

    @TypeConverter
    fun toCategoryType(value: String): CategoryType = CategoryType.valueOf(value)

    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)
}

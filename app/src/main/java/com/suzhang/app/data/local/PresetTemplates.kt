package com.suzhang.app.data.local

import com.suzhang.app.data.local.dao.AccountDao
import com.suzhang.app.data.local.dao.CategoryDao
import com.suzhang.app.data.local.dao.LedgerDao
import com.suzhang.app.data.local.dao.TagDao
import com.suzhang.app.data.local.entity.AccountEntity
import com.suzhang.app.data.local.entity.AccountType
import com.suzhang.app.data.local.entity.CategoryEntity
import com.suzhang.app.data.local.entity.CategoryType
import com.suzhang.app.data.local.entity.LedgerEntity
import com.suzhang.app.data.local.entity.LedgerTemplateType
import com.suzhang.app.data.local.entity.TagEntity

data class CategorySeedNode(
    val name: String,
    val type: CategoryType,
    val iconKey: String,
    val colorIndex: Int,
    val children: List<String> = emptyList()
)

object PresetTemplates {

    fun categoriesForTemplate(template: LedgerTemplateType): List<CategorySeedNode> = when (template) {
        LedgerTemplateType.DAILY -> listOf(
            // 支出大类 + 二级子类
            CategorySeedNode("餐饮", CategoryType.EXPENSE, "dining", 0, listOf("三餐", "外卖", "奶茶咖啡", "水果零食", "买菜做饭", "请客聚餐")),
            CategorySeedNode("交通", CategoryType.EXPENSE, "transit", 1, listOf("公交地铁", "打车出行", "加油充电", "停车过路", "火车机票")),
            CategorySeedNode("购物", CategoryType.EXPENSE, "shopping", 2, listOf("日用百货", "服饰鞋帽", "数码家电", "护肤美妆")),
            CategorySeedNode("居住", CategoryType.EXPENSE, "home", 3, listOf("房租房贷", "水电燃气", "物业宽带", "家居日用")),
            CategorySeedNode("娱乐", CategoryType.EXPENSE, "entertainment", 4, listOf("影音会员", "运动健身", "游戏娱乐", "休闲聚会")),
            CategorySeedNode("医疗", CategoryType.EXPENSE, "medical", 5, listOf("买药看病", "体检保健")),
            CategorySeedNode("学习", CategoryType.EXPENSE, "study", 6, listOf("书籍资料", "课程培训", "软件效率")),
            CategorySeedNode("人情", CategoryType.EXPENSE, "gift", 7, listOf("红包礼金", "孝敬长辈", "礼物往来")),
            // 收入大类 + 二级子类
            CategorySeedNode("薪资", CategoryType.INCOME, "salary", 2, listOf("基本工资", "绩效奖金", "兼职副业")),
            CategorySeedNode("理财", CategoryType.INCOME, "invest", 1, listOf("利息收益", "投资分红")),
            CategorySeedNode("其他收入", CategoryType.INCOME, "income_other", 3, listOf("报销到账", "红包礼金", "闲置回血"))
        )

        LedgerTemplateType.TRAVEL -> listOf(
            CategorySeedNode("往返交通", CategoryType.EXPENSE, "flight", 1, listOf("机票火车", "市内打车", "租车自驾", "公共交通")),
            CategorySeedNode("酒店住宿", CategoryType.EXPENSE, "hotel", 3, listOf("酒店", "特色民宿")),
            CategorySeedNode("当地美食", CategoryType.EXPENSE, "dining", 0, listOf("正餐风味", "街头小吃", "咖啡饮品")),
            CategorySeedNode("门票玩乐", CategoryType.EXPENSE, "ticket", 4, listOf("景点门票", "游玩体验", "演出展览")),
            CategorySeedNode("旅行购物", CategoryType.EXPENSE, "shopping", 2, listOf("伴手礼", "免税特产", "旅途装备")),
            CategorySeedNode("旅行预算入账", CategoryType.INCOME, "salary", 2, listOf("同行AA收款", "退税/补贴"))
        )

        LedgerTemplateType.RENOVATION -> listOf(
            CategorySeedNode("硬装施工", CategoryType.EXPENSE, "build", 0, listOf("拆改水电", "泥木油漆", "设计监理", "人工杂项")),
            CategorySeedNode("主材选购", CategoryType.EXPENSE, "home", 3, listOf("瓷砖地板", "门窗定制", "全屋定制", "卫浴洁具")),
            CategorySeedNode("家具软装", CategoryType.EXPENSE, "sofa", 4, listOf("床与床垫", "沙发桌椅", "窗帘灯具", "绿植摆件")),
            CategorySeedNode("全屋家电", CategoryType.EXPENSE, "appliance", 1, listOf("冰洗空视", "厨卫电器", "生活小家电")),
            CategorySeedNode("装修资金", CategoryType.INCOME, "salary", 2, listOf("补贴返现", "押金退还"))
        )
    }

    suspend fun populateCategoriesForLedger(
        categoryDao: CategoryDao,
        ledgerId: Long,
        template: LedgerTemplateType
    ) {
        val nodes = categoriesForTemplate(template)
        nodes.forEachIndexed { parentIdx, node ->
            val parentId = categoryDao.insertCategory(
                CategoryEntity(
                    ledgerId = ledgerId,
                    parentId = null,
                    type = node.type,
                    name = node.name,
                    iconKey = node.iconKey,
                    colorIndex = node.colorIndex,
                    sortOrder = parentIdx
                )
            )
            val children = node.children.mapIndexed { childIdx, childName ->
                CategoryEntity(
                    ledgerId = ledgerId,
                    parentId = parentId,
                    type = node.type,
                    name = childName,
                    iconKey = node.iconKey,
                    colorIndex = node.colorIndex,
                    sortOrder = childIdx
                )
            }
            if (children.isNotEmpty()) {
                categoryDao.insertCategories(children)
            }
        }
    }

    suspend fun seedInitialDatabaseIfNeeded(
        ledgerDao: LedgerDao,
        accountDao: AccountDao,
        categoryDao: CategoryDao,
        tagDao: TagDao
    ) {
        if (ledgerDao.getAllLedgers().isNotEmpty()) return

        val defaultLedgerId = ledgerDao.insertLedger(
            LedgerEntity(
                name = "日常账本",
                iconKey = "book",
                colorIndex = 1,
                isDefault = true,
                sortOrder = 0
            )
        )

        populateCategoriesForLedger(categoryDao, defaultLedgerId, LedgerTemplateType.DAILY)

        accountDao.insertAccounts(
            listOf(
                AccountEntity(name = "微信钱包", accountType = AccountType.DEBIT, balanceCents = 0L, iconKey = "wechat", colorIndex = 3, sortOrder = 0),
                AccountEntity(name = "支付宝", accountType = AccountType.DEBIT, balanceCents = 0L, iconKey = "alipay", colorIndex = 1, sortOrder = 1),
                AccountEntity(name = "储蓄卡", accountType = AccountType.DEBIT, balanceCents = 0L, iconKey = "bank", colorIndex = 2, sortOrder = 2),
                AccountEntity(name = "现金", accountType = AccountType.DEBIT, balanceCents = 0L, iconKey = "cash", colorIndex = 4, sortOrder = 3),
                AccountEntity(name = "花呗", accountType = AccountType.CREDIT, balanceCents = 0L, iconKey = "credit", colorIndex = 0, sortOrder = 4),
                AccountEntity(name = "信用卡", accountType = AccountType.CREDIT, balanceCents = 0L, iconKey = "card", colorIndex = 6, sortOrder = 5)
            )
        )

        tagDao.insertTags(
            listOf(
                TagEntity(name = "通勤", colorIndex = 1, sortOrder = 0),
                TagEntity(name = "聚餐", colorIndex = 0, sortOrder = 1),
                TagEntity(name = "报销", colorIndex = 2, sortOrder = 2),
                TagEntity(name = "网购", colorIndex = 3, sortOrder = 3),
                TagEntity(name = "囤货", colorIndex = 4, sortOrder = 4)
            )
        )
    }
}

package com.anonymous.MoneyPal.data

import com.anonymous.MoneyPal.data.local.CategoryEntity

object DefaultCategories {

    val expenseCategories: List<CategoryEntity> = listOf(
        CategoryEntity("food", "Food & Dining", "🍽️", "#FF6B6B", "expense"),
        CategoryEntity("transport", "Transportation", "🚗", "#4ECDC4", "expense"),
        CategoryEntity("shopping", "Shopping", "🛍️", "#45B7D1", "expense"),
        CategoryEntity("entertainment", "Entertainment", "🎬", "#96CEB4", "expense"),
        CategoryEntity("health", "Health & Medical", "🏥", "#FFEAA7", "expense"),
        CategoryEntity("education", "Education", "📚", "#DDA0DD", "expense"),
        CategoryEntity("bills", "Bills & Utilities", "💡", "#98D8C8", "expense"),
        CategoryEntity("clothes", "Clothes", "👕", "#F7DC6F", "expense"),
        CategoryEntity("laundry", "Laundry", "👚", "#BB8FCE", "expense"),
        CategoryEntity("home", "Home & Garden", "🏠", "#85C1E9", "expense"),
        CategoryEntity("personal", "Personal Care", "💄", "#F8C471", "expense"),
        CategoryEntity("other_expense", "Other", "📦", "#BDC3C7", "expense")
    )

    val incomeCategories: List<CategoryEntity> = listOf(
        CategoryEntity("salary", "Salary", "💰", "#2ECC71", "income"),
        CategoryEntity("freelance", "Freelance", "💼", "#3498DB", "income"),
        CategoryEntity("investment", "Investment", "📈", "#E74C3C", "income"),
        CategoryEntity("gift", "Gift", "🎁", "#9B59B6", "income"),
        CategoryEntity("refund", "Refund", "↩️", "#F39C12", "income"),
        CategoryEntity("other_income", "Other", "💵", "#1ABC9C", "income")
    )

    val allDefaultCategories: List<CategoryEntity> = expenseCategories + incomeCategories

    private val translations: Map<String, Map<String, String>> = mapOf(
        "en" to mapOf(
            "food" to "Food & Dining",
            "transport" to "Transportation",
            "shopping" to "Shopping",
            "entertainment" to "Entertainment",
            "health" to "Health & Medical",
            "education" to "Education",
            "bills" to "Bills & Utilities",
            "clothes" to "Clothes",
            "laundry" to "Laundry",
            "home" to "Home & Garden",
            "personal" to "Personal Care",
            "other_expense" to "Other",
            "salary" to "Salary",
            "freelance" to "Freelance",
            "investment" to "Investment",
            "gift" to "Gift",
            "refund" to "Refund",
            "other_income" to "Other"
        ),
        "id" to mapOf(
            "food" to "Makanan & Minuman",
            "transport" to "Transportasi",
            "shopping" to "Belanja",
            "entertainment" to "Hiburan",
            "health" to "Kesehatan & Medis",
            "education" to "Pendidikan",
            "bills" to "Tagihan & Utilitas",
            "clothes" to "Pakaian",
            "laundry" to "Cuci Pakaian",
            "home" to "Rumah & Taman",
            "personal" to "Perawatan Pribadi",
            "other_expense" to "Lainnya",
            "salary" to "Gaji",
            "freelance" to "Freelance",
            "investment" to "Investasi",
            "gift" to "Hadiah",
            "refund" to "Pengembalian",
            "other_income" to "Lainnya"
        ),
        "ja" to mapOf(
            "food" to "食事 & ダイニング",
            "transport" to "交通",
            "shopping" to "ショッピング",
            "entertainment" to "エンタメ",
            "health" to "健康 & 医療",
            "education" to "教育",
            "bills" to "請求 & 公共",
            "clothes" to "衣類",
            "laundry" to "洗濯",
            "home" to "家 & 庭",
            "personal" to "個人",
            "other_expense" to "その他",
            "salary" to "給与",
            "freelance" to "フリーランス",
            "investment" to "投資",
            "gift" to "贈り物",
            "refund" to "返金",
            "other_income" to "その他"
        ),
        "zh" to mapOf(
            "food" to "餐饮",
            "transport" to "交通",
            "shopping" to "购物",
            "entertainment" to "娱乐",
            "health" to "健康与医疗",
            "education" to "教育",
            "bills" to "账单与水电费",
            "clothes" to "衣服",
            "laundry" to "洗衣",
            "home" to "家居与花园",
            "personal" to "个人护理",
            "other_expense" to "其他",
            "salary" to "薪水",
            "freelance" to "自由职业",
            "investment" to "投资",
            "gift" to "礼物",
            "refund" to "退款",
            "other_income" to "其他"
        ),
        "tl" to mapOf(
            "food" to "Food & Dining",
            "transport" to "Transportation",
            "shopping" to "Shopping",
            "entertainment" to "Entertainment",
            "health" to "Health & Medical",
            "education" to "Education",
            "bills" to "Bills & Utilities",
            "clothes" to "Clothes",
            "laundry" to "Laundry",
            "home" to "Home & Garden",
            "personal" to "Personal Care",
            "other_expense" to "Other",
            "salary" to "Salary",
            "freelance" to "Freelance",
            "investment" to "Investment",
            "gift" to "Gift",
            "refund" to "Refund",
            "other_income" to "Other"
        ),
        "mm" to mapOf(
            "food" to "အစားအစာ နှင့် စားသောက်မှု",
            "transport" to "သယ်ယူပို့ဆောင်ရေး",
            "shopping" to "ဈေးဝယ်ခြင်း",
            "entertainment" to "ဖျော်ဖြေရေး",
            "health" to "ကျန်းမာရေးနှင့် ဆေးဘက်ဆိုင်ရာ",
            "education" to "ပညာရေး",
            "bills" to "ဘေလ်များနှင့် အသုံးစရိတ်များ",
            "clothes" to "အဝတ်အစား",
            "laundry" to "အဝတ်လျှော်",
            "home" to "အိမ်နှင့် ခြံ",
            "personal" to "ကိုယ်ပိုင် ဂရုစိုက်မှု",
            "other_expense" to "အခြား",
            "salary" to "လစာ",
            "freelance" to "အလွတ်တန်း",
            "investment" to "ရင်းနှီးမြှုပ်နှံမှု",
            "gift" to "လက်ဆောင်",
            "refund" to "ပြန်အမ်းငွေ",
            "other_income" to "အခြား"
        ),
        "jv" to mapOf(
            "food" to "Makanan & Minuman",
            "transport" to "Transportasi",
            "shopping" to "Belanja",
            "entertainment" to "Hiburan",
            "health" to "Kesehatan & Medis",
            "education" to "Pendidikan",
            "bills" to "Tagihan & Utilitas",
            "clothes" to "Pakaian",
            "laundry" to "Cuci Pakaian",
            "home" to "Rumah & Taman",
            "personal" to "Perawatan Pribadi",
            "other_expense" to "Lainnya",
            "salary" to "Gaji",
            "freelance" to "Freelance",
            "investment" to "Investasi",
            "gift" to "Hadiah",
            "refund" to "Pengembalian",
            "other_income" to "Lainnya"
        ),
        "sn" to mapOf(
            "food" to "Tuangeun",
            "transport" to "Angkutan",
            "shopping" to "Balanja",
            "entertainment" to "Hiburan",
            "health" to "Kasehatan & Medis",
            "education" to "Atikan",
            "bills" to "Tagihan",
            "clothes" to "Papakéan",
            "laundry" to "Seuseuhan",
            "home" to "Bumi & Taman",
            "personal" to "Kaperluan Pribadi",
            "other_expense" to "Lianna",
            "salary" to "Gajih",
            "freelance" to "Padamelan Bebas",
            "investment" to "Investasi",
            "gift" to "Kado",
            "refund" to "Duit Balik",
            "other_income" to "Lianna"
        )
    )

    fun getCategoriesByType(
        type: String,
        customCategories: List<CategoryEntity> = emptyList()
    ): List<CategoryEntity> {
        val defaults = if (type == "income") incomeCategories else expenseCategories
        return defaults + customCategories.filter { it.type == type }
    }

    fun getCategoryById(
        id: String?,
        type: String? = null,
        customCategories: List<CategoryEntity> = emptyList()
    ): CategoryEntity? {
        if (id.isNullOrBlank()) return null
        val pool = if (type != null) {
            getCategoriesByType(type, customCategories)
        } else {
            allDefaultCategories + customCategories
        }
        return pool.firstOrNull { it.id == id }
    }

    fun translateCategory(
        categoryId: String?,
        lang: String,
        customCategories: List<CategoryEntity> = emptyList()
    ): String {
        if (categoryId.isNullOrBlank()) return ""
        val custom = customCategories.firstOrNull { it.id == categoryId }
        if (custom != null) return custom.name
        val langMap = translations[lang] ?: translations["en"]
        return langMap?.get(categoryId)
            ?: translations["en"]?.get(categoryId)
            ?: categoryId
    }
}

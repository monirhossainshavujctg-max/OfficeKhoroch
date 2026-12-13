package com.office.khoroch

import java.text.NumberFormat
import java.util.Locale

data class Expense(
    val id: String = "",
    val amount: Double = 0.0,
    val date: String = "",
    val payee: String = "",
    val category: String = "",
    val purpose: String = "",
    val method: String = "নগদ",
    val mark: Long = 0L,
    val ts: Long = 0L,
)

data class Category(val name: String, val color: Long)

data class Rec(val opening: Double = 0.0, val received: Double = 0.0, val actual: Double? = null)

/** রঙ চিহ্ন: 0 মানে কোনো রঙ নয় */
val MARKS = listOf(0L, 0xFFDC2626, 0xFFF59E0B, 0xFF16A34A, 0xFF2563EB, 0xFF9333EA)

val PALETTE = listOf(
    0xFF0F766E, 0xFFF59E0B, 0xFF2563EB, 0xFF9333EA, 0xFFEA580C, 0xFF0891B2,
    0xFF16A34A, 0xFF78716C, 0xFFDB2777, 0xFF64748B, 0xFFDC2626, 0xFF65A30D,
)

val METHODS = listOf("নগদ", "বিকাশ", "নগদ (মোবাইল)", "রকেট", "ব্যাংক", "চেক")

val DEFAULT_CATS = listOf(
    "অফিস ভাড়া", "বিদ্যুৎ ও ইউটিলিটি", "ইন্টারনেট ও ফোন", "যাতায়াত", "আপ্যায়ন ও চা-নাস্তা",
    "স্টেশনারি", "বেতন ও মজুরি", "মেরামত", "কুরিয়ার", "অন্যান্য",
).mapIndexed { i, n -> Category(n, PALETTE[i]) }

val DEFAULT_PAYEES = listOf("অফিস সহকারী", "পিয়ন", "দারোয়ান", "ড্রাইভার")

private val bnFormat = NumberFormat.getNumberInstance(Locale("bn", "BD"))
fun tk(v: Double): String = "৳" + bnFormat.format(v)
fun numStr(d: Double): String = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()

package com.office.khoroch

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/**
 * ডাটা রাখা হয় Firestore-এ:  users/{uid}/expenses/{id}  এবং  users/{uid}/meta/settings
 * Firestore অফলাইনেও কাজ করে; ইন্টারনেট এলে নিজে থেকেই সিঙ্ক হয়।
 */
class AppVM : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private var regs = listOf<ListenerRegistration>()

    var user by mutableStateOf<FirebaseUser?>(auth.currentUser); private set
    var expenses by mutableStateOf(listOf<Expense>()); private set
    var cats by mutableStateOf(DEFAULT_CATS); private set
    var payees by mutableStateOf(DEFAULT_PAYEES); private set
    var rec by mutableStateOf(mapOf<String, Rec>()); private set
    var busy by mutableStateOf(false); private set
    var editing by mutableStateOf<Expense?>(null)
    var tab by mutableIntStateOf(0)
    var msg by mutableStateOf<String?>(null)

    private val authListener = FirebaseAuth.AuthStateListener { user = it.currentUser; listen() }

    init { auth.addAuthStateListener(authListener) }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        regs.forEach { it.remove() }
    }

    private fun me() = db.collection("users").document(user!!.uid)
    private fun settingsDoc() = me().collection("meta").document("settings")
    private fun num(v: Any?) = (v as? Number)?.toDouble() ?: 0.0

    @Suppress("UNCHECKED_CAST")
    private fun listen() {
        regs.forEach { it.remove() }
        regs = emptyList()
        if (user == null) {
            expenses = emptyList(); cats = DEFAULT_CATS; payees = DEFAULT_PAYEES; rec = emptyMap(); tab = 0
            return
        }
        regs = listOf(
            me().collection("expenses").addSnapshotListener { s, e ->
                if (e != null) msg = "ডাটা লোডে সমস্যা: ${e.localizedMessage}"
                if (s != null) expenses = s.documents.map { toExpense(it) }
            },
            settingsDoc().addSnapshotListener { s, _ ->
                if (s == null) return@addSnapshotListener
                if (!s.exists()) {
                    // নতুন অ্যাকাউন্ট: সার্ভার নিশ্চিত করলে তবেই ডিফল্ট সেটিংস সেভ
                    if (!s.metadata.isFromCache) saveSettings()
                    return@addSnapshotListener
                }
                (s.get("cats") as? List<Map<String, Any?>>)?.let { l ->
                    cats = l.map { Category(it["name"] as? String ?: "", (it["color"] as? Number)?.toLong() ?: PALETTE[0]) }
                }
                (s.get("payees") as? List<String>)?.let { payees = it }
                (s.get("rec") as? Map<String, Map<String, Any?>>)?.let { m ->
                    rec = m.mapValues { (_, v) -> Rec(num(v["opening"]), num(v["received"]), (v["actual"] as? Number)?.toDouble()) }
                }
            },
        )
    }

    private fun toExpense(d: DocumentSnapshot) = Expense(
        id = d.id,
        amount = num(d.get("amount")),
        date = d.getString("date") ?: "",
        payee = d.getString("payee") ?: "",
        category = d.getString("category") ?: "",
        purpose = d.getString("purpose") ?: "",
        method = d.getString("method") ?: "নগদ",
        mark = (d.get("mark") as? Number)?.toLong() ?: 0L,
        ts = (d.get("ts") as? Number)?.toLong() ?: 0L,
    )

    // ---------- লগইন ----------
    private fun err(e: Exception) { busy = false; msg = e.localizedMessage ?: "কিছু একটা ভুল হয়েছে" }

    fun signIn(email: String, pass: String) {
        busy = true
        auth.signInWithEmailAndPassword(email, pass)
            .addOnSuccessListener { busy = false }
            .addOnFailureListener { err(it) }
    }

    fun register(email: String, pass: String) {
        busy = true
        auth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener {
                busy = false
                it.user?.sendEmailVerification()
                msg = "অ্যাকাউন্ট খোলা হয়েছে। ইমেইল যাচাইয়ের লিংক পাঠানো হয়েছে।"
            }
            .addOnFailureListener { err(it) }
    }

    fun reset(email: String) {
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener { msg = "পাসওয়ার্ড রিসেটের লিংক $email-এ পাঠানো হয়েছে" }
            .addOnFailureListener { err(it) }
    }

    fun signOut() = auth.signOut()

    // ---------- খরচ ----------
    fun saveExpense(e: Expense) {
        val col = me().collection("expenses")
        val ref = if (e.id.isBlank()) col.document() else col.document(e.id)
        ref.set(
            mapOf(
                "amount" to e.amount, "date" to e.date, "payee" to e.payee, "category" to e.category,
                "purpose" to e.purpose, "method" to e.method, "mark" to e.mark,
                "ts" to (if (e.ts == 0L) System.currentTimeMillis() else e.ts),
            )
        ).addOnFailureListener { err(it) }
        if (e.payee.isNotBlank() && e.payee !in payees) { payees = payees + e.payee; saveSettings() }
    }

    fun deleteExpense(id: String) { me().collection("expenses").document(id).delete() }

    fun cycleMark(e: Expense) {
        val next = MARKS[(MARKS.indexOf(e.mark) + 1) % MARKS.size]
        me().collection("expenses").document(e.id).update("mark", next)
    }

    // ---------- সেটিংস ----------
    fun catColor(n: String): Long = cats.firstOrNull { it.name == n }?.color ?: 0xFF64748B

    fun addCategory(n: String, c: Long) {
        val t = n.trim()
        if (t.isNotBlank() && cats.none { it.name == t }) { cats = cats + Category(t, c); saveSettings() }
    }
    fun removeCategory(n: String) { cats = cats.filter { it.name != n }; saveSettings() }
    fun cycleCatColor(n: String) {
        cats = cats.map { if (it.name == n) it.copy(color = PALETTE[(PALETTE.indexOf(it.color) + 1) % PALETTE.size]) else it }
        saveSettings()
    }
    fun addPayee(n: String) {
        val t = n.trim()
        if (t.isNotBlank() && t !in payees) { payees = payees + t; saveSettings() }
    }
    fun removePayee(n: String) { payees = payees - n; saveSettings() }
    fun setRec(month: String, r: Rec) { rec = rec + (month to r); saveSettings() }

    private fun saveSettings() {
        if (user == null) return
        settingsDoc().set(
            mapOf(
                "cats" to cats.map { mapOf("name" to it.name, "color" to it.color) },
                "payees" to payees,
                "rec" to rec.mapValues { (_, r) -> mapOf("opening" to r.opening, "received" to r.received, "actual" to r.actual) },
            )
        )
    }

    fun csv(): String = "\uFEFFতারিখ,কাকে,খাত,উদ্দেশ্য,মাধ্যম,টাকা\n" +
        expenses.sortedBy { it.date }.joinToString("\n") { e ->
            listOf(e.date, e.payee, e.category, e.purpose, e.method, numStr(e.amount))
                .joinToString(",") { "\"" + it.replace("\"", "\"\"") + "\"" }
        }
}

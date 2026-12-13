@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.office.khoroch

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// ================= ছোট ছোট কম্পোনেন্ট =================

@Composable
fun Title(t: String) = Text(
    t, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
    modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
)

@Composable
fun ColorDots(sel: Long, colors: List<Long> = MARKS, onPick: (Long) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        colors.forEach { c ->
            Box(
                Modifier.size(30.dp).clip(CircleShape)
                    .background(if (c == 0L) MaterialTheme.colorScheme.surfaceVariant else Color(c))
                    .then(if (c == sel) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                    .clickable { onPick(c) },
                contentAlignment = Alignment.Center,
            ) { if (c == 0L) Text("∅", fontSize = 14.sp) }
        }
    }
}

@Composable
fun ChipRow(
    items: List<String>, sel: String, allLabel: String? = null,
    color: (String) -> Long? = { null }, onSel: (String) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (allLabel != null) item { FilterChip(sel.isEmpty(), { onSel("") }, { Text(allLabel) }) }
        items(items) { s ->
            val c = color(s)
            FilterChip(
                selected = sel == s,
                onClick = { onSel(if (sel == s && allLabel != null) "" else s) },
                label = { Text(s) },
                leadingIcon = if (c == null) null else ({ Box(Modifier.size(10.dp).clip(CircleShape).background(Color(c))) }),
            )
        }
    }
}

@Composable
fun MonthBar(m: YearMonth, onChange: (YearMonth) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton({ onChange(m.minusMonths(1)) }) { Text("◀") }
        Text(
            m.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("bn"))),
            Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
        )
        TextButton({ onChange(m.plusMonths(1)) }) { Text("▶") }
    }
}

@Composable
fun DateField(date: LocalDate, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton({ open = true }) { Text("📅 $date") }
    if (open) {
        val st = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton({
                    st.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text("ঠিক আছে") }
            },
        ) { DatePicker(st) }
    }
}

@Composable
fun NumField(l: String, v: String, on: (String) -> Unit) = OutlinedTextField(
    v, { on(it.filter { c -> c.isDigit() || c == '.' || c == '-' }) },
    Modifier.fillMaxWidth().padding(top = 6.dp),
    label = { Text(l) }, singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
)

@Composable
fun Stat(l: String, v: String, m: Modifier) = Card(m) {
    Column(Modifier.padding(12.dp)) { Text(l, fontSize = 12.sp); Text(v, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}

// ================= লগইন =================

@Composable
fun AuthScreen(vm: AppVM) {
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var reg by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("💼 অফিস খরচের হিসাব", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(if (reg) "নতুন অ্যাকাউন্ট খুলুন" else "ইমেইল দিয়ে লগইন করুন", Modifier.padding(top = 4.dp, bottom = 16.dp))
        OutlinedTextField(
            email, { email = it.trim() }, Modifier.fillMaxWidth(), label = { Text("ইমেইল") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        OutlinedTextField(
            pass, { pass = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        Button(
            { if (reg) vm.register(email, pass) else vm.signIn(email, pass) },
            Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp),
            enabled = email.isNotBlank() && pass.length >= 6 && !vm.busy,
        ) { if (vm.busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text(if (reg) "অ্যাকাউন্ট খুলুন" else "লগইন") }
        TextButton({ reg = !reg }, Modifier.fillMaxWidth()) { Text(if (reg) "আগে থেকে অ্যাকাউন্ট আছে? লগইন করুন" else "নতুন? অ্যাকাউন্ট খুলুন") }
        if (!reg) TextButton({ vm.reset(email) }, Modifier.fillMaxWidth(), enabled = email.isNotBlank()) { Text("পাসওয়ার্ড ভুলে গেছেন?") }
    }
}

// ================= খরচ যোগ / সম্পাদনা =================

@Composable
fun AddScreen(vm: AppVM) {
    val ed = vm.editing
    key(ed?.id) {
        var amount by remember { mutableStateOf(ed?.let { numStr(it.amount) } ?: "") }
        var date by remember { mutableStateOf(ed?.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()) }
        var payee by remember { mutableStateOf(ed?.payee ?: "") }
        var cat by remember { mutableStateOf(ed?.category ?: vm.cats.firstOrNull()?.name ?: "") }
        var purpose by remember { mutableStateOf(ed?.purpose ?: "") }
        var method by remember { mutableStateOf(ed?.method ?: METHODS[0]) }
        var mark by remember { mutableLongStateOf(ed?.mark ?: 0L) }
        val a = amount.toDoubleOrNull() ?: 0.0

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(if (ed == null) "নতুন খরচ" else "খরচ সম্পাদনা", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                amount, { amount = it.filter { c -> c.isDigit() || c == '.' } },
                Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("টাকার পরিমাণ ৳") },
                textStyle = MaterialTheme.typography.headlineMedium, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                DateField(date) { date = it }
                TextButton({ date = LocalDate.now() }) { Text("আজ") }
                TextButton({ date = LocalDate.now().minusDays(1) }) { Text("গতকাল") }
            }
            Title("কাকে দিচ্ছি")
            OutlinedTextField(payee, { payee = it }, Modifier.fillMaxWidth(), placeholder = { Text("নাম লিখুন বা নিচ থেকে বাছুন") }, singleLine = true)
            ChipRow(vm.payees.filter { payee.isBlank() || it.contains(payee, true) }, payee) { payee = it }
            Title("কোন খাতে")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                vm.cats.forEach { c ->
                    FilterChip(
                        selected = cat == c.name, onClick = { cat = c.name }, label = { Text(c.name) },
                        leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(Color(c.color))) },
                    )
                }
            }
            Title("কেন দিচ্ছি")
            OutlinedTextField(purpose, { purpose = it }, Modifier.fillMaxWidth(), placeholder = { Text("উদ্দেশ্য / বিবরণ") })
            Title("পরিশোধের মাধ্যম")
            ChipRow(METHODS, method) { method = it }
            Title("রঙ দিয়ে চিহ্ন")
            ColorDots(mark) { mark = it }
            Button(
                {
                    vm.saveExpense(Expense(ed?.id ?: "", a, date.toString(), payee.trim(), cat, purpose.trim(), method, mark, ed?.ts ?: 0L))
                    vm.msg = "✅ ${tk(a)} সংরক্ষিত হয়েছে"
                    if (ed != null) { vm.editing = null; vm.tab = 1 } else { amount = ""; payee = ""; purpose = ""; mark = 0L }
                },
                Modifier.fillMaxWidth().padding(top = 18.dp).height(52.dp),
                enabled = a > 0 && cat.isNotBlank(),
            ) { Text(if (ed == null) "সংরক্ষণ করুন" else "পরিবর্তন সংরক্ষণ") }
            if (ed != null) TextButton({ vm.editing = null }, Modifier.fillMaxWidth()) { Text("বাতিল") }
        }
    }
}

// ================= তালিকা + ফিল্টার =================

@Composable
fun ListScreen(vm: AppVM) {
    var q by remember { mutableStateOf("") }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var allMonths by remember { mutableStateOf(false) }
    var cat by remember { mutableStateOf("") }
    var payee by remember { mutableStateOf("") }
    var mark by remember { mutableLongStateOf(-1L) }
    var del by remember { mutableStateOf<Expense?>(null) }

    val rows = vm.expenses.filter { e ->
        (allMonths || e.date.startsWith(month.toString())) &&
            (cat.isEmpty() || e.category == cat) &&
            (payee.isEmpty() || e.payee == payee) &&
            (mark == -1L || e.mark == mark) &&
            (q.isBlank() || listOf(e.payee, e.purpose, e.category, e.method).any { it.contains(q, true) })
    }.sortedWith(compareByDescending<Expense> { it.date }.thenByDescending { it.ts })

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), placeholder = { Text("🔍 খুঁজুন") }, singleLine = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { if (!allMonths) MonthBar(month) { month = it } }
                FilterChip(allMonths, { allMonths = !allMonths }, { Text("সব মাস") })
            }
            ChipRow(vm.cats.map { it.name }, cat, "সব খাত", { vm.catColor(it) }) { cat = it }
            Spacer(Modifier.height(6.dp))
            ChipRow(vm.payees, payee, "সব ব্যক্তি") { payee = it }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(mark == -1L, { mark = -1L }, { Text("সব রঙ") })
                Spacer(Modifier.width(8.dp))
                ColorDots(mark) { mark = it }
            }
            Card(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Row(Modifier.padding(14.dp)) {
                    Text("${rows.size}টি খরচ", Modifier.weight(1f))
                    Text("মোট ${tk(rows.sumOf { it.amount })}", fontWeight = FontWeight.Bold)
                }
            }
            if (rows.isEmpty()) Text("কোনো খরচ পাওয়া যায়নি", color = MaterialTheme.colorScheme.outline)
        }
        items(rows, key = { it.id }) { e -> ExpenseRow(vm, e) { del = e } }
    }

    del?.let { e ->
        AlertDialog(
            onDismissRequest = { del = null },
            title = { Text("খরচ মুছবেন?") },
            text = { Text("${e.payee} · ${tk(e.amount)} · ${e.date}") },
            confirmButton = { TextButton({ vm.deleteExpense(e.id); del = null }) { Text("মুছুন") } },
            dismissButton = { TextButton({ del = null }) { Text("বাতিল") } },
        )
    }
}

@Composable
fun ExpenseRow(vm: AppVM, e: Expense, onDelete: () -> Unit) {
    val cc = Color(vm.catColor(e.category))
    Row(
        Modifier.fillMaxWidth().clickable { vm.editing = e; vm.tab = 0 }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(5.dp).height(48.dp).clip(RoundedCornerShape(3.dp)).background(if (e.mark != 0L) Color(e.mark) else cc))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(e.payee.ifBlank { "—" }, fontWeight = FontWeight.SemiBold)
            Text("${e.category} · ${e.method} · ${e.date}", fontSize = 12.sp, color = cc)
            if (e.purpose.isNotBlank()) Text(e.purpose, fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
        }
        Text(tk(e.amount), fontWeight = FontWeight.Bold)
        TextButton({ vm.cycleMark(e) }, contentPadding = PaddingValues(6.dp)) { Text("🎨") }
        TextButton(onDelete, contentPadding = PaddingValues(6.dp)) { Text("✕") }
    }
    HorizontalDivider()
}

// ================= মাসের হিসাব মেলানো =================

@Composable
fun SummaryScreen(vm: AppVM) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    val mk = month.toString()
    val r = vm.rec[mk] ?: Rec()
    val rows = vm.expenses.filter { it.date.startsWith(mk) }
    val total = rows.sumOf { it.amount }
    val expected = r.opening + r.received - total
    val diff = r.actual?.let { it - expected }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        MonthBar(month) { month = it }
        key(mk, r) {
            var o by remember { mutableStateOf(numStr(r.opening)) }
            var rc by remember { mutableStateOf(numStr(r.received)) }
            var a by remember { mutableStateOf(r.actual?.let { numStr(it) } ?: "") }
            NumField("মাসের শুরুর ব্যালেন্স", o) { o = it }
            NumField("এ মাসে পাওয়া টাকা (ফান্ড)", rc) { rc = it }
            NumField("হাতে আসল টাকা (গুনে দেখুন)", a) { a = it }
            OutlinedButton(
                { vm.setRec(mk, Rec(o.toDoubleOrNull() ?: 0.0, rc.toDoubleOrNull() ?: 0.0, a.toDoubleOrNull())); vm.msg = "ব্যালেন্স সংরক্ষিত হয়েছে" },
                Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("ব্যালেন্স সংরক্ষণ") }
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat("মোট খরচ", tk(total), Modifier.weight(1f))
            Stat("হাতে থাকার কথা", tk(expected), Modifier.weight(1f))
        }
        val ok = diff != null && abs(diff) < 0.01
        Card(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    diff == null -> MaterialTheme.colorScheme.surfaceVariant
                    ok -> Color(0xFF16A34A)
                    else -> Color(0xFFDC2626)
                }
            ),
        ) {
            Text(
                when {
                    diff == null -> "আসল টাকা লিখে সংরক্ষণ করলে হিসাব মেলানো হবে"
                    ok -> "✅ হিসাব মিলেছে"
                    diff > 0 -> "⚠️ হাতে ${tk(diff)} বেশি আছে"
                    else -> "⚠️ ${tk(-diff)} কম আছে, হিসাব মিলছে না"
                },
                Modifier.padding(14.dp), fontWeight = FontWeight.SemiBold,
                color = if (diff == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
            )
        }
        Title("খাত অনুযায়ী")
        Breakdown(rows.groupBy { it.category.ifBlank { "—" } }, total) { Color(vm.catColor(it)) }
        Title("ব্যক্তি অনুযায়ী")
        Breakdown(rows.groupBy { it.payee.ifBlank { "—" } }, total) { MaterialTheme.colorScheme.primary }
    }
}

@Composable
fun Breakdown(g: Map<String, List<Expense>>, total: Double, color: @Composable (String) -> Color) {
    if (g.isEmpty()) Text("এ মাসে কোনো খরচ নেই", color = MaterialTheme.colorScheme.outline)
    g.mapValues { it.value.sumOf { e -> e.amount } }.toList().sortedByDescending { it.second }.forEach { (k, v) ->
        val c = color(k)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 3.dp)) {
            Text(k, Modifier.weight(1f)); Text(tk(v), fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { if (total > 0) (v / total).toFloat() else 0f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = c, trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

// ================= সেটিংস =================

@Composable
fun SettingsScreen(vm: AppVM) {
    val ctx = LocalContext.current
    var nc by remember { mutableStateOf("") }
    var ncColor by remember { mutableLongStateOf(PALETTE[0]) }
    var np by remember { mutableStateOf("") }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.csv().toByteArray()) } }
                .onSuccess { vm.msg = "✅ CSV ফাইল সংরক্ষিত হয়েছে" }
                .onFailure { vm.msg = "ফাইল সংরক্ষণ করা যায়নি" }
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("লগইন: ${vm.user?.email}", fontWeight = FontWeight.SemiBold)
                    Text(
                        "☁️ আপনার সব হিসাব এই অ্যাকাউন্টে ক্লাউডে ব্যাকআপ থাকে। নতুন ফোনে একই ইমেইলে লগইন করলেই সব ফিরে আসবে। ইন্টারনেট না থাকলেও খরচ যোগ করা যায়, পরে নিজে থেকেই সিঙ্ক হয়।",
                        fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp),
                    )
                    Row {
                        OutlinedButton({ saveCsv.launch("office-khoroch-${LocalDate.now()}.csv") }) { Text("⬇️ Excel (CSV)") }
                        Spacer(Modifier.width(8.dp))
                        TextButton({ vm.signOut() }) { Text("লগআউট") }
                    }
                }
            }
            Title("খাত (রঙে চাপ দিলে রঙ বদলাবে)")
        }
        items(vm.cats, key = { "c" + it.name }) { c ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(Color(c.color)).clickable { vm.cycleCatColor(c.name) })
                Text(c.name, Modifier.weight(1f).padding(start = 12.dp))
                TextButton({ vm.removeCategory(c.name) }) { Text("✕") }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(nc, { nc = it }, Modifier.weight(1f), placeholder = { Text("নতুন খাত") }, singleLine = true)
                Box(
                    Modifier.padding(horizontal = 8.dp).size(30.dp).clip(CircleShape).background(Color(ncColor))
                        .clickable { ncColor = PALETTE[(PALETTE.indexOf(ncColor) + 1) % PALETTE.size] }
                )
                Button({ vm.addCategory(nc, ncColor); nc = "" }, enabled = nc.isNotBlank()) { Text("যোগ") }
            }
            Title("যাদের টাকা দেন")
        }
        items(vm.payees, key = { "p$it" }) { p ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(p, Modifier.weight(1f)); TextButton({ vm.removePayee(p) }) { Text("✕") }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(np, { np = it }, Modifier.weight(1f), placeholder = { Text("নতুন নাম") }, singleLine = true)
                Spacer(Modifier.width(8.dp))
                Button({ vm.addPayee(np); np = "" }, enabled = np.isNotBlank()) { Text("যোগ") }
            }
        }
    }
}

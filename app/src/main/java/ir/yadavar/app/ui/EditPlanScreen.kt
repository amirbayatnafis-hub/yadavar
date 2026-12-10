package ir.yadavar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.launch
import ir.yadavar.app.data.PersianCalendar as Cal
import ir.yadavar.app.data.Plan
import ir.yadavar.app.notify.AlarmScheduler

private val KIND_EMOJI = mapOf(
    "جلسه" to "💼", "پیگیری مشتری" to "📞", "قرار ملاقات" to "🤝", "یادآوری ساده" to "⏰", "تولد" to "🎂"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPlanScreen(jdn: Int, planId: Long?, onDone: () -> Unit) {
    val db = ir.yadavar.app.data.AppDatabase.get(LocalContext.current)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var existing by remember { mutableStateOf<Plan?>(null) }
    LaunchedEffect(planId) {
        if (planId != null && planId > 0) existing = db.planDao().byId(planId)
    }

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var link by remember(existing) { mutableStateOf(existing?.link ?: "") }
    var hourText by remember(existing) { mutableStateOf((existing?.let { it.timeMinutes / 60 } ?: 9).toString()) }
    var minuteText by remember(existing) { mutableStateOf((existing?.let { it.timeMinutes % 60 } ?: 0).toString()) }
    var kind by remember(existing) { mutableStateOf(existing?.kind ?: "جلسه") }
    var repeat by remember(existing) { mutableStateOf(existing?.repeat ?: 0) }
    var reminder by remember(existing) { mutableStateOf(existing?.reminderEnabled ?: true) }

    // منوهای کشویی
    var kindMenu by remember { mutableStateOf(false) }
    var repeatMenu by remember { mutableStateOf(false) }

    var lead by remember(existing) { mutableIntStateOf(existing?.leadMinutes ?: 0) }
    var leadMenu by remember { mutableStateOf(false) }
    val leads = mapOf(0 to "در زمان شروع", 5 to "۵ دقیقه قبل", 15 to "۱۵ دقیقه قبل", 30 to "۳۰ دقیقه قبل", 60 to "یک ساعت قبل")
    val repeats = listOf("بدون تکرار", "روزانه", "هفتگی", "ماهانه", "سالانه (شمسی)")
    val hour = hourText.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val minute = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: 0

    val (jy, jm, jd) = remember(jdn) { Cal.d2j(jdn) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IconButton(onClick = onDone) { Icon(Icons.Default.ArrowBack, "بازگشت") }
                Text(
                    if (existing == null) "برنامه جدید ✨" else "ویرایش برنامه",
                    fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    modifier = Modifier.weight(1f)
                )
                if (existing != null) {
                    IconButton(onClick = {
                        scope.launch {
                            existing?.let {
                                AlarmScheduler.cancel(context, it)
                                db.planDao().delete(it)
                            }
                            onDone()
                        }
                    }) { Icon(Icons.Default.Delete, "حذف", tint = MaterialTheme.colorScheme.error) }
                }
            }
        },
        bottomBar = {
            // دکمه ذخیره پایین صفحه، ایمن از نوار ناوبری
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(
                    Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val plan = (existing ?: Plan(
                                    id = 0, jdn = jdn, title = "", timeMinutes = 0
                                )).copy(
                                    jdn = jdn,
                                    title = title.trim(),
                                    note = note.trim(),
                                    link = link.trim(),
                                    timeMinutes = hour * 60 + minute,
                                    reminderEnabled = reminder,
                                    leadMinutes = lead,
                                    repeat = repeat,
                                    kind = kind
                                )
                                if (reminder && repeat == 0 && AlarmScheduler.nextOccurrence(plan, System.currentTimeMillis()) == null) {
                                    android.widget.Toast.makeText(context, "زمان هشدار گذشته است؛ ساعت یا فاصلهٔ یادآوری را تغییر دهید.", android.widget.Toast.LENGTH_LONG).show()
                                    return@launch
                                }
                                val newId = if (existing == null) db.planDao().insert(plan)
                                            else { db.planDao().update(plan); plan.id }
                                AlarmScheduler.schedule(context, plan.copy(id = newId))
                                onDone()
                            }
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Text("ذخیره", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- عنوان ----------
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 150) title = it },
                label = { Text("عنوان", fontFamily = Vazirmatn) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                supportingText = {
                    Text(
                        "${title.length}/150",
                        fontFamily = Vazirmatn, fontSize = 11.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Left
                    )
                },
                textStyle = LocalTextStyle.current.copy(fontFamily = Vazirmatn)
            )

            // ---------- تاریخ و ساعت ----------
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, null,
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "تاریخ: $jy/${String.format("%02d", jm)}/${String.format("%02d", jd)}",
                            fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "شروع:",
                            fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                        Spacer(Modifier.weight(1f))
                        OutlinedTextField(
                            value = hourText,
                            onValueChange = { v -> if (v.length <= 2) hourText = v.filter { it.isDigit() } },
                            modifier = Modifier.width(76.dp),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = LocalTextStyle.current.copy(
                                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        Text("  :  ", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        OutlinedTextField(
                            value = minuteText,
                            onValueChange = { v -> if (v.length <= 2) minuteText = v.filter { it.isDigit() } },
                            modifier = Modifier.width(76.dp),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = LocalTextStyle.current.copy(
                                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    }
                }
            }

            // ---------- نوع برنامه (منوی کشویی) ----------
            ExposedDropdownMenuBox(
                expanded = kindMenu,
                onExpandedChange = { kindMenu = it }
            ) {
                OutlinedTextField(
                    value = "${KIND_EMOJI[kind]} $kind",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("نوع یادآور", fontFamily = Vazirmatn) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
                    textStyle = LocalTextStyle.current.copy(fontFamily = Vazirmatn)
                )
                ExposedDropdownMenu(
                    expanded = kindMenu,
                    onDismissRequest = { kindMenu = false },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    KIND_EMOJI.keys.forEach { k ->
                        DropdownMenuItem(
                            text = { Text("${KIND_EMOJI[k]} $k", fontFamily = Vazirmatn, fontSize = 14.sp) },
                            onClick = { if (k == "تولد" && kind != k) repeat = 4; kind = k; kindMenu = false },
                            trailingIcon = if (kind == k) {
                                { Text("✓", color = MaterialTheme.colorScheme.primary) }
                            } else null
                        )
                    }
                }
            }

            // ---------- تکرار (منوی کشویی) ----------
            ExposedDropdownMenuBox(
                expanded = repeatMenu,
                onExpandedChange = { repeatMenu = it }
            ) {
                OutlinedTextField(
                    value = repeats[repeat],
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("تکرار", fontFamily = Vazirmatn) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
                    textStyle = LocalTextStyle.current.copy(fontFamily = Vazirmatn)
                )
                ExposedDropdownMenu(
                    expanded = repeatMenu,
                    onDismissRequest = { repeatMenu = false },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    repeats.forEachIndexed { i, r ->
                        DropdownMenuItem(
                            text = { Text(r, fontFamily = Vazirmatn, fontSize = 14.sp) },
                            onClick = { repeat = i; repeatMenu = false },
                            trailingIcon = if (repeat == i) {
                                { Text("✓", color = MaterialTheme.colorScheme.primary) }
                            } else null
                        )
                    }
                }
            }

            // ---------- لینک جلسه (فقط برای جلسه/قرار) ----------
            if (kind == "جلسه" || kind == "قرار ملاقات") {
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text("لینک جلسه (اختیاری)", fontFamily = Vazirmatn) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = {
                        Icon(Icons.Default.Link, null, tint = MaterialTheme.colorScheme.primary)
                    },
                    textStyle = LocalTextStyle.current.copy(fontFamily = Vazirmatn)
                )
            }

            // ---------- توضیحات ----------
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("توضیحات", fontFamily = Vazirmatn) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                textStyle = LocalTextStyle.current.copy(fontFamily = Vazirmatn)
            )

            // ---------- یادآوری ----------
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔔", fontSize = 18.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "یادآوری گوشی",
                        fontFamily = Vazirmatn, fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }

            if (reminder) {
                ExposedDropdownMenuBox(expanded = leadMenu, onExpandedChange = { leadMenu = it }) {
                    OutlinedTextField(value = leads.getValue(lead), onValueChange = {}, readOnly = true,
                        label = { Text("زمان هشدار", fontFamily = Vazirmatn) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) })
                    ExposedDropdownMenu(expanded = leadMenu, onDismissRequest = { leadMenu = false }) {
                        leads.forEach { (minutes, label) -> DropdownMenuItem(text = { Text(label, fontFamily = Vazirmatn) },
                            onClick = { lead = minutes; leadMenu = false }) }
                    }
                }
            }
            if (repeat > 0) {
                Text(
                    "ℹ️ برای هر نوبت از برنامه تکرارشونده، یادآوری جداگانه ثبت می‌شود.",
                    fontFamily = Vazirmatn, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

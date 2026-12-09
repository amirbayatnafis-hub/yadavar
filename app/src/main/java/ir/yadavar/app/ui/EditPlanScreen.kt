package ir.yadavar.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import kotlinx.coroutines.launch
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
import ir.yadavar.app.data.PersianCalendar as Cal
import ir.yadavar.app.data.Plan
import ir.yadavar.app.notify.AlarmScheduler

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
    var hourText by remember(existing) { mutableStateOf((existing?.let { it.timeMinutes / 60 } ?: 9).toString()) }
    var minuteText by remember(existing) { mutableStateOf((existing?.let { it.timeMinutes % 60 } ?: 0).toString()) }
    var kind by remember(existing) { mutableStateOf(existing?.kind ?: "جلسه") }
    var repeat by remember(existing) { mutableStateOf(existing?.repeat ?: 0) }
    var reminder by remember(existing) { mutableStateOf(existing?.reminderEnabled ?: true) }

    val kinds = listOf("جلسه", "پیگیری مشتری", "قرار ملاقات", "یادآوری ساده")
    val repeats = listOf("یک‌بار", "روزانه", "هفتگی", "ماهانه")
    val kindIcons = mapOf("جلسه" to "💼", "پیگیری مشتری" to "📞", "قرار ملاقات" to "🤝", "یادآوری ساده" to "⏰")

    val hour = hourText.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val minute = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                IconButton(onClick = onDone) { Icon(Icons.Default.ArrowBack, "بازگشت") }
                Text(
                    if (existing == null) "ایجاد برنامه ✨" else "ویرایش برنامه",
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
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان برنامه", fontFamily = Vazirmatn) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                textStyle = LocalTextStyle.current.copy(fontFamily = Vazirmatn)
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("توضیحات (اختیاری)", fontFamily = Vazirmatn) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                textStyle = LocalTextStyle.current.copy(fontFamily = Vazirmatn)
            )

            // ---------- ساعت ----------
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ساعت یادآوری", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.weight(1f))
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { v -> if (v.length <= 2) hourText = v.filter { it.isDigit() } },
                        modifier = Modifier.width(70.dp),
                        shape = RoundedCornerShape(10.dp),
                        textStyle = LocalTextStyle.current.copy(
                            fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Text("  :  ", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { v -> if (v.length <= 2) minuteText = v.filter { it.isDigit() } },
                        modifier = Modifier.width(70.dp),
                        shape = RoundedCornerShape(10.dp),
                        textStyle = LocalTextStyle.current.copy(
                            fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            }

            // ---------- نوع ----------
            Text("نوع برنامه", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                kinds.forEach { k ->
                    FilterChip(
                        selected = kind == k,
                        onClick = { kind = k },
                        shape = RoundedCornerShape(12.dp),
                        label = { Text("${kindIcons[k]} $k", fontFamily = Vazirmatn, fontSize = 12.sp) }
                    )
                }
            }

            // ---------- تکرار ----------
            Text("تکرار", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeats.forEachIndexed { i, r ->
                    FilterChip(
                        selected = repeat == i,
                        onClick = { repeat = i },
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(r, fontFamily = Vazirmatn, fontSize = 12.sp) }
                    )
                }
            }

            // ---------- یادآوری ----------
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔔", fontSize = 18.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "یادآوری با اعلان",
                        fontFamily = Vazirmatn, fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    scope.launch {
                        val plan = (existing ?: Plan(
                            id = 0, jdn = jdn, title = "", timeMinutes = 0
                        )).copy(
                            jdn = jdn,
                            title = title.trim(),
                            note = note.trim(),
                            timeMinutes = hour * 60 + minute,
                            reminderEnabled = reminder,
                            repeat = repeat,
                            kind = kind
                        )
                        val newId = if (existing == null) db.planDao().insert(plan)
                                    else { db.planDao().update(plan); plan.id }
                        if (reminder) AlarmScheduler.schedule(context, plan.copy(id = newId))
                        onDone()
                    }
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("💾 ذخیره برنامه", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

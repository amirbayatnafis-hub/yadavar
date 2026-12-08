package ir.yadavar.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.launch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.yadavar.app.data.PersianCalendar as Cal
import ir.yadavar.app.data.Plan
import ir.yadavar.app.notify.AlarmScheduler
import java.time.LocalTime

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
    var hour by remember(existing) { mutableStateOf(existing?.let { it.timeMinutes / 60 } ?: 9) }
    var minute by remember(existing) { mutableStateOf(existing?.let { it.timeMinutes % 60 } ?: 0) }
    var kind by remember(existing) { mutableStateOf(existing?.kind ?: "جلسه") }
    var repeat by remember(existing) { mutableStateOf(existing?.repeat ?: 0) }
    var reminder by remember(existing) { mutableStateOf(existing?.reminderEnabled ?: true) }

    val kinds = listOf("جلسه", "پیگیری مشتری", "قرار ملاقات", "یادآوری ساده")
    val repeats = listOf("یک‌بار", "روزانه", "هفتگی", "ماهانه")

    Scaffold(
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                IconButton(onClick = onDone) { Icon(Icons.Default.ArrowBack, "بازگشت") }
                Text(
                    if (existing == null) "ایجاد برنامه" else "ویرایش برنامه",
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان برنامه", fontFamily = Vazirmatn) },
                modifier = Modifier.fillMaxWidth(),
                textStyle = LocalTextStyle.current.copy(fontFamily = Vazirmatn)
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("توضیحات (اختیاری)", fontFamily = Vazirmatn) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                textStyle = LocalTextStyle.current.copy(fontFamily = Vazirmatn)
            )

            // ---------- ساعت ----------
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ساعت یادآوری:", fontFamily = Vazirmatn, fontSize = 14.sp)
                Spacer(Modifier.width(12.dp))
                NumberPickerish(hour, 0, 23, 1, { hour = it }, "ساعت")
                Spacer(Modifier.width(8.dp))
                Text(":", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                NumberPickerish(minute, 0, 55, 5, { minute = it }, "دقیقه")
            }

            // ---------- نوع ----------
            Text("نوع برنامه:", fontFamily = Vazirmatn, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                kinds.forEach { k ->
                    FilterChip(
                        selected = kind == k,
                        onClick = { kind = k },
                        label = { Text(k, fontFamily = Vazirmatn, fontSize = 12.sp) }
                    )
                }
            }

            // ---------- تکرار ----------
            Text("تکرار:", fontFamily = Vazirmatn, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeats.forEachIndexed { i, r ->
                    FilterChip(
                        selected = repeat == i,
                        onClick = { repeat = i },
                        label = { Text(r, fontFamily = Vazirmatn, fontSize = 12.sp) }
                    )
                }
            }

            // ---------- یادآوری ----------
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("یادآوری با اعلان:", fontFamily = Vazirmatn, fontSize = 14.sp,
                    modifier = Modifier.weight(1f))
                Switch(checked = reminder, onCheckedChange = { reminder = it })
            }

            Spacer(Modifier.height(8.dp))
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
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("ذخیره برنامه", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

/** انتخابگر ساده‌ی عدد با دکمه‌های +/- */
@Composable
fun NumberPickerish(value: Int, min: Int, max: Int, step: Int, onChange: (Int) -> Unit, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = {
            val next = value + step
            onChange(if (next > max) min else next)
        }) { Icon(Icons.Default.ChevronRight, "بعدی") }
        Text(
            String.format("%02d", value),
            fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 18.sp
        )
        IconButton(onClick = {
            val prev = value - step
            onChange(if (prev < min) max else prev)
        }) { Icon(Icons.Default.ChevronLeft, "قبلی") }
        Text(label, fontFamily = Vazirmatn, fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

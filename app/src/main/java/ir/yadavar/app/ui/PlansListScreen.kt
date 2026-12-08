package ir.yadavar.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.yadavar.app.data.PersianCalendar as Cal
import ir.yadavar.app.data.Plan

@Composable
fun PlansListScreen(onBack: () -> Unit, onEdit: (Plan) -> Unit) {
    val db = ir.yadavar.app.data.AppDatabase.get(LocalContext.current)
    var plans by remember { mutableStateOf<List<Plan>>(emptyList()) }
    LaunchedEffect(Unit) { plans = db.planDao().all() }

    val today = remember { Cal.todayJdn() }

    Scaffold(
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "بازگشت") }
                Text(
                    "همه برنامه‌ها (${plans.size})",
                    fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 18.sp
                )
            }
        }
    ) { padding ->
        if (plans.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    "هنوز برنامه‌ای ثبت نشده است.",
                    fontFamily = Vazirmatn,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                val grouped = plans.groupBy { it.jdn }
                grouped.entries.sortedBy { it.key }.forEach { (jdn, dayPlans) ->
                    item(key = "header$jdn") {
                        val (jy, jm, jd) = Cal.d2j(jdn)
                        Text(
                            (if (jdn == today) "امروز — " else "") +
                                "$jd ${Cal.jalaliMonthNames[jm - 1]} $jy",
                            fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                            fontSize = 14.sp, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                        )
                    }
                    items(dayPlans, key = { it.id }) { plan ->
                        PlanRow(plan) { onEdit(plan) }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

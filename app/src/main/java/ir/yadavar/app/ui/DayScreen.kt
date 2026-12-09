package ir.yadavar.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.yadavar.app.data.Occasions
import ir.yadavar.app.data.PersianCalendar as Cal
import ir.yadavar.app.data.Plan
import ir.yadavar.app.notify.AlarmScheduler

@Composable
fun DayScreen(jdn: Int, onBack: () -> Unit, onNewPlan: () -> Unit, onEditPlan: (Long) -> Unit) {
    val db = ir.yadavar.app.data.AppDatabase.get(LocalContext.current)
    val context = LocalContext.current
    var plans by remember { mutableStateOf<List<Plan>>(emptyList()) }

    LaunchedEffect(jdn) {
        plans = db.planDao().plansForDay(jdn)
    }

    val (jy, jm, jd) = Cal.d2j(jdn)
    val (hy, hm, hd) = Cal.jdnToHijri(jdn)
    val (gy, gm, gd) = Cal.d2g(jdn)
    val dow = Cal.dayOfWeek(jdn)

    val solarOcc = Occasions.solar.filter { it.first == jm && it.second == jd }.map { it.third }
    val lunarOcc = Occasions.lunar.filter { it.first == hm && it.second == hd }.map { it.third }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewPlan,
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("ایجاد برنامه", fontFamily = Vazirmatn) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "بازگشت") }
                Text(
                    "${Cal.weekDayNames[dow]} $jd ${Cal.jalaliMonthNames[jm - 1]} $jy",
                    fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "قمری: $hd ${Cal.hijriMonthNames[hm - 1]} $hy   |   میلادی: $gd ${Cal.gregorianMonthNames[gm - 1]} $gy",
                fontFamily = Vazirmatn, fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            Column(Modifier.verticalScroll(rememberScrollState())) {
                // ---------- مناسبت‌ها ----------
                if (solarOcc.isNotEmpty() || lunarOcc.isNotEmpty()) {
                    SectionCard("مناسبت‌ها") {
                        solarOcc.forEach {
                            OccasionRow(it, color = MaterialTheme.colorScheme.primary)
                        }
                        lunarOcc.forEach {
                            OccasionRow(it, color = Color(0xFF9C27B0))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // ---------- برنامه‌های روز ----------
                SectionCard("برنامه‌های این روز") {
                    if (plans.isEmpty()) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🗓️", fontSize = 36.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "برنامه‌ای برای این روز ثبت نشده است.",
                                fontFamily = Vazirmatn, fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        plans.forEachIndexed { i, plan ->
                            PlanRow(
                                plan,
                                onClick = { onEditPlan(plan.id) },
                                onOpenLink = {
                                    if (plan.link.isNotBlank()) {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(plan.link))
                                        )
                                    }
                                }
                            )
                            if (i < plans.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(90.dp))
            }
        }
    }
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(6.dp).background(MaterialTheme.colorScheme.primary, CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                title, fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                fontSize = 15.sp, color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
fun OccasionRow(text: String, color: Color) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(text, fontFamily = Vazirmatn, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

@Composable
fun PlanRow(plan: Plan, onClick: () -> Unit, onOpenLink: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ساعت در یک باکس رنگی
        Box(
            Modifier.clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                String.format("%02d:%02d", plan.timeMinutes / 60, plan.timeMinutes % 60),
                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                fontSize = 14.sp, color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(plan.title, fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (plan.note.isNotBlank()) {
                Text(
                    plan.note, fontFamily = Vazirmatn, fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    plan.kind, fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.tertiary
                )
                if (plan.reminderEnabled) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "🔔 " + when (plan.repeat) {
                            1 -> "روزانه"; 2 -> "هفتگی"; 3 -> "ماهانه"; else -> "یک‌بار"
                        },
                        fontFamily = Vazirmatn, fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // ---------- لینک جلسه ----------
            if (plan.link.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenLink?.invoke() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        Icons.Default.Link, null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "ورود به جلسه",
                        fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Icon(Icons.Default.Edit, "ویرایش", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

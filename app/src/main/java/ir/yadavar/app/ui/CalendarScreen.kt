package ir.yadavar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.yadavar.app.data.Occasions
import ir.yadavar.app.data.PersianCalendar as Cal

/** هر روزِ ماه برای گرید تقویم */
data class DayCell(
    val jdn: Int,
    val jd: Int,
    val hijriDay: Int,
    val gregDay: Int,
    val isToday: Boolean,
    val hasPlan: Boolean
)

@Composable
fun CalendarScreen(
    onOpenDay: (Int) -> Unit,
    onOpenPlans: () -> Unit,
    onOpenApps: () -> Unit,
    darkMode: Boolean,
    onToggleTheme: () -> Unit
) {
    val todayJdn = remember { Cal.todayJdn() }
    val (jy0, jm0, jd0) = remember { Cal.d2j(todayJdn) }
    var viewYear by remember { mutableIntStateOf(jy0) }
    var viewMonth by remember { mutableIntStateOf(jm0) }

    val db = ir.yadavar.app.data.AppDatabase.get(LocalContext.current)
    var planDays by remember { mutableStateOf<Set<Int>>(emptySet()) }
    LaunchedEffect(viewYear, viewMonth) {
        val all = db.planDao().all()
        planDays = all.map { it.jdn }.toSet()
    }

    val todayOcc = remember(todayJdn) { Occasions.forDay(todayJdn) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // ایمن از استاتوس‌بار بالا و نوار ناوبری پایین
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(6.dp))

        // ---------- هدر گرادیانی ----------
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(GradStart, GradEnd)))
                .padding(16.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "یادآور 💜",
                        fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                        fontSize = 22.sp, color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    // ---------- دکمه شب/روز ----------
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f),
                        onClick = onToggleTheme
                    ) {
                        Icon(
                            if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (darkMode) "حالت روز" else "حالت شب",
                            tint = Color.White,
                            modifier = Modifier.padding(9.dp).size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.22f),
                        onClick = onOpenApps
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                Icons.Default.Apps, null,
                                tint = Color.White, modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "اپ‌های ما",
                                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold,
                                fontSize = 12.sp, color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f),
                        onClick = onOpenPlans
                    ) {
                        Icon(
                            Icons.Default.List, "همه برنامه‌ها",
                            tint = Color.White,
                            modifier = Modifier.padding(8.dp).size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "${Cal.weekDayNames[Cal.dayOfWeek(todayJdn)]} $jd0 ${Cal.jalaliMonthNames[jm0 - 1]} $jy0",
                    fontFamily = Vazirmatn, fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // ---------- ناوبری ماه ----------
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (viewMonth == 12) { viewYear += 1; viewMonth = 1 } else viewMonth += 1
                }) { Icon(Icons.Default.ChevronRight, "ماه بعد") }

                Text(
                    "${Cal.jalaliMonthNames[viewMonth - 1]} $viewYear",
                    fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )

                IconButton(onClick = {
                    if (viewMonth == 1) { viewYear -= 1; viewMonth = 12 } else viewMonth -= 1
                }) { Icon(Icons.Default.ChevronLeft, "ماه قبل") }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------- روزهای هفته ----------
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEachIndexed { i, name ->
                Text(
                    name,
                    fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    color = if (i == 6) HolidayRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        // ---------- گرید روزها ----------
        val firstJdn = Cal.j2d(viewYear, viewMonth, 1)
        val monthLen = Cal.jalaliMonthLength(viewYear, viewMonth)
        val firstDow = Cal.dayOfWeek(firstJdn)
        val cells = remember(viewYear, viewMonth, planDays) {
            buildList<DayCell?> {
                repeat(firstDow) { add(null) }
                for (d in 1..monthLen) {
                    val jdn = firstJdn + d - 1
                    add(DayCell(
                        jdn = jdn,
                        jd = d,
                        hijriDay = Cal.jdnToHijri(jdn).third,
                        gregDay = Cal.d2g(jdn).third,
                        isToday = jdn == todayJdn,
                        hasPlan = jdn in planDays
                    ))
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(cells) { cell ->
                if (cell == null) {
                    Spacer(Modifier.height(80.dp))
                } else {
                    DayCellView(cell) { onOpenDay(cell.jdn) }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("مناسبت‌های امروز · $jd0 ${Cal.jalaliMonthNames[jm0 - 1]}", fontFamily = Vazirmatn, fontWeight = FontWeight.Bold)
                        if (todayOcc.isEmpty()) Text("برای امروز مناسبتی در فهرست برنامه ثبت نشده است.", fontFamily = Vazirmatn)
                        else todayOcc.forEach { Text("• $it", fontFamily = Vazirmatn) }
                    }
                }
            }
        }
    }
}

@Composable
fun DayCellView(cell: DayCell, onClick: () -> Unit) {
    val dow = Cal.dayOfWeek(cell.jdn)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    when {
                        cell.isToday -> Brush.linearGradient(listOf(GradStart, GradEnd))
                        dow == 6 -> Brush.linearGradient(
                            listOf(HolidayRed.copy(alpha = 0.12f), HolidayRed.copy(alpha = 0.12f))
                        )
                        else -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    },
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "${cell.jd}",
                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                color = when {
                    cell.isToday -> Color.White
                    dow == 6 -> HolidayRed
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${cell.hijriDay}", fontFamily = Vazirmatn, fontSize = 8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "${cell.gregDay}", fontFamily = Vazirmatn, fontSize = 8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(Modifier.height(8.dp), contentAlignment = Alignment.Center) {
            if (cell.hasPlan) {
                Box(Modifier.size(5.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape))
            }
        }
    }
}

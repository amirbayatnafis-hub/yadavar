package ir.yadavar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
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
fun CalendarScreen(onOpenDay: (Int) -> Unit, onOpenPlans: () -> Unit) {
    val todayJdn = remember { Cal.todayJdn() }
    val (jy0, jm0, _) = remember { Cal.d2j(todayJdn) }
    var viewYear by remember { mutableIntStateOf(jy0) }
    var viewMonth by remember { mutableIntStateOf(jm0) }

    val db = ir.yadavar.app.data.AppDatabase.get(LocalContext.current)
    var planDays by remember { mutableStateOf<Set<Int>>(emptySet()) }
    LaunchedEffect(viewYear, viewMonth) {
        val all = db.planDao().all()
        planDays = all.map { it.jdn }.toSet()
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        // ---------- هدر ----------
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "یادآور",
                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 26.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenPlans) {
                Icon(Icons.Default.List, contentDescription = "همه برنامه‌ها")
            }
        }

        // ---------- ناوبری ماه ----------
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // در RTL، اولین آیتم سمت راست است؛ فلش راست = ماه بعد
            IconButton(onClick = {
                if (viewMonth == 12) { viewYear += 1; viewMonth = 1 } else viewMonth += 1
            }) { Icon(Icons.Default.ChevronRight, "ماه بعد") }

            Text(
                "${Cal.jalaliMonthNames[viewMonth - 1]} $viewYear",
                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )

            IconButton(onClick = {
                if (viewMonth == 1) { viewYear -= 1; viewMonth = 12 } else viewMonth -= 1
            }) { Icon(Icons.Default.ChevronLeft, "ماه قبل") }
        }

        // ---------- روزهای هفته ----------
        Row(Modifier.fillMaxWidth()) {
            listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEachIndexed { i, name ->
                Text(
                    name,
                    fontFamily = Vazirmatn, fontSize = 13.sp,
                    color = if (i == 6) HolidayRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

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
                    Spacer(Modifier.height(76.dp))
                } else {
                    DayCellView(cell) { onOpenDay(cell.jdn) }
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
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (cell.isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .border(
                1.5.dp,
                if (cell.isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(
                    if (cell.isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "${cell.jd}",
                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                color = when {
                    cell.isToday -> MaterialTheme.colorScheme.onPrimary
                    dow == 6 -> HolidayRed
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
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
        Box(Modifier.height(7.dp), contentAlignment = Alignment.Center) {
            if (cell.hasPlan) {
                Box(
                    Modifier.size(5.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape)
                )
            }
        }
    }
}

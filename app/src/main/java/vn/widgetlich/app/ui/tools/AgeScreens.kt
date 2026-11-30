package vn.widgetlich.app.ui.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import vn.widgetlich.app.data.AppSettings
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.ui.components.InfoRow
import vn.widgetlich.app.ui.components.SectionCard
import vn.widgetlich.app.ui.components.Stepper
import vn.widgetlich.app.ui.theme.AppColors
import vn.widgetlich.lunar.Age
import vn.widgetlich.lunar.AgeCheck
import vn.widgetlich.lunar.CanChi

private val YEARS = 1930..2030

@Composable
private fun AgeSummary(label: String, year: Int) {
    val age = Age(year)
    Text(
        "$label: ${age.name} (con ${age.animal.lowercase()}) · mệnh ${age.napAm}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Xem tuổi vợ chồng / hợp tác làm ăn. */
@Composable
fun CompatibilityScreen(settings: AppSettings, business: Boolean) {
    var yearA by rememberSaveable { mutableIntStateOf(settings.birthYear ?: 1990) }
    var yearB by rememberSaveable { mutableIntStateOf(if (business) 1985 else 1992) }
    val result = remember(yearA, yearB, business) { AgeCheck.compatibility(Age(yearA), Age(yearB), business) }
    val good = AppColors.lucky()
    val bad = AppColors.holiday()
    val progress by animateFloatAsState(result.score / 10f, tween(700), label = "score")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(title = if (business) "Năm sinh âm lịch" else "Năm sinh âm lịch của hai người") {
            Stepper(if (business) "Bạn" else "Chồng", yearA, YEARS, { yearA = it })
            AgeSummary(if (business) "Bạn" else "Chồng", yearA)
            Stepper(if (business) "Đối tác" else "Vợ", yearB, YEARS, { yearB = it })
            AgeSummary(if (business) "Đối tác" else "Vợ", yearB)
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(AppColors.heroGradient)
                .padding(22.dp),
        ) {
            Text("Mức độ hợp", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${result.score}", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                Text("/10", color = Color.White, fontSize = 22.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
            Box(
                Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                    .background(Color.White.copy(alpha = 0.3f)),
            ) {
                Box(Modifier.fillMaxWidth(progress).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color.White))
            }
            Text(
                result.verdict,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp),
            )
        }

        SectionCard(title = "Chi tiết") {
            result.details.forEach { (score, text) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when {
                            score > 0 -> "✅"
                            score < 0 -> "⚠️"
                            else -> "➖"
                        },
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(
                        text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            score > 0 -> good
                            score < 0 -> bad
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
            Text(
                "Xem theo ngũ hành nạp âm, thiên can và địa chi của năm sinh. Mang tính tham khảo theo quan niệm dân gian.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Xem tuổi làm nhà / cưới hỏi: Kim Lâu, Hoang Ốc, Tam Tai. */
@Composable
fun HouseScreen(settings: AppSettings) {
    val thisYear = remember { LocalDate.now().toDayInfo().lunar.year }
    var birth by rememberSaveable { mutableIntStateOf(settings.birthYear ?: 1990) }
    var year by rememberSaveable { mutableIntStateOf(thisYear) }
    val check = remember(birth, year) { AgeCheck.buildCheck(birth, year) }
    val good = AppColors.lucky()
    val bad = AppColors.holiday()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard(title = "Thông tin") {
            Stepper("Năm sinh (âm)", birth, YEARS, { birth = it })
            AgeSummary("Tuổi", birth)
            Stepper("Năm định làm", year, thisYear..thisYear + 15, { year = it })
            Text(
                "Năm ${CanChi.yearName(year)} · tuổi mụ ${check.ageMu}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(AppColors.heroGradient)
                .padding(22.dp),
        ) {
            Text(
                if (check.isGood) "✅ Năm ${CanChi.yearName(year)} đẹp để làm nhà" else "⚠️ Năm ${CanChi.yearName(year)} nên cân nhắc",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (check.isGood) "Không phạm Kim Lâu, Hoang Ốc, Tam Tai."
                else "Có thể mượn tuổi người khác đứng ra làm nhà.",
                color = Color.White.copy(alpha = 0.85f),
            )
        }

        SectionCard(title = "Chi tiết") {
            InfoRow("Kim Lâu", check.kimLau ?: "Không phạm", valueColor = if (check.kimLau == null) good else bad)
            InfoRow("Hoang Ốc", check.hoangOc, valueColor = if (check.hoangOcBad) bad else good)
            InfoRow("Tam Tai", if (check.tamTai) "Phạm Tam Tai" else "Không phạm", valueColor = if (check.tamTai) bad else good)
            Text(
                "Kim Lâu cũng thường được xem cho tuổi cô dâu khi cưới hỏi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(title = "Các năm tới") {
            (thisYear..thisYear + 9).forEach { y ->
                val c = AgeCheck.buildCheck(birth, y)
                InfoRow(
                    "${CanChi.yearName(y)} ($y)",
                    if (c.isGood) "Tốt" else listOfNotNull(
                        c.kimLau?.substringBefore(" ("),
                        c.hoangOc.takeIf { c.hoangOcBad },
                        "Tam Tai".takeIf { c.tamTai },
                    ).joinToString(", "),
                    valueColor = if (c.isGood) good else bad,
                )
            }
        }
    }
}

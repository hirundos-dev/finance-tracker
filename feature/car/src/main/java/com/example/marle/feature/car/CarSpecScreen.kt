package com.example.marle.feature.car

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.example.marle.data.CarCatalog
import com.example.marle.data.CarWorkSpec
import com.example.marle.data.FluidSpec
import com.example.marle.data.VehicleSpec
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.components.AppHeaderH1
import com.example.marle.core.ui.components.BackIcon
import com.example.marle.core.ui.components.CustomNavigationBar

/**
 * Спецификация пилотной машины: жидкости с допусками и объёмами,
 * регламент работ с нашими и официальными интервалами VW.
 */
@Composable
fun CarSpecScreen(navController: NavController) {
    val spec = CarCatalog.golf5()
    Scaffold(
        containerColor = FinanceTheme.colors.backgroundSurface02,
        topBar = {
            CustomNavigationBar(
                title = stringResource(R.string.car_spec_title),
                leftIcon = { BackIcon() },
                leftAction = { navController.popBackStack() }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = Spacing.md,
                end = Spacing.md,
                top = Spacing.sm,
                bottom = Spacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            item {
                AppHeaderH1(
                    title = "${spec.model} · ${spec.engineTitle}",
                    subtitle = "${stringResource(R.string.car_gearbox)}: ${spec.gearbox}",
                    modifier = Modifier.padding(bottom = Spacing.sm)
                )
            }
            item {
                SectionTitle(stringResource(R.string.car_spec_fluids))
            }
            items(spec.fluids, key = { "fluid_${it.key}" }) { fluid ->
                FluidRow(fluid = fluid)
            }
            item {
                SectionTitle(
                    title = stringResource(R.string.car_spec_works),
                    modifier = Modifier.padding(top = Spacing.md)
                )
            }
            items(spec.works, key = { "work_${it.key}" }) { work ->
                WorkRow(work = work)
            }
        }
    }
}

@Composable
private fun FluidRow(fluid: FluidSpec) {
    Surface(
        color = FinanceTheme.colors.backgroundElevated01,
        shape = RoundedCornerShape(Radius.lg),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = fluid.title,
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textDefault
            )
            Text(
                text = stringResource(R.string.car_spec_volume, fluid.volume, fluid.spec),
                style = FinanceTypography.label2,
                color = FinanceTheme.colors.textSoft
            )
            fluid.note?.let { note ->
                Text(
                    text = note,
                    style = FinanceTypography.body2,
                    color = FinanceTheme.colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun WorkRow(work: CarWorkSpec) {
    Surface(
        color = FinanceTheme.colors.backgroundElevated01,
        shape = RoundedCornerShape(Radius.lg),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = work.title,
                style = FinanceTypography.label1,
                color = FinanceTheme.colors.textDefault
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    text = stringResource(
                        R.string.car_spec_our_interval,
                        intervalText(work.intervalKm, work.intervalMonths)
                    ),
                    style = FinanceTypography.label2,
                    color = FinanceTheme.colors.textSoft
                )
                Text(
                    text = stringResource(
                        R.string.car_spec_official_interval,
                        intervalText(work.officialKm, work.officialMonths)
                    ),
                    style = FinanceTypography.label2,
                    color = FinanceTheme.colors.textMuted
                )
            }
            work.note?.let { note ->
                Text(
                    text = note,
                    style = FinanceTypography.body2,
                    color = FinanceTheme.colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = FinanceTypography.h4,
        color = FinanceTheme.colors.textDefault,
        modifier = modifier
    )
}

/** «8 000 км / 12 мес.», «без интервала» или «на весь срок». */
@Composable
private fun intervalText(km: Int?, months: Int?): String {
    val kmText = km?.let { stringResource(R.string.car_spec_interval_km, formatKm(it)) }
    val monthsText = months?.let { stringResource(R.string.car_spec_interval_months, it) }
    val parts = listOfNotNull(kmText, monthsText)
    return if (parts.isEmpty()) {
        stringResource(R.string.car_spec_no_interval)
    } else {
        parts.joinToString(" / ")
    }
}



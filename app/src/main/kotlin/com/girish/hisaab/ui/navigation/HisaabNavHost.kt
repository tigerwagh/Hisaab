package com.girish.hisaab.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.feature.credits.CreditsRoute
import com.girish.hisaab.feature.debits.DebitsRoute
import com.girish.hisaab.feature.home.HomeNavigator
import com.girish.hisaab.feature.home.HomeRoute
import com.girish.hisaab.feature.insights.InsightsRoute
import com.girish.hisaab.feature.limits.LimitsRoute
import com.girish.hisaab.feature.needsnote.NeedsNoteNavigator
import com.girish.hisaab.feature.needsnote.NeedsNoteRoute
import com.girish.hisaab.feature.phonesetup.PhoneSetupRoute
import com.girish.hisaab.feature.settings.SettingsRoute
import com.girish.hisaab.ui.components.AppIcon
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.theme.Motion

/** How many transactions need a note, shown on the Debits and Credits tabs. */
data class TabBadges(val debits: Int = 0, val credits: Int = 0) {
    fun of(tab: Tab): Int = when (tab) {
        Tab.DEBITS -> debits
        Tab.CREDITS -> credits
        Tab.HOME, Tab.INSIGHTS, Tab.LIMITS -> 0
    }
}

/** Everything after setup: the five tabs, the screens behind them and the sheets on top. */
@Composable
fun HisaabNavHost(badges: TabBadges, target: LaunchTarget?, onTargetHandled: () -> Unit) {
    val navController = rememberNavController()
    val sheets = rememberSheetStack()
    LaunchedEffect(target) {
        if (target != null) {
            navController.open(target, sheets)
            onTargetHandled()
        }
    }
    Scaffold(
        bottomBar = { BottomBar(navController, badges) },
        containerColor = HisaabTheme.colors.background,
    ) { padding -> Screens(navController, sheets, padding) }
    SheetHost(sheets)
}

@Composable
private fun Screens(navController: NavHostController, sheets: SheetStack, padding: PaddingValues) {
    val bottomOnly = PaddingValues(bottom = padding.calculateBottomPadding())
    NavHost(
        navController = navController,
        startDestination = HomeDestination,
        modifier = Modifier.padding(bottomOnly).consumeWindowInsets(bottomOnly),
        enterTransition = { fadeIn(tween(Motion.STANDARD_MS)) },
        exitTransition = { fadeOut(tween(Motion.STANDARD_MS)) },
    ) {
        composable<HomeDestination> { HomeRoute(HomeLinks(navController, sheets)) }
        composable<DebitsDestination> {
            DebitsRoute({ sheets.push(Sheet.Detail(it)) }, { sheets.push(Sheet.AddManual(Direction.DEBIT)) })
        }
        composable<CreditsDestination> {
            CreditsRoute({ sheets.push(Sheet.Detail(it)) }, { sheets.push(Sheet.AddManual(Direction.CREDIT)) })
        }
        composable<InsightsDestination> { InsightsRoute({ sheets.push(Sheet.Detail(it)) }) }
        composable<LimitsDestination> { LimitsRoute() }
        composable<NeedsNoteDestination> { NeedsNoteRoute(NeedsNoteLinks(navController, sheets)) }
        composable<SettingsDestination> {
            SettingsRoute({ navController.popBackStack() }, { navController.openOnce(PhoneSetupDestination) })
        }
        composable<PhoneSetupDestination> { PhoneSetupRoute({ navController.popBackStack() }) }
    }
}

/** Hidden on the screens that have their own back button. */
@Composable
private fun BottomBar(navController: NavHostController, badges: TabBadges) {
    val current = navController.currentBackStackEntryAsState().value?.destination
    val selected = Tab.entries.find { tab -> current?.hasRoute(tab.destination::class) == true } ?: return
    NavigationBar(containerColor = HisaabTheme.colors.background) {
        Tab.entries.forEach { tab ->
            val count = badges.of(tab)
            NavigationBarItem(
                selected = tab == selected,
                onClick = { navController.openTab(tab) },
                icon = {
                    BadgedBox(badge = { if (count > 0) Badge { Text(count.toString()) } }) {
                        val tint = if (tab == selected) HisaabTheme.colors.accent else HisaabTheme.colors.textSecondary
                        AppIcon(tab.icon, null, tint = tint)
                    }
                },
                label = { Text(stringResource(tab.label), style = HisaabTheme.type.caption) },
            )
        }
    }
}

private fun NavHostController.openTab(tab: Tab) = navigate(tab.destination) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private fun NavHostController.openOnce(destination: Any) = navigate(destination) { launchSingleTop = true }

/** Opens what a notification points to. */
private fun NavHostController.open(target: LaunchTarget, sheets: SheetStack) {
    sheets.clear()
    when (target) {
        LaunchTarget.Home -> popBackStack(HomeDestination, inclusive = false)
        LaunchTarget.NeedsNote -> openOnce(NeedsNoteDestination)
        is LaunchTarget.Note -> sheets.show(Sheet.Note(target.txnId))
        is LaunchTarget.Detail -> sheets.show(Sheet.Detail(target.txnId))
        is LaunchTarget.Link -> sheets.show(Sheet.Link(target.creditId))
        is LaunchTarget.Unreadable -> sheets.show(Sheet.EnterSms(target.smsId))
    }
}

private class HomeLinks(private val navController: NavHostController, private val sheets: SheetStack) : HomeNavigator {
    override fun openSettings() = navController.openOnce(SettingsDestination)

    override fun openPhoneSetup() = navController.openOnce(PhoneSetupDestination)

    override fun openNeedsNote() = navController.openOnce(NeedsNoteDestination)

    override fun openLimits() = navController.openTab(Tab.LIMITS)

    override fun openTxn(txnId: Long) = sheets.push(Sheet.Detail(txnId))
}

private class NeedsNoteLinks(private val navController: NavHostController, private val sheets: SheetStack) :
    NeedsNoteNavigator {
    override fun goBack() {
        navController.popBackStack()
    }

    override fun writeNote(txnId: Long) = sheets.push(Sheet.Note(txnId, oneByOne = true))

    override fun enterSms(smsId: Long) = sheets.push(Sheet.EnterSms(smsId))
}

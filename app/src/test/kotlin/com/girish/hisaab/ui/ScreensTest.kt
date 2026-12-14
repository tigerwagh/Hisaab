package com.girish.hisaab.ui

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.feature.debits.DebitsAction
import com.girish.hisaab.feature.debits.DebitsFilter
import com.girish.hisaab.feature.debits.DebitsScreen
import com.girish.hisaab.feature.debits.DebitsUiState
import com.girish.hisaab.feature.home.HomeAction
import com.girish.hisaab.feature.home.HomeScreen
import com.girish.hisaab.feature.home.HomeUiState
import com.girish.hisaab.feature.limits.LimitsAction
import com.girish.hisaab.feature.limits.LimitsScreen
import com.girish.hisaab.feature.limits.LimitsUiState
import com.girish.hisaab.feature.note.NoteAction
import com.girish.hisaab.feature.note.NoteScreen
import com.girish.hisaab.feature.note.NoteUiState
import com.girish.hisaab.ui.components.groupByDay
import com.girish.hisaab.ui.theme.HisaabTheme
import com.girish.hisaab.ui.util.PreviewData
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneOffset

/** What the main screens show, and what a tap sends back. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class ScreensTest {
    @get:Rule val compose = createComposeRule()

    private val home = HomeUiState(
        today = LocalDate.of(2026, 12, 12),
        usage = PreviewData.usage,
        pace = PaceForecast.WillCross(LocalDate.of(2026, 12, 22), Money.ofRupees(320)),
        needsNote = 3,
        recent = listOf(PreviewData.needsNote),
        isLoading = false,
    )

    @Test
    fun home_monthlyLimit_showsSpendPercentAndPace() {
        compose.setContent { HisaabTheme { HomeScreen(home, {}) } }

        compose.onNodeWithText("December").assertIsDisplayed()
        compose.onNodeWithText("of ₹8,000 this month · 80%").assertIsDisplayed()
        compose.onNodeWithText("At this pace (~₹320/day) you'll cross around 22 Dec").assertIsDisplayed()
    }

    @Test
    fun home_needsNoteBanner_opensList() {
        val actions = mutableListOf<HomeAction>()
        compose.setContent { HisaabTheme { HomeScreen(home, actions::add) } }

        compose.onNodeWithText("3 transactions need a note").performClick()

        assertThat(actions).containsExactly(HomeAction.OpenNeedsNote)
    }

    @Test
    fun home_captureBlocked_showsFix() {
        val actions = mutableListOf<HomeAction>()
        compose.setContent { HisaabTheme { HomeScreen(home.copy(isCaptureBlocked = true), actions::add) } }

        compose.onNodeWithText("Capture may be blocked").performClick()

        assertThat(actions).containsExactly(HomeAction.OpenPhoneSetup)
    }

    @Test
    fun debits_filterAndAdd_sendActions() {
        val actions = mutableListOf<DebitsAction>()
        val days = listOf(PreviewData.debit).groupByDay(Direction.DEBIT, ZoneOffset.UTC)
        compose.setContent { HisaabTheme { DebitsScreen(DebitsUiState(days, isLoading = false), actions::add) } }

        compose.onNodeWithText("↩ ₹1,500 back · counts ₹500").assertIsDisplayed()
        compose.onNodeWithText("UPI").performClick()
        compose.onNodeWithContentDescription("Add a payment").performClick()

        assertThat(actions).containsExactly(DebitsAction.SetFilter(DebitsFilter.UPI), DebitsAction.Add).inOrder()
    }

    @Test
    fun note_typedText_sendsChange() {
        val actions = mutableListOf<NoteAction>()
        compose.setContent { HisaabTheme { NoteScreen(NoteUiState(PreviewData.needsNote.txn), actions::add) } }

        compose.onNodeWithText("What was this for?").performTextInput("case")
        compose.onNodeWithText("Save note").performClick()

        assertThat(actions).containsExactly(NoteAction.ChangeText("case"), NoteAction.Save).inOrder()
    }

    @Test
    fun limits_row_opensEditor() {
        val actions = mutableListOf<LimitsAction>()
        compose.setContent { HisaabTheme { LimitsScreen(LimitsUiState(PreviewData.usage), actions::add) } }

        compose.onNodeWithText("Weekly").performClick()

        assertThat(actions).containsExactly(LimitsAction.Edit(PeriodType.WEEK))
    }
}

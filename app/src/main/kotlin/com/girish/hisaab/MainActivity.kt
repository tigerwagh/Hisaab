package com.girish.hisaab

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.girish.hisaab.core.lock.AppLock
import com.girish.hisaab.feature.onboarding.OnboardingRoute
import com.girish.hisaab.ui.components.PrimaryButton
import com.girish.hisaab.ui.navigation.HisaabNavHost
import com.girish.hisaab.ui.navigation.LaunchTarget
import com.girish.hisaab.ui.theme.HisaabTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** The only activity. A FragmentActivity, because the fingerprint prompt needs one. */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject lateinit var appLock: AppLock

    private val viewModel: MainViewModel by viewModels()
    private var target by mutableStateOf<LaunchTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // After a rotation or restart the same intent comes back, and it was already handled.
        if (savedInstanceState == null) target = LaunchTarget.from(intent)
        setContent { HisaabTheme { Content() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        target = LaunchTarget.from(intent)
    }

    override fun onStart() {
        super.onStart()
        appLock.onReturn()
    }

    override fun onStop() {
        super.onStop()
        appLock.onLeave()
    }

    @Composable
    private fun Content() {
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        LaunchedEffect(state.hideInRecents) { hideContent(state.hideInRecents) }
        Surface(Modifier.fillMaxSize(), color = HisaabTheme.colors.background) {
            when (state.screen) {
                MainScreen.LOADING -> Unit

                MainScreen.ONBOARDING -> OnboardingRoute()

                MainScreen.LOCKED -> {
                    LaunchedEffect(Unit) { appLock.ask(this@MainActivity) }
                    LockedScreen { appLock.ask(this@MainActivity) }
                }

                MainScreen.READY -> HisaabNavHost(state.badges, target) { target = null }
            }
        }
    }

    /** Blanks the preview in recent apps, and blocks screenshots. */
    private fun hideContent(hide: Boolean) {
        val flag = WindowManager.LayoutParams.FLAG_SECURE
        if (hide) window.addFlags(flag) else window.clearFlags(flag)
    }
}

@Composable
private fun LockedScreen(onUnlock: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(HisaabTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(HisaabTheme.spacing.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.lock_title),
            color = HisaabTheme.colors.textPrimary,
            style = HisaabTheme.type.title,
        )
        PrimaryButton(stringResource(R.string.lock_unlock), onUnlock)
    }
}

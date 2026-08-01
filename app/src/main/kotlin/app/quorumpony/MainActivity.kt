// SPDX-License-Identifier: Apache-2.0
package app.quorumpony

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.quorumpony.model.BiometricLock
import app.quorumpony.model.CardCheckViewModel
import app.quorumpony.model.QuorumSessionViewModel
import app.quorumpony.ui.CheckCardScreen
import app.quorumpony.ui.HomeScreen
import app.quorumpony.ui.LockScreen
import app.quorumpony.ui.OnboardingScreen
import app.quorumpony.ui.QuorumPonyTheme
import app.quorumpony.ui.SettingsScreen
import app.quorumpony.ui.recover.RecoverResultScreen
import app.quorumpony.ui.recover.RecoverScreen
import app.quorumpony.ui.recover.ScannerScreen
import app.quorumpony.ui.split.ShareDetailScreen
import app.quorumpony.ui.split.SplitInputScreen
import app.quorumpony.ui.split.SplitResultScreen
import app.quorumpony.ui.split.ThresholdPickerScreen

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            QuorumPonyTheme {
                AppRoot(this)
            }
        }
    }
}

/** How long the app may sit in the background before it re-locks (30 s). */
private const val RELOCK_GRACE_MS = 30_000L

/**
 * Process-wide lock state. Deliberately NOT composition state: an activity
 * recreation (language switch, display change, process restore) rebuilds the
 * whole composition, and an unlock flag held in `remember` would reset to
 * locked every time — surfacing the lock screen when the user never left the
 * app. Held here, unlock survives recreation; it still resets when the
 * process dies, which is exactly when re-auth is warranted.
 */
private object LockState {
    var unlocked: Boolean = false
    var leftAt: Long? = null
}

object Routes {
    const val HOME = "home"
    const val SPLIT_INPUT = "split_input"
    const val THRESHOLD = "threshold"
    const val SPLIT_RESULT = "split_result"
    const val SHARE_DETAIL = "share_detail/{index}"
    const val RECOVER = "recover"
    const val RECOVER_RESULT = "recover_result"
    const val CHECK = "check"
    const val SETTINGS = "settings"
    const val SCAN_RECOVER = "scan_recover"
    const val SCAN_CHECK = "scan_check"

    fun shareDetail(index: Int) = "share_detail/$index"
}

@Composable
fun AppRoot(activity: AppCompatActivity) {
    var hasOnboarded by remember { mutableStateOf(Prefs.hasOnboarded(activity)) }
    val requireBiometric = remember { mutableStateOf(Prefs.requireBiometric(activity)) }
    var unlocked by remember {
        mutableStateOf(if (requireBiometric.value) LockState.unlocked else true)
    }
    var authFailed by remember { mutableStateOf(false) }

    // Re-lock after leaving the foreground (only if enabled) — but with a
    // grace period, because on Android the share sheet, the file picker, and
    // permission flows all put the activity through ON_STOP. Locking there
    // would demand re-auth after every PDF export or file import. Only re-lock
    // when the app has actually been away for a while. `leftAt` lives in
    // LockState so an ON_STOP caused by activity recreation doesn't lose it.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (requireBiometric.value) LockState.leftAt = SystemClock.elapsedRealtime()
                }
                Lifecycle.Event.ON_START -> {
                    val t = LockState.leftAt
                    LockState.leftAt = null
                    if (t != null && requireBiometric.value &&
                        SystemClock.elapsedRealtime() - t > RELOCK_GRACE_MS
                    ) {
                        LockState.unlocked = false
                        unlocked = false
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun authenticate() {
        BiometricLock.authenticate(
            activity,
            activity.getString(R.string.app_name),
            activity.getString(R.string.lock_locked),
        ) { success ->
            LockState.unlocked = success
            unlocked = success
            authFailed = !success
        }
    }

    when {
        requireBiometric.value && !unlocked -> {
            LockScreen(failed = authFailed, onUnlock = { authenticate() })
        }

        !hasOnboarded -> {
            OnboardingScreen(onFinished = {
                Prefs.setHasOnboarded(activity, true)
                hasOnboarded = true
            })
        }

        else -> {
            MainNavHost(requireBiometric = requireBiometric, onReplayIntro = {
                Prefs.setHasOnboarded(activity, false)
                hasOnboarded = false
            })
        }
    }
}

@Composable
private fun MainNavHost(
    requireBiometric: androidx.compose.runtime.MutableState<Boolean>,
    onReplayIntro: () -> Unit,
) {
    val navController = rememberNavController()
    val session: QuorumSessionViewModel = viewModel()
    val check: CardCheckViewModel = viewModel()

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onSplit = { navController.navigate(Routes.SPLIT_INPUT) },
                onRecover = { navController.navigate(Routes.RECOVER) },
                onCheck = { navController.navigate(Routes.CHECK) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.SPLIT_INPUT) {
            SplitInputScreen(
                session = session,
                onNext = { navController.navigate(Routes.THRESHOLD) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.THRESHOLD) {
            ThresholdPickerScreen(
                session = session,
                onSplitDone = { navController.navigate(Routes.SPLIT_RESULT) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SPLIT_RESULT) {
            SplitResultScreen(
                session = session,
                onShareDetail = { index -> navController.navigate(Routes.shareDetail(index)) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SHARE_DETAIL) { backStackEntry ->
            val index = backStackEntry.arguments?.getString("index")?.toIntOrNull() ?: 1
            val share = session.generatedShares.firstOrNull { it.index == index }
            if (share != null) {
                ShareDetailScreen(
                    share = share,
                    label = session.displayLabel,
                    onBack = { navController.popBackStack() },
                )
            }
        }
        composable(Routes.RECOVER) {
            RecoverScreen(
                session = session,
                onScan = { navController.navigate(Routes.SCAN_RECOVER) },
                onRecovered = { navController.navigate(Routes.RECOVER_RESULT) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.RECOVER_RESULT) {
            RecoverResultScreen(
                session = session,
                onDone = {
                    session.resetRecover()
                    navController.popBackStack(Routes.HOME, inclusive = false)
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.CHECK) {
            CheckCardScreen(
                check = check,
                onScan = { navController.navigate(Routes.SCAN_CHECK) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SCAN_RECOVER) {
            ScannerScreen(
                onFound = { code ->
                    navController.popBackStack()
                    session.addScanned(code)
                    // Event-based navigation: if this was the Kth card, go to
                    // the result now. (The Recover screen can't watch for this
                    // itself — it isn't composed while the scanner is up.)
                    if (session.isRecovered) {
                        navController.navigate(Routes.RECOVER_RESULT)
                    }
                },
                onClose = { navController.popBackStack() },
            )
        }
        composable(Routes.SCAN_CHECK) {
            ScannerScreen(
                onFound = { code ->
                    navController.popBackStack()
                    check.addScanned(code)
                },
                onClose = { navController.popBackStack() },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                requireBiometric = requireBiometric,
                onReplayIntro = onReplayIntro,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

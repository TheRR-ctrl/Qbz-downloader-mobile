package com.qbdlx.lyrics

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.*

/**
 * An extra Android Auto screen, "Q Lyrics", beside the music list (LyricsBrowserService, which stays as it is): four rows
 * with the previous line, the one being sung and the next two. Sideloaded apps only show up with Android Auto's developer
 * mode and "Unknown sources"; whether this screen shows at all next to the music list is still to be tried in the car.
 */
class LyricsCarAppService : CarAppService() {
    // Not published on the Play Store, so any Android Auto host may connect.
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = LyricsPaneScreen(carContext)
    }
}

/**
 * The four-row lyrics pane. Android Auto allows only a few new screens per task, and a pane counts as the same screen only
 * while its title, its number of rows and each row's big title stay the same; so those never change (CarView.PANE_TITLES)
 * and the lyrics go in the rows' small text. The screen is redrawn only when that text changes.
 */
class LyricsPaneScreen(carContext: CarContext) : Screen(carContext) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var shown: List<List<String>> = emptyList()

    init {
        Tracker.start(carContext)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                scope.launch {
                    while (isActive) {
                        val now = current()
                        if (now != shown) { shown = now; invalidate() }
                        delay(150)
                    }
                }
            }
            override fun onStop(owner: LifecycleOwner) { scope.coroutineContext.cancelChildren() }
            override fun onDestroy(owner: LifecycleOwner) { scope.cancel() }
        })
    }

    private fun current() = CarView.pane(Tracker.state.value, Tracker.positionMs() + Tracker.carLeadMs, Tracker.translations.value)

    override fun onGetTemplate(): Template {
        val rows = current().also { shown = it }
        val pane = Pane.Builder()
        CarView.PANE_TITLES.forEachIndexed { i, title ->
            val row = Row.Builder().setTitle(title)
            rows.getOrNull(i).orEmpty().take(2).forEach { row.addText(it) }
            pane.addRow(row.build())
        }
        return PaneTemplate.Builder(pane.build()).setTitle("Q Lyrics").setHeaderAction(Action.APP_ICON).build()
    }
}

package com.foldcalendar.app

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.foldcalendar.app.data.CalendarStore
import com.foldcalendar.app.data.PageStore
import com.foldcalendar.app.data.Prefs
import com.foldcalendar.app.ui.BookScreen
import com.foldcalendar.app.ui.C
import com.foldcalendar.app.ui.CoverScreen
import com.foldcalendar.app.ui.FoldCalendarTheme
import com.foldcalendar.app.ui.PAPERS
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    private val scope = MainScope()
    private lateinit var prefs: Prefs
    private lateinit var events: CalendarStore
    private lateinit var pages: PageStore
    private var jump by mutableStateOf<LocalDate?>(null)

    private val permission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        events.start()
        // Android stops asking after two refusals; then only the system settings help.
        if (r.isNotEmpty() && r.values.any { !it } && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR) && asked)
            runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))) }
        asked = true
    }
    private var asked = false

    private fun grant() = permission.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(applicationContext); pages = PageStore(applicationContext); events = CalendarStore(applicationContext, prefs, scope)
        if (savedInstanceState == null) handle(intent)
        setContent {
            val night = isSystemInDarkTheme() && prefs.autoNight
            val paper = if (night) PAPERS.last() else PAPERS[prefs.paper.coerceIn(PAPERS.indices)]
            C.p = paper
            // Saved only as "opened", so the cover shows once per start and stays away when the phone is folded.
            var open by rememberSaveable { mutableStateOf(!prefs.showCover) }
            var closing by remember { mutableStateOf(false) }
            LaunchedEffect(jump) { if (jump != null) open = true }
            val cover = !open
            LaunchedEffect(paper, cover) {
                val bar = if (paper.dark || cover) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
            }
            LaunchedEffect(open) { if (open && !events.granted && !asked) grant() }
            FoldCalendarTheme {
                Box(Modifier.fillMaxSize()) {
                    BookScreen(prefs, events, pages, jump, { jump = null }, ::grant, onClose = { if (prefs.showCover) { closing = true; open = false } else finish() })
                    if (cover) {
                        BackHandler { finish() }
                        CoverScreen(LocalDate.now().year, prefs.owner, prefs.coverColor, prefs.bandColor, closing) { closing = false; open = true }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); handle(intent) }
    override fun onStart() { super.onStart(); events.start() }
    override fun onDestroy() { events.close(); scope.cancel(); super.onDestroy() }

    private fun handle(i: Intent) {
        if (i.action != Intent.ACTION_VIEW) return
        val ms = i.data?.lastPathSegment?.toLongOrNull() ?: return
        jump = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
    }
}

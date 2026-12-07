package tv.cleanyour.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import tv.cleanyour.android.platform.AndroidCredentialGate
import tv.cleanyour.core.flows.resolveStart
import tv.cleanyour.ui.design.theme.CytTheme

// Not exported. The original Angel tabs open individual tools, not a second app or profile.
class CleanFeatureActivity : ComponentActivity() {
    private val graph get() = (application as CytApplication).graph

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AngelLanguage.context(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        // Always dark (D-W8-27): light icons on transparent bars whatever the phone's own mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        graph.credentialGate.attach(this)
        setContent {
            // D-W8-27: 0.1 is always the dark, black-and-glass design (mockups, DESIGN-SYSTEM 2),
            // whatever the phone's own mode. The light tokens stay in :ui:design, unused.
            CytTheme(darkTheme = true) {
                var start by remember { mutableStateOf<Dest?>(null) }
                LaunchedEffect(Unit) {
                    graph.tvs.load()
                    val saved = graph.tvs.tvs.value
                    val targeted = saved.firstOrNull { it.id.value == intent.getStringExtra("angel_tv") }
                        ?: saved.singleOrNull()
                    val tvId = targeted?.id?.value
                    val requested = intent.getStringExtra("angel_tool")
                    val resolved = resolveStart(saved, graph.seams.journal)
                    start = when {
                        requested == "appsettings" -> Dest.AppSettings
                        resolved is tv.cleanyour.core.flows.StartDestination.ResumeRun -> startKey(resolved)
                        requested == "setup" -> if (resolved is tv.cleanyour.core.flows.StartDestination.ContinueSetup) startKey(resolved) else Dest.Setup(tvId)
                        tvId == null -> Dest.Manage()
                        requested == "restore" -> Dest.Restore(tvId)
                        requested == "leftovers" -> Dest.Leftovers(tvId)
                        requested == "switchedoff" -> Dest.SwitchedOff(tvId)
                        requested == "home" -> Dest.Home(tvId)
                        requested == "modules" && graph.store.rules.addOns -> Dest.Modules(tvId)
                        requested == "tvsettings" -> Dest.TvSettings(tvId)
                        else -> Dest.Manage(tvId)
                    }
                }
                val destination = start
                if (destination == null) Box(Modifier.fillMaxSize().background(CytTheme.colors.bg))
                else AppRoot(graph, destination, onExit = ::finish, inAngelTool = true)
            }
        }
    }


    override fun onDestroy() {
        graph.credentialGate.attach(null)
        super.onDestroy()
    }

    // API 28's keyguard confirm-credential screen (AndroidCredentialGate).
    @Deprecated("Activity result API is used everywhere else; the keyguard intent needs this on API 28")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AndroidCredentialGate.REQUEST_CONFIRM) graph.credentialGate.onConfirmCredentialResult(resultCode == RESULT_OK)
    }

    companion object {
        @JvmStatic fun intent(context: Context, tool: String, tvId: String?): Intent =
            Intent(context, CleanFeatureActivity::class.java).putExtra("angel_tool", tool).putExtra("angel_tv", tvId)
    }
}

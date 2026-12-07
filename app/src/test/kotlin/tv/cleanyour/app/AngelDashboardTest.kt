package tv.cleanyour.app

import android.app.Application
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.ConscryptMode(org.robolectric.annotation.ConscryptMode.Mode.OFF)
@Config(sdk = [35], application = Application::class, qualifiers = "en-rUS-w360dp-h720dp")
class AngelDashboardTest {
    private fun View.widgets(): Sequence<View> = sequence {
        yield(this@widgets)
        if (this@widgets is ViewGroup) for (i in 0 until childCount) yieldAll(getChildAt(i).widgets())
    }

    @Test fun angelTabsAndCleanupEntryStayOnTheSamePortugueseHome() {
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val root = a.window.decorView
        fun text(label: String) = root.widgets().filterIsInstance<TextView>().first { it.text.toString().startsWith(label) }
        fun tapTab(label: String) { (text(label).parent as View).performClick() }
        assertEquals("pt-BR", a.resources.configuration.locales[0].toLanguageTag())
        text("Visão geral")
        text("Revisão guiada")
        tapTab("Temas")
        text("Personalize sua TV")
        text("Cinema")
        text("Instalar launcher opcional")
        tapTab("Ajustes")
        text("Habilitar alterações avançadas")
        text("Português")
        text("Desconectar")
        tapTab("TV")
        text("Gerenciar TV")
        text("Backup e restauração da limpeza")
        tapTab("Início")
        text("Configuração e limpeza da TV").performClick()
        val tool = shadowOf(a).nextStartedActivity
        assertEquals(CleanFeatureActivity::class.java.name, tool.component?.className)
        assertEquals("setup", tool.getStringExtra("angel_tool"))
    }

    @Test fun welcomeAndWifiMessagesArePortugueseEvenWithEnglishSystem() {
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertEquals("Sua TV, organizada.", a.getString(tv.cleanyour.feature.connect.R.string.welcome_title))
        assertEquals("Começar", a.getString(tv.cleanyour.feature.connect.R.string.welcome_start))
        assertTrue(a.getString(tv.cleanyour.feature.connect.R.string.stop_wrong_network_off_body).startsWith("O Wi-Fi está desligado"))
    }
}

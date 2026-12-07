package tv.cleanyour.app

import android.content.Context
import android.content.Intent
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tv.cleanyour.core.engine.RunState
import tv.cleanyour.core.model.RawShell
import tv.cleanyour.core.model.Sha256
import tv.cleanyour.core.model.ShellLine
import tv.cleanyour.core.model.TvId
import tv.cleanyour.core.session.ExecSpec
import tv.cleanyour.core.session.InstallOutcome
import tv.cleanyour.core.session.SessionHold
import tv.cleanyour.core.session.TvSession

/**
 * The original Angel utilities use the selected TV and the authenticated session of the main app.
 * This bridge is private to this APK: it receives only fixed commands and validated arguments
 * from Angel's existing TvConnection methods, never shell text from an Intent or an input field.
 */
class AngelDeviceTool private constructor(
    private val graph: AppGraph,
    private val tvId: TvId,
    private val session: TvSession,
    private val hold: SessionHold,
    private val cacheDir: java.io.File,
    val tvName: String,
) : AutoCloseable {
    fun isConnected(): Boolean = graph.access.live(tvId) === session
    fun ensureCanChange() = runBlocking(Dispatchers.IO) {
        check(graph.access.live(tvId) === session) { "TV desconectada. Volte ao início e reconecte a TV." }
        val state = graph.engine.runState(tvId).value
        check((state is RunState.Idle || state is RunState.Finished) && graph.journal.openRuns(tvId).isEmpty()) {
            "Já há uma alteração em andamento. Conclua ou restaure antes de fazer outra alteração."
        }
    }

    @OptIn(RawShell::class)
    fun execute(approved: String): String = runBlocking(Dispatchers.IO) {
        check(graph.access.live(tvId) === session) { "TV desconectada. Volte ao início e reconecte a TV." }
        val output = session.exec(ShellLine(approved), ExecSpec())
        check(!output.truncated) { "Resposta incompleta da TV." }
        // getprop, settings and the other diagnostic callers interpret their own stdout when possible.
        if (output.exit != 0 && output.stdout.isBlank()) error(output.stderr.trim().take(256).ifBlank { "Comando indisponível nesta TV." })
        output.stdout.trim()
    }

    fun restart() {
        ensureCanChange()
        runBlocking(Dispatchers.IO) { session.reboot() }
    }

    fun install(input: InputStream) {
        ensureCanChange()
        val limit = 256L * 1024 * 1024
        val file = java.io.File.createTempFile("angel-tv-", ".apk", cacheDir)
        try {
            val md = java.security.MessageDigest.getInstance("SHA-256")
            var size = 0L
            file.outputStream().use { output ->
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    size += n
                    require(size <= limit) { "O APK ultrapassa 256 MB." }
                    md.update(buffer, 0, n)
                    output.write(buffer, 0, n)
                }
            }
            val sha = Sha256(md.digest().joinToString("") { "%02x".format(it) })
            runBlocking(Dispatchers.IO) {
                val blob = file.inputStream().use { graph.blobs.put(sha, it, size) }
                check(graph.access.live(tvId) === session) { "TV desconectada." }
                when (val r = session.installStream(blob, size)) {
                    InstallOutcome.Installed -> Unit
                    is InstallOutcome.Failed -> error("A TV recusou a instalação: ${r.code}.")
                }
            }
        } finally {
            file.delete()
        }
    }

    override fun close() = hold.close()

    companion object {
        data class LinkedTv(val id: String, val name: String)

        @JvmStatic fun loadChoices(application: CytApplication, consumer: java.util.function.Consumer<List<LinkedTv>>) {
            val graph = application.graph
            graph.scope.launch {
                val tvs = withContext(Dispatchers.IO) {
                    graph.tvs.load()
                    graph.tvs.tvs.value.map { LinkedTv(it.id.value, it.nickname) }
                }
                consumer.accept(tvs)
            }
        }

        private val kinds = setOf("diagnostics", "apps", "performance", "themes")

        internal fun intent(context: Context, id: TvId, kind: String) =
            Intent(context, com.angel.optimizer.DeviceToolActivity::class.java)
                .putExtra("tv_id", id.value).putExtra("tool", kind)

        @JvmStatic fun authorizedKind(kind: String?): Boolean = kind in kinds

        @JvmStatic fun open(application: CytApplication, id: String?): AngelDeviceTool {
            val tvId = TvId(requireNotNull(id))
            val graph = application.graph
            val tv = graph.tvs.tvs.value.firstOrNull { it.id == tvId } ?: error("Selecione uma TV na tela inicial.")
            val session = runBlocking(Dispatchers.IO) { graph.access.quiet(tvId) }
                ?: error("Volte ao início e reconecte a TV.")
            check(session.tvId == tvId)
            return AngelDeviceTool(graph, tvId, session, session.hold(), application.cacheDir, tv.nickname)
        }
    }
}

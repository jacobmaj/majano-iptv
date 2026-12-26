package com.majano.iptv

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

// Actualización dentro de la app: lee version.json del último release de GitHub, baja el APK, verifica y abre el instalador
object Updater {
    const val BASE = "https://github.com/jacobmaj/majano-iptv/releases/latest/download"

    fun current(ctx: Context) = PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0))
    fun currentName(ctx: Context): String = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""

    fun check(ctx: Context): Triple<Long, String, String>? = runCatching {
        val c = URL("$BASE/version.json").openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 10000
        val o = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        val v = o.getLong("versionCode")
        if (v > current(ctx)) Triple(v, o.optString("versionName"), o.optString("sha256")) else null
    }.getOrNull()

    fun download(ctx: Context, sha: String, prog: (Int) -> Unit): File {
        val f = File(File(ctx.cacheDir, "updates").apply { mkdirs() }, "majano-iptv.apk")
        val c = URL("$BASE/majano-iptv.apk").openConnection() as HttpURLConnection
        c.connectTimeout = 15000; c.readTimeout = 30000
        val len = c.contentLength
        c.inputStream.use { i -> f.outputStream().use { o ->
            val b = ByteArray(65536); var n: Int; var t = 0L
            while (i.read(b).also { n = it } > 0) { o.write(b, 0, n); t += n; if (len > 0) prog((t * 100 / len).toInt()) }
        } }
        if (sha.isNotEmpty()) {
            val d = MessageDigest.getInstance("SHA-256")
            f.inputStream().use { i -> val b = ByteArray(65536); var n: Int; while (i.read(b).also { n = it } > 0) d.update(b, 0, n) }
            if (!d.digest().joinToString("") { "%02x".format(it) }.equals(sha, true)) { f.delete(); throw IllegalStateException("Suma de verificación incorrecta") }
        }
        return f
    }

    fun install(ctx: Context, f: File): Boolean {
        if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
            runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))) }
            return false
        }
        val u = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fp", f)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }
}

@Composable
fun UpdateDialog(info: Triple<Long, String, String>, close: () -> Unit) {
    val ctx = LocalContext.current
    val sc = rememberCoroutineScope()
    var p by remember { mutableStateOf(-1) }
    var msg by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    Dialog(onDismissRequest = { if (p < 0) close() }) {
        LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
        Column(Modifier.clip(RoundedCornerShape(20.dp)).background(Ui.s1).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Nueva versión ${info.second}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ui.goldL)
            Text(if (p >= 0) "Descargando… $p%" else msg.ifEmpty { "¿Descargar e instalar? Tus datos se conservan." }, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryBtn(if (p >= 0) "Descargando…" else "Actualizar", Modifier.focusRequester(fr)) {
                    if (p < 0) {
                        p = 0; msg = ""
                        sc.launch {
                            val r = withContext(Dispatchers.IO) { runCatching { Updater.download(ctx, info.third) { p = it } } }
                            p = -1
                            val f = r.getOrNull()
                            msg = if (f == null) "No se pudo descargar o la verificación falló. Intenta de nuevo." else if (Updater.install(ctx, f)) "" else "Activa «instalar apps desconocidas» para Majano IPTV y pulsa Actualizar otra vez."
                        }
                    }
                }
                Chip("Más tarde") { if (p < 0) close() }
            }
        }
    }
}

@file:OptIn(ExperimentalFoundationApi::class)

package com.majano.iptv

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun Login(st: Store, canCancel: Boolean, ok: (Api) -> Unit, cancel: () -> Unit) {
    val ctx = LocalContext.current
    var url by remember { mutableStateOf("") }
    var u by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val sc = rememberCoroutineScope()
    BackHandler(enabled = canCancel) { cancel() }
    Box(Modifier.fillMaxSize().background(Ui.bg), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(24.dp)).background(Ui.s1).padding(24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(painterResource(R.drawable.logo), null, Modifier.size(88.dp))
            Text("MAJANO", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Ui.acc)
            Text(if (canCancel) "Agregar proveedor" else "Conecta tu proveedor IPTV", fontSize = 14.sp, color = Ui.dim)
            OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text("Enlace (http://url:puerto) o lista M3U") }, singleLine = true)
            OutlinedTextField(u, { u = it }, Modifier.fillMaxWidth(), label = { Text("Usuario (vacío si es lista M3U)") }, singleLine = true)
            OutlinedTextField(p, { p = it }, Modifier.fillMaxWidth(), label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
            if (err.isNotEmpty()) Text(err, color = Ui.err, fontSize = 13.sp)
            PrimaryBtn(if (busy) "Conectando…" else "ENTRAR", Modifier.fillMaxWidth()) {
                if (!busy && url.isNotBlank()) {
                    busy = true; err = ""
                    sc.launch {
                        val api = Api(url, u, p, File(ctx.cacheDir, "tmp"))
                        val r = withContext(Dispatchers.IO) { runCatching { api.auth() } }
                        busy = false
                        if (r.getOrNull() == true) { st.addProfile(url.trim(), u.trim(), p); ok(mk(ctx, st.profile!!)) }
                        else err = if (r.isFailure) "No se pudo conectar: ${r.exceptionOrNull()?.message}" else "Usuario o contraseña incorrectos"
                    }
                }
            }
            if (canCancel) Chip("Cancelar", onClick = cancel)
        }
    }
}

@Composable
fun Tile(title: String, sub: String, m: Modifier, compact: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(m.height(if (compact) 92.dp else 100.dp).tv(shape, onClick = onClick)
        .background(Brush.linearGradient(listOf(Color(0x9A1B5E43), Color(0xB3082418))))
        .border(1.dp, Ui.gold.copy(alpha = 0.60f), shape).padding(14.dp)) {
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(title, fontSize = if (compact) 16.sp else 24.sp, fontWeight = FontWeight.Bold, color = Ui.goldL)
            if (!compact) Text(sub, fontSize = 12.sp, color = Color(0xCCFFFFFF))
        }
    }
}

@Composable
fun WideCard(x: Item, name: String, prog: Float, onClick: () -> Unit) {
    Box(Modifier.width(230.dp).height(130.dp).tv(RoundedCornerShape(14.dp), onClick = onClick).background(Ui.s2)) {
        Logo(x, Modifier.fillMaxSize(), if (x.kind == "live") ContentScale.Fit else ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000)))))
        Text(name, Modifier.align(Alignment.BottomStart).padding(10.dp).padding(bottom = if (prog > 0f) 6.dp else 0.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (prog > 0f) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.dp).background(Color(0x66000000))) {
            Box(Modifier.fillMaxWidth(prog).fillMaxHeight().background(Ui.acc))
        }
    }
}

@Composable
fun ExpiryPill(a: Account?) {
    if (a == null) return
    val now = System.currentTimeMillis() / 1000
    val exp = a.exp
    val (txt, col) = when {
        exp == null || exp <= 0L -> "Sin vencimiento" to Ui.gold
        exp <= now -> "Cuenta vencida" to Ui.err
        else -> {
            val days = ((exp - now) / 86400).toInt()
            val date = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(exp * 1000))
            (if (days == 0) "Vence hoy ($date)" else "Vence en $days días · $date") to (if (days <= 3) Ui.err else if (days <= 15) Color(0xFFFFC857) else Color(0xFF3DDC6B))
        }
    }
    Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xAA000000)).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(col))
        Text(txt + (if (a.max > 0) "  ·  ${a.active}/${a.max} conexiones" else "") + (if (a.trial) "  ·  prueba" else ""), fontSize = 12.sp, color = Ui.txt, maxLines = 1)
    }
}

// Clasificaciones del proveedor sobre el fondo del inicio: tocar una abre el listado directamente en esa clasificación
@Composable
fun CatRowHome(title: String, kind: String, a: Api, st: Store, openCat: (String, String) -> Unit) {
    val cats by produceState<Map<String, String>?>(null, kind) { value = withContext(Dispatchers.IO) { runCatching { a.categories(kind) }.getOrNull() ?: emptyMap() } }
    val c = cats
    val hide = remember(kind) { st.hidden(kind) }
    val list = remember(c) { (c ?: emptyMap()).entries.filter { it.key !in hide && !(st.parental && ADULT.containsMatchIn(it.value)) }.toList() }
    if (c != null && list.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(4.dp).height(16.dp).background(Ui.gold))
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ui.goldL)
        }
        if (c == null) Text("Cargando clasificaciones…", fontSize = 12.sp, color = Ui.dim)
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list) { e -> Chip(e.value.ifEmpty { "Sin grupo" }) { openCat(kind, e.key) } }
        }
    }
}

@Composable
fun HomeSection(title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(4.dp).height(16.dp).background(Ui.gold))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ui.goldL)
    }
}

// Tarjeta compacta de "Continuar viendo" y "Favoritos": imagen, nombre y barra de avance
@Composable
fun HomeCard(x: Item, name: String, prog: Float, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(Modifier.width(176.dp).height(104.dp).tv(shape, onClick = onClick).background(Color(0xB30A1F16)).border(1.dp, Ui.gold.copy(alpha = 0.40f), shape)) {
        if (x.kind == "live") Box(Modifier.fillMaxSize().padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 34.dp), contentAlignment = Alignment.Center) {
            Logo(x, Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color(0x14FFFFFF)).padding(4.dp))
        } else Logo(x, Modifier.fillMaxSize(), ContentScale.Crop)
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6020A06)))).padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Ui.goldL, modifier = Modifier.padding(top = 10.dp))
        }
        if (prog > 0f) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x66FFFFFF))) {
            Box(Modifier.fillMaxWidth(prog).fillMaxHeight().background(Ui.gold))
        }
    }
}

@Composable
fun Home(st: Store, a: Api, open: (String) -> Unit, resume: (Item) -> Unit, search: () -> Unit, settings: () -> Unit, reload: () -> Unit) {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val compact = cfg.screenWidthDp < 600
    val land = cfg.screenWidthDp >= cfg.screenHeightDp
    val sc0 = rememberCoroutineScope()
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    val rec = remember { st.recent(12).filter { !(st.parental && (ADULT.containsMatchIn(it.name) || it.cat in a.adultIds(it.kind))) } }
    val favs = remember { st.favsAll().filter { !(st.parental && (ADULT.containsMatchIn(it.name) || it.cat in a.adultIds(it.kind))) } }
    val acct by produceState<Account?>(null, a) { value = withContext(Dispatchers.IO) { runCatching { a.account() }.getOrNull() } }
    LaunchedEffect(acct) {
        val e = acct?.exp
        if (e != null && e > 0) {
            val days = (e - System.currentTimeMillis() / 1000) / 86400
            if (days in 0..7) Toast.makeText(ctx, "Tu cuenta del proveedor vence en $days días", Toast.LENGTH_LONG).show()
        }
    }
    // Actualizar contenido: borra lo guardado y vuelve a pedir todo al proveedor la próxima vez que se abre cada sección
    val refresh: () -> Unit = {
        Toast.makeText(ctx, "Actualizando contenido del proveedor…", Toast.LENGTH_SHORT).show()
        sc0.launch {
            withContext(Dispatchers.IO) { a.clearCache() }
            Toast.makeText(ctx, "Listo: se descargará lo nuevo al abrir Live, Películas o Series", Toast.LENGTH_LONG).show()
            reload()
        }
    }
    Box(Modifier.fillMaxSize().background(Ui.bg)) {
        Image(painterResource(if (land) R.drawable.bg_home_land else R.drawable.bg_home_port), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x10000000), Color(0x66020A06)))))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (compact) 14.dp else 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { ExpiryPill(acct) }
                if (!compact) Chip("↻ Actualizar contenido", onClick = refresh)
                Chip("Buscar", onClick = search)
                Chip("⚙ Ajustes", onClick = settings)
            }
            if (compact) Row(Modifier.horizontalScroll(rememberScrollState())) { Chip("↻ Actualizar contenido", onClick = refresh) }
            Spacer(Modifier.height(if (compact) 4.dp else 40.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile("Live TV", "Canales en vivo", Modifier.weight(1.2f).focusRequester(fr), compact) { open("live") }
                Tile("Películas", "Cine y estrenos", Modifier.weight(1f), compact) { open("movie") }
                Tile("Series", "Temporadas y capítulos", Modifier.weight(1f), compact) { open("series") }
            }
            Spacer(Modifier.height((cfg.screenHeightDp * (if (land) 0.25f else 0.30f)).dp))   // deja ver el emblema del fondo
            if (rec.isNotEmpty()) {
                HomeSection("Continuar viendo")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(rec) { x -> HomeCard(x, st.nameOf(x), st.progressOf(x)) { resume(x) } } }
            }
            if (favs.isNotEmpty()) {
                HomeSection("Favoritos")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(favs) { x -> HomeCard(x, st.nameOf(x), 0f) { resume(x) } } }
            }
        }
    }
}

@Composable
fun SearchScreen(api: Api, st: Store, back: () -> Unit, pick: (Item) -> Unit) {
    BackHandler { back() }
    var q by remember { mutableStateOf("") }
    val voice = rememberVoice { q = it }
    val all by produceState<List<Item>?>(null) {
        value = withContext(Dispatchers.IO) { runCatching { listOf("live", "movie", "series").flatMap { k -> api.catalog(k).second } }.getOrNull() ?: emptyList() }
    }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(200); runCatching { fr.requestFocus() } }
    val res = remember(all, q) {
        val src = all
        if (src == null || q.length < 2) emptyList()
        else src.filter { it.name.contains(q, true) && !(st.parental && (ADULT.containsMatchIn(it.name) || it.cat in api.adultIds(it.kind))) }.take(120)
    }
    Column(Modifier.fillMaxSize().background(Ui.bg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("‹ Volver", onClick = back)
            OutlinedTextField(q, { q = it }, Modifier.weight(1f).focusRequester(fr), placeholder = { Text("Buscar canales, películas y series…") }, singleLine = true)
            Chip("Voz", onClick = voice)
        }
        when {
            all == null -> Text("Cargando catálogos…", color = Ui.dim)
            q.length < 2 -> Text("Escribe al menos 2 letras", color = Ui.dim)
            res.isEmpty() -> Text("Sin resultados", color = Ui.dim)
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(res) { x ->
                    Row(Modifier.fillMaxWidth().tv(RoundedCornerShape(12.dp)) { pick(x) }.background(Ui.s1).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Logo(x, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                        Text(x.name, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(when (x.kind) { "live" -> "Canal"; "movie" -> "Película"; else -> "Serie" }, fontSize = 12.sp, color = Ui.acc)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(4.dp).height(16.dp).background(Ui.gold))
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ui.goldL)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
fun SettingsScreen(st: Store, a: Api, profiles: List<Profile>, act: Int, pick: (Int) -> Unit, add: () -> Unit, remove: () -> Unit,
                   imported: () -> Unit, checkUpdate: () -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current
    val sc0 = rememberCoroutineScope()
    BackHandler { back() }
    var ext by remember { mutableStateOf(st.external) }
    var par by remember { mutableStateOf(st.parental) }
    var th by remember { mutableStateOf(st.theme) }
    var oled by remember { mutableStateOf(st.oled) }
    var sc by remember { mutableStateOf(st.uiScale) }
    var saver by remember { mutableStateOf(st.saver) }
    var direct by remember { mutableStateOf(st.openDirect) }
    var flow by remember { mutableStateOf(0) }   // 1 PIN para desactivar, 2 PIN actual, 3 nuevo PIN
    var newUser by remember { mutableStateOf(false) }
    var delUser by remember { mutableStateOf(false) }
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(150); runCatching { fr.requestFocus() } }
    val expL = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u ->
        if (u != null) runCatching { ctx.contentResolver.openOutputStream(u)?.use { it.write(st.export().toByteArray()) } }
    }
    val impL = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null && runCatching { ctx.contentResolver.openInputStream(u)?.use { st.import(it.readBytes().decodeToString()) } }.isSuccess) imported()
    }
    if (flow != 0) key(flow) {
        PinDialog(when (flow) { 1 -> "PIN para desactivar"; 2 -> "PIN actual"; else -> "Nuevo PIN (mínimo 4 dígitos)" }, { flow = 0 }) { p ->
            when (flow) {
                1 -> if (st.checkPin(p)) { st.parental = false; par = false; flow = 0; true } else false
                2 -> if (st.checkPin(p)) { flow = 3; true } else false
                else -> if (p.length >= 4) { st.setPin(p); flow = 0; true } else false
            }
        }
    }
    if (newUser) TextDialog("Nombre del nuevo usuario", "", { newUser = false }) { n -> if (n.isNotBlank()) { st.addUser(n.trim()); imported() } }
    if (delUser) ActionDialog("¿Borrar a ${st.userName()} y todos sus datos?", listOf(act("Sí, borrar") { st.removeUser(); imported() })) { delUser = false }
    val ver = runCatching { Updater.currentName(ctx) }.getOrDefault("")
    Column(Modifier.fillMaxSize().background(Ui.bg).verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Chip("‹ Volver", m = Modifier.focusRequester(fr), onClick = back)
            Text("Ajustes", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ui.goldL, modifier = Modifier.weight(1f))
            Text("Versión $ver", fontSize = 12.sp, color = Ui.dim)
        }
        SettingsGroup("Apariencia") {
            Chip("Color: ${Ui.themes[th.coerceIn(0, Ui.themes.lastIndex)].name}") { th = (th + 1) % Ui.themes.size; st.theme = th; Ui.apply(th, oled, sc) }
            Chip("Fondo negro: " + if (oled) "Sí" else "No") { oled = !oled; st.oled = oled; Ui.apply(th, oled, sc) }
            Chip("Texto: " + listOf("Normal", "Grande", "Muy grande")[sc]) { sc = (sc + 1) % 3; st.uiScale = sc; Ui.apply(th, oled, sc) }
        }
        SettingsGroup("Reproducción") {
            Chip("Reproductor: " + if (ext) "Externo" else "Interno") { ext = !ext; st.external = ext }
            Chip("Modo ahorro automático: " + if (saver) "Sí" else "No") { saver = !saver; st.saver = saver }
        }
        SettingsGroup("Contenido") {
            Chip("Control parental: " + if (par) "Sí" else "No") {
                if (par) { if (st.hasPin()) flow = 1 else { st.parental = false; par = false } } else { st.parental = true; par = true }
            }
            Chip(if (st.hasPin()) "Cambiar PIN" else "Crear PIN") { flow = if (st.hasPin()) 2 else 3 }
        }
        SettingsGroup("Usuarios") {
            Chip("Usuario: ${st.userName()} ▸") { st.nextUser(); imported() }
            Chip("Nuevo usuario") { newUser = true }
            if (st.uid != 0) Chip("Borrar usuario") { delUser = true }
        }
        SettingsGroup("Proveedor") {
            if (profiles.size > 1) Chip("Cambiar proveedor ▸") { pick((act + 1) % profiles.size) }
            Chip("Agregar proveedor", onClick = add)
            Chip("Quitar proveedor", onClick = remove)
        }
        SettingsGroup("Datos y aplicación") {
            Chip("Exportar respaldo") { Toast.makeText(ctx, "El respaldo incluye tu contraseña: guárdalo con cuidado", Toast.LENGTH_LONG).show(); expL.launch("majano-respaldo.json") }
            Chip("Importar respaldo") { impL.launch(arrayOf("*/*")) }
            Chip("Buscar actualización de la app", onClick = checkUpdate)
        }
    }
}

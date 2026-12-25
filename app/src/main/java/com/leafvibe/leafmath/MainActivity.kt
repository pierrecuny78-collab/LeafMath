package com.leafvibe.leafmath

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.abs
import kotlin.random.Random

private val LeafNavy = Color(0xFF0F1B2B)
private val LeafPanel = Color(0xFF192A3D)
private val LeafGreen = Color(0xFF22C55E)
private val LeafOrange = Color(0xFFF97316)

private object CrashGuard {
    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                File(context.filesDir, "crash-journal.txt").writeText(
                    "${System.currentTimeMillis()}\n${error.javaClass.name}: ${error.message}\n" +
                        error.stackTrace.take(25).joinToString("\n") { it.toString() })
            }
            previous?.uncaughtException(thread, error)
        }
    }
    fun read(context: Context): String = runCatching { File(context.filesDir, "crash-journal.txt").readText() }.getOrDefault("")
    fun clear(context: Context) { runCatching { File(context.filesDir, "crash-journal.txt").delete() } }
}

private data class LoadedState(
    val entries: List<MathEntry>, val categories: List<CustomCategory>, val destinations: List<Destination>,
    val calculators: List<CalculatorDef>, val settings: MathSettings, val migrated: Boolean
)

private fun loadState(prefs: SharedPreferences, incomingShare: String?): LoadedState {
    val settings = runCatching {
        val m = asMap(JsonMini.parse(prefs.getString("settings_v4", "{}") ?: "{}"))
        MathSettings(m["calm"].bool(), if (m.containsKey("dark")) m["dark"].bool() else true,
            m["precision"].dbl().toInt().takeIf { it > 0 } ?: 6,
            if (m.containsKey("angleDegrees")) m["angleDegrees"].bool() else true,
            m["accent"].str().ifBlank { "Vert" })
    }.getOrDefault(MathSettings())
    val categories = runCatching {
        asList(JsonMini.parse(prefs.getString("categories_v4", "[]") ?: "[]")).map { categoryFromMap(asMap(it)) }
    }.getOrDefault(emptyList())
    val destinations = runCatching {
        asList(JsonMini.parse(prefs.getString("destinations_v4", "[]") ?: "[]")).map { destinationFromMap(asMap(it)) }
    }.getOrDefault(emptyList())
    val calculators = runCatching {
        asList(JsonMini.parse(prefs.getString("calculators_v4", "[]") ?: "[]")).mapNotNull { calculatorFromMap(asMap(it)) }
    }.getOrDefault(emptyList())
    var migrated = false
    var entries: List<MathEntry> = if (prefs.contains("records_v4")) {
        runCatching { asList(JsonMini.parse(prefs.getString("records_v4", "[]") ?: "[]"))
            .mapIndexedNotNull { i, v -> asMap(v).takeIf { it.isNotEmpty() }?.let { entryFromMap(it, i.toLong() + 1) } } }
            .getOrDefault(emptyList())
    } else {
        migrated = true
        if (prefs.contains("entries")) parseLegacyEntries(prefs.getString("entries", "[]")) else sampleEntries()
    }
    if (incomingShare != null) {
        val payload = runCatching { asMap(JsonMini.parse(incomingShare)) }.getOrDefault(emptyMap())
        val title = payload["title"].str().ifBlank { "Formule partagée" }
        val formula = payload["formula"].str().ifBlank { payload["expression"].str().ifBlank { incomingShare } }
        val explanation = payload["explanation"].str().ifBlank { "Importé depuis une autre application LeafVibe." }
        val now = System.currentTimeMillis()
        entries = entries + MathEntry(now, title, "Depuis LeafPhysiqueChimie", formula, explanation, "Formule",
            collection = "Partages Leaf", destination = "Depuis LeafPhysiqueChimie › Partages Leaf", createdAt = now, updatedAt = now)
        migrated = true
    }
    return LoadedState(entries, categories, destinations, calculators, settings, migrated)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashGuard.install(this)
        val prefs = getSharedPreferences("leafmath", MODE_PRIVATE)
        val incomingShare = if (intent?.action == Intent.ACTION_SEND && intent?.type == "text/plain")
            intent?.getStringExtra(Intent.EXTRA_TEXT) else null
        if (incomingShare != null) setIntent(Intent(this, MainActivity::class.java))
        val loaded = loadState(prefs, incomingShare)
        setContent { LeafMathApp(prefs, loaded) }
    }
}

private fun shareText(context: Context, title: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, title))
}
private fun copyText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}
private fun writeToTree(context: Context, treeUri: String, fileName: String, text: String): Boolean = runCatching {
    val uri = Uri.parse(treeUri)
    val docId = DocumentsContract.getTreeDocumentId(uri)
    val parent = DocumentsContract.buildDocumentUriUsingTree(uri, docId)
    val created = DocumentsContract.createDocument(context.contentResolver, parent, "text/plain", fileName) ?: return false
    context.contentResolver.openOutputStream(created)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } ?: return false
    true
}.getOrDefault(false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LeafMathApp(prefs: SharedPreferences, loaded: LoadedState) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(loaded.entries) }
    var categories by remember { mutableStateOf(loaded.categories) }
    var destinations by remember { mutableStateOf(loaded.destinations) }
    var customCalculators by remember { mutableStateOf(loaded.calculators) }
    var settings by remember { mutableStateOf(loaded.settings) }
    var tab by remember { mutableStateOf("Accueil") }
    var search by remember { mutableStateOf("") }
    var debouncedSearch by remember { mutableStateOf("") }
    var selectedUniverse by remember { mutableStateOf("Tous") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedCalculator by remember { mutableStateOf<CalculatorDef?>(null) }
    var selectedEntry by remember { mutableStateOf<MathEntry?>(null) }
    var message by remember { mutableStateOf("") }
    var visibleCount by remember { mutableStateOf(60) }
    var pendingDestinationKey by remember { mutableStateOf<String?>(null) }

    val calculators = remember(customCalculators) {
        (builtInCalculators + customCalculators).distinctBy { it.id }
    }
    val stats = remember(calculators) { catalogStats(calculators) }
    val hiddenCategories = categories.filter { it.hidden }.map { it.id }.toSet()
    val visibleCalculators = remember(calculators, hiddenCategories) {
        calculators.filter { slug("${it.universe}-${it.category}") !in hiddenCategories && slug(it.category) !in hiddenCategories }
    }

    fun persistAll(
        newEntries: List<MathEntry> = entries, newCategories: List<CustomCategory> = categories,
        newDestinations: List<Destination> = destinations, newCalculators: List<CalculatorDef> = customCalculators,
        newSettings: MathSettings = settings
    ) {
        prefs.edit()
            .putString("records_v4", JsonMini.stringify(newEntries.map { entryToMap(it) }))
            .putString("entries", entriesToLegacyJson(newEntries))
            .putString("categories_v4", JsonMini.stringify(newCategories.map { categoryToMap(it) }))
            .putString("destinations_v4", JsonMini.stringify(newDestinations.map { destinationToMap(it) }))
            .putString("calculators_v4", JsonMini.stringify(newCalculators.map { calculatorToMap(it) }))
            .putString("settings_v4", JsonMini.stringify(linkedMapOf("calm" to newSettings.calm, "dark" to newSettings.dark,
                "precision" to newSettings.precision, "angleDegrees" to newSettings.angleDegrees, "accent" to newSettings.accent)))
            .apply()
        entries = newEntries; categories = newCategories; destinations = newDestinations
        customCalculators = newCalculators; settings = newSettings
    }
    LaunchedEffect(Unit) { if (loaded.migrated) persistAll() }
    LaunchedEffect(search) { delay(if (settings.calm) 450 else 220); debouncedSearch = search; visibleCount = 60 }
    LaunchedEffect(tab, selectedUniverse, selectedCategory) { visibleCount = 60 }

    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val key = pendingDestinationKey
        if (uri != null && key != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            val old = destinationFor(key, destinations)
            val name = uri.lastPathSegment?.substringAfterLast(':')?.ifBlank { "Dossier choisi" } ?: "Dossier choisi"
            val updated = destinations.filterNot { it.categoryKey == key } + old.copy(folderUri = uri.toString(), folderName = name)
            persistAll(newDestinations = updated)
            message = "📁 Lieu d’enregistrement réglé : $name"
        }
        pendingDestinationKey = null
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull()
            if (text == null) message = "Import impossible : fichier illisible."
            else runCatching {
                val bundle = parseImportBundle(text)
                val mergedEntries = mergeEntries(entries, bundle.entries)
                val mergedCategories = mergeById(categories, bundle.categories) { it.id }
                val mergedDestinations = mergeById(destinations, bundle.destinations) { it.categoryKey }
                val mergedCalculators = mergeById(customCalculators, bundle.calculators) { it.id }
                persistAll(mergedEntries.items, mergedCategories.items, mergedDestinations.items,
                    mergedCalculators.items, bundle.settings ?: settings)
                message = "Import terminé : ${mergedEntries.added} fiche(s)/calcul(s) ajouté(s), ${mergedEntries.updated} déjà présent(s) enrichi(s), " +
                    "${mergedCategories.added} catégorie(s), ${mergedCalculators.added} calculateur(s). Aucun doublon créé."
            }.onFailure { message = "Import refusé : ${it.message ?: "fichier invalide"}" }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val json = exportBundleJson(entries, categories, destinations, customCalculators, settings)
            val ok = runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }; true }.getOrDefault(false)
            message = if (ok) "Export LeafMath enregistré." else "Export impossible."
        }
    }

    val accent = when (settings.accent) {
        "Orange" -> LeafOrange; "Bleu" -> Color(0xFF38BDF8); "Violet" -> Color(0xFFA78BFA); else -> LeafGreen
    }
    val background = if (settings.dark) LeafNavy else Color(0xFFF4F7FA)
    val panel = if (settings.dark) LeafPanel else Color.White
    val mainText = if (settings.dark) Color.White else LeafNavy
    val secondaryText = if (settings.dark) Color(0xFFC7D2DE) else Color(0xFF526173)

    MaterialTheme(colorScheme = if (settings.dark)
        darkColorScheme(primary = accent, background = background, surface = panel)
    else lightColorScheme(primary = accent, background = background, surface = panel)) {
        Scaffold(containerColor = background, topBar = {
            Column(Modifier.fillMaxWidth().background(background).padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("LeafMath", color = mainText, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("Calculer • Comprendre • Enregistrer • Apprendre", color = accent, fontSize = 12.sp)
                    }
                    Image(painter = painterResource(R.drawable.ic_leafmath_brand), contentDescription = "Icône LeafMath",
                        modifier = Modifier.size(42.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(),
                    placeholder = { Text("Rechercher béton, câble, crédit, vitesse, recette…") },
                    leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("Accueil", "Scientifique", "Bibliothèque", "Historique", "Réglages").forEach { name ->
                        FilterChip(selected = tab == name, onClick = { tab = name; selectedCalculator = null; selectedEntry = null },
                            label = { Text(name) })
                    }
                }
                if (message.isNotBlank()) Text(message, color = accent, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }) { padding ->
            val calc = selectedCalculator
            val entry = selectedEntry
            when {
                calc != null -> CalculatorScreen(calc, destinations, settings, panel, mainText, secondaryText, accent,
                    onBack = { selectedCalculator = null },
                    onSaveRecord = { record ->
                        val dest = destinationFor(record.category, destinations)
                        val saved = record.copy(collection = dest.collection,
                            destination = "${record.category} › ${dest.collection}" + if (dest.folderName.isNotBlank()) " › 📁 ${dest.folderName}" else "")
                        persistAll(newEntries = listOf(saved) + entries)
                        var folderNote = ""
                        if (dest.folderUri.isNotBlank()) {
                            val ok = writeToTree(context, dest.folderUri,
                                "LeafMath-${slug(saved.title)}-${saved.id}.txt",
                                "${saved.title}\n${saved.expression}\nRésultat : ${saved.result}\n${saved.explanation}\nEnregistré : ${saved.destination}")
                            folderNote = if (ok) " Copie écrite dans le dossier choisi." else " Dossier externe inaccessible, calcul gardé dans LeafMath."
                        }
                        message = "✅ Enregistré directement : ${saved.destination}.$folderNote"
                    },
                    onChooseFolder = { pendingDestinationKey = calc.category; folderLauncher.launch(null) },
                    onSetCollection = { collection ->
                        val old = destinationFor(calc.category, destinations)
                        persistAll(newDestinations = destinations.filterNot { it.categoryKey == calc.category } +
                            old.copy(categoryKey = calc.category, collection = collection.ifBlank { "Mes calculs" }))
                        message = "📁 Destination ${calc.category} : ${collection.ifBlank { "Mes calculs" }}"
                    })
                entry != null -> EntryScreen(entry, panel, mainText, secondaryText, accent,
                    onBack = { selectedEntry = null },
                    onToggleFavorite = {
                        val updated = entries.map { if (it.id == entry.id) it.copy(favorite = !it.favorite) else it }
                        persistAll(newEntries = updated); selectedEntry = updated.firstOrNull { it.id == entry.id }
                    },
                    onShare = {
                        val payload = JsonMini.stringify(linkedMapOf("source" to "LeafMath", "title" to entry.title,
                            "formula" to entry.expression, "explanation" to entry.explanation))
                        shareText(context, "Partager vers une application LeafVibe", payload)
                    },
                    onCopy = { copyText(context, entry.title, "${entry.title}\n${entry.expression}\n${entry.explanation}"); message = "Fiche copiée." })
                tab == "Scientifique" -> ScientificScreen(settings, panel, mainText, secondaryText, accent, padding,
                    onSettings = { persistAll(newSettings = it) },
                    onSave = { expression, result ->
                        val dest = destinationFor("Mes calculs", destinations); val now = System.currentTimeMillis()
                        val record = MathEntry(now, "Calcul : $expression", "Mes calculs", "$expression = $result",
                            "Expression et résultat enregistrés depuis la calculatrice scientifique.", "Exemple",
                            collection = dest.collection, result = result, destination = "Mes calculs › ${dest.collection}",
                            createdAt = now, updatedAt = now)
                        persistAll(newEntries = listOf(record) + entries)
                        message = "✅ Enregistré directement : ${record.destination}"
                    })
                tab == "Bibliothèque" -> LibraryScreen(entries, debouncedSearch, panel, mainText, secondaryText, accent, padding,
                    onOpen = { selectedEntry = it },
                    onSaveEntries = { persistAll(newEntries = it) })
                tab == "Historique" -> HistoryScreen(entries, categories, debouncedSearch, panel, mainText, secondaryText, accent, padding,
                    onOpen = { selectedEntry = it }, onSaveEntries = { persistAll(newEntries = it) })
                tab == "Réglages" -> SettingsScreen(settings, categories, destinations, calculators, entries,
                    panel, mainText, secondaryText, accent, padding,
                    onSettings = { persistAll(newSettings = it) },
                    onCategories = { persistAll(newCategories = it) },
                    onDestinations = { persistAll(newDestinations = it) },
                    onChooseFolder = { key -> pendingDestinationKey = key; folderLauncher.launch(null) },
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onExport = { exportLauncher.launch("LeafMath-export.json") },
                    onMessage = { message = it })
                else -> HomeScreen(stats, visibleCalculators, entries, categories, debouncedSearch, selectedUniverse, selectedCategory,
                    visibleCount, panel, mainText, secondaryText, accent, padding,
                    onUniverse = { selectedUniverse = it; selectedCategory = null },
                    onCategory = { selectedCategory = it },
                    onCalculator = { selectedCalculator = it },
                    onEntry = { selectedEntry = it },
                    onMore = { visibleCount += 60 },
                    onRandom = { selectedCalculator = visibleCalculators.randomOrNull(Random(System.currentTimeMillis())) },
                    onTab = { tab = it })
            }
        }
    }
}
@Composable
private fun SectionTitle(text: String, accent: Color) {
    Text(text, color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
}
@Composable
private fun InfoCard(panel: Color, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }
}

@Composable
private fun HomeScreen(
    stats: CatalogStats, calculators: List<CalculatorDef>, entries: List<MathEntry>, categories: List<CustomCategory>,
    query: String, selectedUniverse: String, selectedCategory: String?, visibleCount: Int,
    panel: Color, mainText: Color, secondaryText: Color, accent: Color, padding: PaddingValues,
    onUniverse: (String) -> Unit, onCategory: (String?) -> Unit, onCalculator: (CalculatorDef) -> Unit,
    onEntry: (MathEntry) -> Unit, onMore: () -> Unit, onRandom: () -> Unit, onTab: (String) -> Unit
) {
    val universes = listOf("Tous") + calculators.map { it.universe }.distinct()
    val searched = remember(calculators, query) { searchCalculators(calculators, query) }
    val filtered = searched.filter {
        (selectedUniverse == "Tous" || it.universe == selectedUniverse) &&
            (selectedCategory == null || it.category == selectedCategory)
    }
    val categoryNames = calculators.filter { selectedUniverse == "Tous" || it.universe == selectedUniverse }
        .map { it.category }.distinct().sorted()
    val customNames = categories.filter { it.custom && !it.hidden }.map { it.name }
    val favorites = entries.filter { it.favorite }.take(8)
    val recents = entries.sortedByDescending { maxOf(it.updatedAt, it.id) }.take(8)
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            InfoCard(panel) {
                Text("Bibliothèque géante de calculs", color = mainText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${stats.universes} univers • ${stats.categories} catégories • ${stats.subcategories} sous-catégories • " +
                    "${stats.calculators} calculateurs • ${stats.formulas} formules distinctes • ${entries.size} fiche(s)/calcul(s) enregistré(s)",
                    color = secondaryText, fontSize = 12.sp)
                Text("Chaque calculateur calcule réellement, explique la formule et s’enregistre directement dans sa catégorie et le lieu voulu.",
                    color = secondaryText, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onTab("Scientifique") }) { Text("Scientifique") }
                    OutlinedButton(onClick = onRandom) { Text("🎲 Aléatoire") }
                    OutlinedButton(onClick = { onTab("Historique") }) { Text("Historique") }
                }
            }
        }
        item { SectionTitle("UNIVERS", accent) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                universes.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { universe ->
                            val count = if (universe == "Tous") calculators.size else calculators.count { it.universe == universe }
                            Card(onClick = { onUniverse(universe) },
                                colors = CardDefaults.cardColors(containerColor = if (selectedUniverse == universe) accent else panel),
                                shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${universeSymbols[universe] ?: "∑"} $universe",
                                        color = if (selectedUniverse == universe) LeafNavy else mainText, fontWeight = FontWeight.Bold)
                                    Text("$count calculateur(s)", color = if (selectedUniverse == universe) LeafNavy else secondaryText, fontSize = 11.sp)
                                }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        item { SectionTitle("CATÉGORIES", accent) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FilterChip(selected = selectedCategory == null, onClick = { onCategory(null) }, label = { Text("Toutes") })
                (categoryNames + customNames).distinct().forEach { name ->
                    FilterChip(selected = selectedCategory == name, onClick = { onCategory(name) }, label = { Text(name) })
                }
            }
        }
        if (favorites.isNotEmpty() && query.isBlank()) {
            item { SectionTitle("★ FAVORIS", accent) }
            items(favorites, key = { "fav-${it.id}" }) { entry -> EntryRow(entry, panel, mainText, secondaryText, accent) { onEntry(entry) } }
        }
        if (recents.isNotEmpty() && query.isBlank()) {
            item { SectionTitle("RÉCENTS", accent) }
            items(recents, key = { "recent-${it.id}" }) { entry -> EntryRow(entry, panel, mainText, secondaryText, accent) { onEntry(entry) } }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(if (query.isBlank()) "CALCULATEURS" else "RÉSULTATS DE RECHERCHE", accent)
                Spacer(Modifier.weight(1f))
                Text("${filtered.size} résultat(s)", color = secondaryText, fontSize = 11.sp)
            }
        }
        items(filtered.take(visibleCount), key = { it.id }) { calc ->
            Card(onClick = { onCalculator(calc) }, colors = CardDefaults.cardColors(containerColor = panel),
                shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(calc.title, color = mainText, fontWeight = FontWeight.SemiBold)
                    Text(calc.formula, color = accent, fontSize = 13.sp)
                    Text(calc.path, color = secondaryText, fontSize = 11.sp)
                }
            }
        }
        if (filtered.isEmpty()) item {
            InfoCard(panel) {
                Text("Aucun calculateur trouvé.", color = mainText, fontWeight = FontWeight.Bold)
                Text("Essaie un autre mot, ou crée ta catégorie personnelle dans Réglages. Les packs JSON peuvent ajouter des calculateurs.",
                    color = secondaryText, fontSize = 12.sp)
            }
        }
        if (filtered.size > visibleCount) item {
            Button(onClick = onMore, modifier = Modifier.fillMaxWidth()) {
                Text("Afficher plus (${filtered.size - visibleCount} restant(s))")
            }
        }
        item { Text("Hors connexion • Données locales • Installation par-dessus sans désinstaller", color = secondaryText, fontSize = 11.sp) }
    }
}

@Composable
private fun EntryRow(entry: MathEntry, panel: Color, mainText: Color, secondaryText: Color, accent: Color, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = panel),
        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text((if (entry.favorite) "★ " else "") + entry.title, color = mainText, fontWeight = FontWeight.SemiBold)
            Text(entry.expression, color = accent, fontSize = 14.sp)
            Text("${entry.category} • ${entry.collection} • ${entry.kind}" +
                if (entry.destination.isNotBlank()) "\n📁 Enregistré : ${entry.destination}" else "",
                color = secondaryText, fontSize = 11.sp)
        }
    }
}

@Composable
private fun CalculatorScreen(
    calc: CalculatorDef, destinations: List<Destination>, settings: MathSettings,
    panel: Color, mainText: Color, secondaryText: Color, accent: Color,
    onBack: () -> Unit, onSaveRecord: (MathEntry) -> Unit, onChooseFolder: () -> Unit, onSetCollection: (String) -> Unit
) {
    val context = LocalContext.current
    var values by remember(calc.id) { mutableStateOf(calc.inputs.associate { it.key to it.default }) }
    var result by remember(calc.id) { mutableStateOf<CalcResult?>(null) }
    var error by remember(calc.id) { mutableStateOf("") }
    var note by remember(calc.id) { mutableStateOf("") }
    var tags by remember(calc.id) { mutableStateOf("") }
    var favorite by remember(calc.id) { mutableStateOf(false) }
    val destination = destinationFor(calc.category, destinations)
    var collection by remember(calc.id, destination.collection) { mutableStateOf(destination.collection) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Retour", tint = mainText) }
                Column(Modifier.weight(1f)) {
                    Text(calc.title, color = mainText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(calc.path, color = secondaryText, fontSize = 12.sp)
                }
            }
        }
        item {
            InfoCard(panel) {
                SectionTitle("FORMULE", accent)
                Text(calc.formula, color = accent, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                if (calc.explanation.isNotBlank()) Text(calc.explanation, color = secondaryText)
                if (calc.warning.isNotBlank()) Text("⚠ ${calc.warning}", color = Color(0xFFFFC857), fontSize = 12.sp)
            }
        }
        items(calc.inputs, key = { it.key }) { input ->
            OutlinedTextField(values[input.key] ?: "", { values = values + (input.key to it); result = null; error = "" },
                label = { Text(input.label + if (input.unit.isNotBlank()) " (${input.unit})" else "") },
                placeholder = { Text(input.hint.ifBlank { input.default }) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(onClick = {
                runCatching { computeCalculator(calc, values, settings.precision) }
                    .onSuccess { result = it; error = "" }
                    .onFailure { error = it.message ?: "Calcul impossible"; result = null }
            }, modifier = Modifier.fillMaxWidth()) { Text("Calculer") }
            if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80), modifier = Modifier.padding(top = 8.dp))
        }
        result?.let { r ->
            item {
                InfoCard(panel) {
                    SectionTitle("RÉSULTAT", accent)
                    Text(r.display, color = mainText, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    r.steps.forEach { Text("• $it", color = secondaryText) }
                    if (r.extra.isNotBlank()) Text(r.extra, color = accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copyText(context, calc.title, "${calc.title}\n${calc.formula}\nRésultat : ${r.display}") }) { Text("Copier") }
                        OutlinedButton(onClick = { shareText(context, calc.title, "${calc.title}\n${calc.formula}\nRésultat : ${r.display}") }) {
                            Icon(Icons.Default.Share, null); Text("Partager")
                        }
                    }
                }
            }
            item {
                InfoCard(panel) {
                    SectionTitle("ENREGISTRER DIRECTEMENT DANS LE LIEU VOULU", accent)
                    Text("Catégorie : ${calc.category}", color = mainText)
                    OutlinedTextField(collection, { collection = it }, label = { Text("Collection / lieu interne") },
                        singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Dossier externe : ${destination.folderName.ifBlank { "aucun dossier choisi" }}", color = secondaryText, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSetCollection(collection) }) { Text("Régler la collection") }
                        OutlinedButton(onClick = onChooseFolder) { Text("📁 Choisir un dossier") }
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("Note personnelle") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tags, { tags = it }, label = { Text("Étiquettes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(favorite, { favorite = it }); Text("Favori", color = mainText)
                    }
                    Button(onClick = {
                        val now = System.currentTimeMillis()
                        val inputsText = calc.inputs.joinToString(", ") { "${it.label} = ${values[it.key]} ${it.unit}".trim() }
                        onSaveRecord(MathEntry(now, calc.title, calc.category,
                            "${calc.formula} | $inputsText", (calc.explanation + "\n" + r.steps.joinToString("\n")).trim(),
                            "Calcul", favorite, collection.ifBlank { destination.collection }, tags, note, r.display,
                            calc.id, JsonMini.stringify(values), "", now, now))
                    }, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer dans ${calc.category}") }
                }
            }
        }
    }
}

@Composable
private fun ScientificScreen(
    settings: MathSettings, panel: Color, mainText: Color, secondaryText: Color, accent: Color, padding: PaddingValues,
    onSettings: (MathSettings) -> Unit, onSave: (String, String) -> Unit
) {
    var calc by remember { mutableStateOf("0") }
    var message by remember { mutableStateOf("") }
    var lastExpression by remember { mutableStateOf("") }
    var memory by remember { mutableStateOf(0.0) }
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            InfoCard(panel) {
                SectionTitle("CALCULATRICE SCIENTIFIQUE", accent)
                OutlinedTextField(calc, { calc = it; message = "" }, label = { Text("Expression") },
                    modifier = Modifier.fillMaxWidth())
                Text("Fonctions : sin cos tan asin acos atan sinh cosh tanh ln log log2 sqrt cbrt abs exp floor ceil round • constantes pi tau e phi • % et !",
                    color = secondaryText, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = settings.angleDegrees, onClick = { onSettings(settings.copy(angleDegrees = true)) }, label = { Text("Degrés") })
                    FilterChip(selected = !settings.angleDegrees, onClick = { onSettings(settings.copy(angleDegrees = false)) }, label = { Text("Radians") })
                    Text("Mémoire : ${formatNumber(memory, settings.precision)}", color = secondaryText, fontSize = 12.sp)
                }
                if (message.isNotBlank()) Text(message, color = Color(0xFFFFC857), fontSize = 12.sp)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                listOf("sin cos tan ln log", "asin acos atan log2 sqrt", "sinh cosh tanh abs exp", "7 8 9 ÷ ^",
                    "4 5 6 × (", "1 2 3 − )", "C 0 , = +", "⌫ ! % pi e", "MC MR M+ M- tau").forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        line.split(" ").forEach { key ->
                            Button(onClick = {
                                when (key) {
                                    "C" -> { calc = "0"; message = ""; lastExpression = "" }
                                    "=" -> { lastExpression = calc; val r = MathEvaluator.evaluate(calc, settings.angleDegrees, 10); calc = r.first; message = r.second }
                                    "⌫" -> calc = if (calc.length <= 1) "0" else calc.dropLast(1)
                                    "MC" -> memory = 0.0
                                    "MR" -> calc = formatNumber(memory, 10).replace(",", ".")
                                    "M+", "M-" -> { val v = parseNumber(calc); if (v != null) memory += if (key == "M+") v else -v }
                                    "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh", "ln", "log", "log2", "sqrt", "abs", "exp" ->
                                        calc = "$key($calc)"
                                    "pi", "e", "tau" -> calc = if (calc == "0") key else "$calc*$key"
                                    else -> { message = ""; calc = if (calc == "0" && key.firstOrNull()?.isDigit() == true) key else calc + key }
                                }
                            }, modifier = Modifier.weight(1f).height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (key in listOf("=", "+", "−", "×", "÷")) accent else panel,
                                    contentColor = if (key in listOf("=", "+", "−", "×", "÷")) LeafNavy else mainText),
                                contentPadding = PaddingValues(0.dp)) { Text(key, fontSize = 14.sp) }
                        }
                    }
                }
            }
        }
        item {
            Button(onClick = {
                if (message.isBlank() && calc.isNotBlank()) onSave(lastExpression.ifBlank { calc }, calc)
            }, modifier = Modifier.fillMaxWidth()) { Text("Enregistrer le calcul dans Mes calculs") }
            Text("Le calcul part directement dans la catégorie Mes calculs et sa collection réglée dans Réglages › Lieux d’enregistrement.",
                color = secondaryText, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun EntryScreen(entry: MathEntry, panel: Color, mainText: Color, secondaryText: Color, accent: Color,
                        onBack: () -> Unit, onToggleFavorite: () -> Unit, onShare: () -> Unit, onCopy: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Retour", tint = mainText) }
                Text(entry.title, color = mainText, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onToggleFavorite) {
                    Text(if (entry.favorite) "★" else "☆", color = accent, fontSize = 22.sp)
                }
            }
        }
        item {
            InfoCard(panel) {
                Text(entry.expression, color = accent, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                if (entry.result.isNotBlank()) Text("Résultat : ${entry.result}", color = mainText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (entry.explanation.isNotBlank()) Text(entry.explanation, color = secondaryText)
                Text("${entry.category} • ${entry.collection} • ${entry.kind}", color = secondaryText, fontSize = 12.sp)
                if (entry.destination.isNotBlank()) Text("📁 Enregistré : ${entry.destination}", color = accent, fontSize = 12.sp)
                if (entry.tags.isNotBlank()) Text("Étiquettes : ${entry.tags}", color = secondaryText, fontSize = 12.sp)
                if (entry.note.isNotBlank()) Text("Note : ${entry.note}", color = secondaryText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCopy) { Text("Copier") }
                    OutlinedButton(onClick = onShare) { Icon(Icons.Default.Share, null); Text("Partager Leaf") }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(entries: List<MathEntry>, query: String, panel: Color, mainText: Color, secondaryText: Color,
                          accent: Color, padding: PaddingValues, onOpen: (MathEntry) -> Unit,
                          onSaveEntries: (List<MathEntry>) -> Unit) {
    var category by remember { mutableStateOf("Tout") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MathEntry?>(null) }
    var title by remember { mutableStateOf("") }; var expression by remember { mutableStateOf("") }
    var explanation by remember { mutableStateOf("") }; var categoryInput by remember { mutableStateOf("Mes formules") }
    var collectionInput by remember { mutableStateOf("Bibliothèque") }; var kind by remember { mutableStateOf("Formule") }
    val categories = listOf("Tout") + entries.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val q = normalizeText(query)
    val visible = entries.filter { e ->
        (category == "Tout" || e.category == category) && (!favoritesOnly || e.favorite) &&
            (q.isBlank() || normalizeText("${e.title} ${e.category} ${e.expression} ${e.explanation} ${e.kind} ${e.tags} ${e.note}").contains(q))
    }
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Bibliothèque", color = mainText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("${visible.size} fiche(s) • formules, exemples, raisonnements et calculs", color = secondaryText, fontSize = 12.sp)
                }
                Button(onClick = { editing = null; title = ""; expression = ""; explanation = ""; categoryInput = "Mes formules"; collectionInput = "Bibliothèque"; kind = "Formule"; editor = true }) {
                    Icon(Icons.Default.Add, null); Text("Ajouter")
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                categories.forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
            }
            FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = !favoritesOnly },
                label = { Text("Favoris uniquement") }, leadingIcon = { Icon(Icons.Default.Star, null) })
        }
        items(visible, key = { it.id }) { entry ->
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable { onOpen(entry) }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.title, color = mainText, fontWeight = FontWeight.SemiBold)
                        Text(entry.expression, color = accent, fontSize = 14.sp)
                        Text("${entry.category} • ${entry.collection} • ${entry.kind}", color = secondaryText, fontSize = 11.sp)
                    }
                    IconButton(onClick = { onSaveEntries(entries.map { if (it.id == entry.id) it.copy(favorite = !it.favorite) else it }) }) {
                        Text(if (entry.favorite) "★" else "☆", color = accent, fontSize = 22.sp)
                    }
                    IconButton(onClick = { editing = entry; title = entry.title; expression = entry.expression
                        explanation = entry.explanation; categoryInput = entry.category; collectionInput = entry.collection; kind = entry.kind; editor = true }) {
                        Icon(Icons.Default.Edit, "Modifier", tint = secondaryText)
                    }
                }
            }
        }
        if (visible.isEmpty()) item { Text("Aucun résultat. Essaie une autre recherche ou ajoute une fiche.", color = secondaryText) }
    }
    if (editor) {
        AlertDialog(onDismissRequest = { editor = false },
            title = { Text(if (editing == null) "Nouvelle fiche" else "Modifier la fiche") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Titre") }, singleLine = true)
                    OutlinedTextField(expression, { expression = it }, label = { Text("Équation / calcul") })
                    OutlinedTextField(explanation, { explanation = it }, label = { Text("Explication / étapes") })
                    OutlinedTextField(categoryInput, { categoryInput = it }, label = { Text("Catégorie") }, singleLine = true)
                    OutlinedTextField(collectionInput, { collectionInput = it }, label = { Text("Collection / lieu") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Formule", "Exemple", "Raisonnement", "Calcul").forEach { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k, fontSize = 10.sp) })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = {
                if (title.isNotBlank() && expression.isNotBlank()) {
                    val now = System.currentTimeMillis(); val old = editing
                    val entry = MathEntry(old?.id ?: now, title.trim(), categoryInput.trim().ifBlank { "Sans catégorie" },
                        expression.trim(), explanation.trim(), kind, old?.favorite ?: false,
                        collectionInput.trim().ifBlank { "Bibliothèque" }, old?.tags ?: "", old?.note ?: "",
                        old?.result ?: "", old?.calculatorId ?: "", old?.inputsJson ?: "",
                        "${categoryInput.trim()} › ${collectionInput.trim()}", old?.createdAt ?: now, now)
                    onSaveEntries(if (old == null) listOf(entry) + entries else entries.map { if (it.id == old.id) entry else it })
                }
                editor = false
            }) { Text("Enregistrer") } },
            dismissButton = { Row {
                if (editing != null) TextButton(onClick = { onSaveEntries(entries.filterNot { it.id == editing!!.id }); editor = false }) {
                    Text("Supprimer", color = Color.Red)
                }
                TextButton(onClick = { editor = false }) { Text("Annuler") }
            } })
    }
}

@Composable
private fun HistoryScreen(entries: List<MathEntry>, categories: List<CustomCategory>, query: String,
                          panel: Color, mainText: Color, secondaryText: Color, accent: Color, padding: PaddingValues,
                          onOpen: (MathEntry) -> Unit, onSaveEntries: (List<MathEntry>) -> Unit) {
    var moving by remember { mutableStateOf<MathEntry?>(null) }
    var moveCategory by remember { mutableStateOf("") }; var moveCollection by remember { mutableStateOf("") }
    var moveNote by remember { mutableStateOf("") }; var moveTags by remember { mutableStateOf("") }
    val q = normalizeText(query)
    val records = entries.filter { it.kind == "Calcul" || it.kind == "Exemple" || it.result.isNotBlank() }
        .filter { q.isBlank() || normalizeText("${it.title} ${it.category} ${it.expression} ${it.result} ${it.tags} ${it.note}").contains(q) }
        .sortedByDescending { maxOf(it.updatedAt, it.id) }
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("Historique des calculs", color = mainText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("${records.size} calcul(s) enregistré(s), avec catégorie, collection et lieu voulu.", color = secondaryText, fontSize = 12.sp)
        }
        items(records, key = { it.id }) { entry ->
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable { onOpen(entry) }) {
                            Text(entry.title, color = mainText, fontWeight = FontWeight.SemiBold)
                            Text(entry.expression, color = accent, fontSize = 13.sp)
                            if (entry.result.isNotBlank()) Text("Résultat : ${entry.result}", color = mainText, fontWeight = FontWeight.Bold)
                            Text("📁 ${entry.destination.ifBlank { entry.category + " › " + entry.collection }}", color = secondaryText, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onSaveEntries(entries.map { if (it.id == entry.id) it.copy(favorite = !it.favorite) else it }) }) {
                            Text(if (entry.favorite) "★" else "☆", color = accent, fontSize = 22.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { moving = entry; moveCategory = entry.category; moveCollection = entry.collection; moveNote = entry.note; moveTags = entry.tags }) {
                            Text("Déplacer / noter")
                        }
                        OutlinedButton(onClick = { onSaveEntries(entries.filterNot { it.id == entry.id }) }) {
                            Icon(Icons.Default.Delete, null); Text("Supprimer")
                        }
                    }
                }
            }
        }
        if (records.isEmpty()) item { Text("Aucun calcul enregistré pour le moment. Ouvre un calculateur et touche Enregistrer.", color = secondaryText) }
    }
    moving?.let { entry ->
        AlertDialog(onDismissRequest = { moving = null }, title = { Text("Déplacer sans perdre le calcul") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(moveCategory, { moveCategory = it }, label = { Text("Catégorie") }, singleLine = true)
                    OutlinedTextField(moveCollection, { moveCollection = it }, label = { Text("Collection / lieu") }, singleLine = true)
                    OutlinedTextField(moveTags, { moveTags = it }, label = { Text("Étiquettes") }, singleLine = true)
                    OutlinedTextField(moveNote, { moveNote = it }, label = { Text("Note") })
                    if (categories.isNotEmpty()) Text("Catégories personnelles : " + categories.joinToString(", ") { it.name },
                        color = secondaryText, fontSize = 11.sp)
                }
            },
            confirmButton = { TextButton(onClick = {
                val now = System.currentTimeMillis()
                onSaveEntries(entries.map { if (it.id == entry.id) it.copy(category = moveCategory.ifBlank { it.category },
                    collection = moveCollection.ifBlank { it.collection }, tags = moveTags, note = moveNote,
                    destination = "${moveCategory.ifBlank { it.category }} › ${moveCollection.ifBlank { it.collection }}", updatedAt = now) else it })
                moving = null
            }) { Text("Déplacer") } },
            dismissButton = { TextButton(onClick = { moving = null }) { Text("Annuler") } })
    }
}

@Composable
private fun SettingsScreen(
    settings: MathSettings, categories: List<CustomCategory>, destinations: List<Destination>,
    calculators: List<CalculatorDef>, entries: List<MathEntry>,
    panel: Color, mainText: Color, secondaryText: Color, accent: Color, padding: PaddingValues,
    onSettings: (MathSettings) -> Unit, onCategories: (List<CustomCategory>) -> Unit,
    onDestinations: (List<Destination>) -> Unit, onChooseFolder: (String) -> Unit,
    onImport: () -> Unit, onExport: () -> Unit, onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var newCategory by remember { mutableStateOf("") }
    var newUniverse by remember { mutableStateOf("Mes catégories") }
    var destinationCategory by remember { mutableStateOf("Mes calculs") }
    var destinationCollection by remember { mutableStateOf("Mes calculs") }
    var crash by remember { mutableStateOf(CrashGuard.read(context)) }
    val builtInCategories = remember(calculators) {
        calculators.map { it.universe to it.category }.distinct().sortedWith(compareBy({ it.first }, { it.second }))
    }
    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Réglages", color = mainText, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        item {
            InfoCard(panel) {
                SectionTitle("INTERFACE ET CALCUL", accent)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("Mode calme", color = mainText); Text("Recherche plus douce, moins d’effets.", color = secondaryText, fontSize = 11.sp) }
                    Switch(settings.calm, { onSettings(settings.copy(calm = it)) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("Thème sombre", color = mainText); Text("Fond LeafMath nuit ou clair.", color = secondaryText, fontSize = 11.sp) }
                    Switch(settings.dark, { onSettings(settings.copy(dark = it)) })
                }
                Text("Précision des résultats : ${settings.precision} décimale(s)", color = mainText)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 4, 6, 8, 10).forEach { p ->
                        FilterChip(selected = settings.precision == p, onClick = { onSettings(settings.copy(precision = p)) }, label = { Text("$p") })
                    }
                }
                Text("Couleur d’accent", color = mainText)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Vert", "Orange", "Bleu", "Violet").forEach { color ->
                        FilterChip(selected = settings.accent == color, onClick = { onSettings(settings.copy(accent = color)) }, label = { Text(color) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = settings.angleDegrees, onClick = { onSettings(settings.copy(angleDegrees = true)) }, label = { Text("Angles en degrés") })
                    FilterChip(selected = !settings.angleDegrees, onClick = { onSettings(settings.copy(angleDegrees = false)) }, label = { Text("Angles en radians") })
                }
            }
        }
        item {
            InfoCard(panel) {
                SectionTitle("📁 LIEUX D’ENREGISTREMENT", accent)
                Text("Chaque catégorie peut enregistrer directement dans sa collection et, si tu choisis un dossier, y copier chaque calcul en fichier texte.",
                    color = secondaryText, fontSize = 12.sp)
                OutlinedTextField(destinationCategory, { destinationCategory = it }, label = { Text("Catégorie") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(destinationCollection, { destinationCollection = it }, label = { Text("Collection / lieu interne") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        val key = destinationCategory.trim().ifBlank { "Mes calculs" }
                        val old = destinationFor(key, destinations)
                        onDestinations(destinations.filterNot { it.categoryKey == key } +
                            old.copy(categoryKey = key, collection = destinationCollection.trim().ifBlank { "Mes calculs" }))
                        onMessage("📁 Destination réglée pour $key")
                    }) { Text("Enregistrer le lieu") }
                    OutlinedButton(onClick = { onChooseFolder(destinationCategory.trim().ifBlank { "Mes calculs" }) }) {
                        Text("Choisir un dossier")
                    }
                }
                if (destinations.isEmpty()) Text("Aucune destination personnalisée : collection Mes calculs par défaut.", color = secondaryText, fontSize = 12.sp)
                destinations.forEach { d ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${d.categoryKey} → ${d.collection}" + if (d.folderName.isNotBlank()) " → 📁 ${d.folderName}" else "",
                            color = mainText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDestinations(destinations.filterNot { it.categoryKey == d.categoryKey }) }) {
                            Icon(Icons.Default.Delete, "Supprimer la destination", tint = secondaryText)
                        }
                    }
                }
            }
        }
        item {
            InfoCard(panel) {
                SectionTitle("CATÉGORIES PERSONNELLES ILLIMITÉES", accent)
                OutlinedTextField(newCategory, { newCategory = it }, label = { Text("Nouvelle catégorie") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(newUniverse, { newUniverse = it }, label = { Text("Univers") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    if (newCategory.isNotBlank()) {
                        val cat = CustomCategory("perso-" + slug(newCategory) + "-" + System.currentTimeMillis(),
                            newCategory.trim(), newUniverse.trim().ifBlank { "Mes catégories" }, custom = true,
                            order = categories.size)
                        onCategories(categories + cat); newCategory = ""
                        onMessage("Catégorie personnelle créée : ${cat.name}")
                    }
                }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Text("Créer la catégorie") }
                categories.filter { it.custom }.forEach { cat ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(cat.name, color = mainText, fontWeight = FontWeight.SemiBold)
                            Text(cat.universe, color = secondaryText, fontSize = 11.sp)
                        }
                        IconButton(onClick = {
                            onCategories(categories.filterNot { it.id == cat.id })
                            onMessage("Catégorie supprimée, calculs et fiches conservés.")
                        }) { Icon(Icons.Default.Delete, "Supprimer", tint = secondaryText) }
                    }
                }
            }
        }
        item {
            InfoCard(panel) {
                SectionTitle("MASQUER / RESTAURER LES CATÉGORIES INTÉGRÉES", accent)
                Text("Masquer une catégorie ne supprime ni calculateur, ni fiche, ni calcul enregistré.", color = secondaryText, fontSize = 12.sp)
                builtInCategories.take(24).forEach { (universe, category) ->
                    val id = slug("$universe-$category")
                    val hidden = categories.any { it.id == id && it.hidden }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$universe › $category", color = mainText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Switch(hidden, { checked ->
                            val without = categories.filterNot { it.id == id }
                            onCategories(if (checked) without + CustomCategory(id, category, universe, custom = false, hidden = true) else without)
                        })
                    }
                }
                Text("Les autres catégories restent cherchables depuis l’accueil.", color = secondaryText, fontSize = 11.sp)
            }
        }
        item {
            InfoCard(panel) {
                SectionTitle("IMPORT / EXPORT / PACKS JSON", accent)
                Text("Exporte calculs, fiches, catégories, destinations et calculateurs importés. Réimport sans doublons, identifiants stables. Cherche le fichier dans Téléchargements si besoin.",
                    color = secondaryText, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onExport) { Text("Exporter JSON") }
                    OutlinedButton(onClick = onImport) { Text("Importer JSON / pack") }
                }
                Text("${entries.size} fiche(s)/calcul(s) • ${categories.count { it.custom }} catégorie(s) personnelle(s) • ${destinations.size} destination(s)",
                    color = secondaryText, fontSize = 12.sp)
            }
        }
        item {
            InfoCard(panel) {
                SectionTitle("JOURNAL DE PLANTAGE", accent)
                if (crash.isBlank()) Text("Aucun plantage enregistré.", color = secondaryText)
                else {
                    Text(crash.take(1800), color = secondaryText, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { copyText(context, "Journal LeafMath", crash); onMessage("Journal copié.") }) { Text("Copier") }
                        OutlinedButton(onClick = { CrashGuard.clear(context); crash = "" }) { Text("Effacer") }
                    }
                }
                Text("LeafMath 0.4.0 • Hors connexion • Données locales conservées • Ne désinstalle pas LeafMath pour tester : installe par-dessus.",
                    color = secondaryText, fontSize = 11.sp)
            }
        }
    }
}

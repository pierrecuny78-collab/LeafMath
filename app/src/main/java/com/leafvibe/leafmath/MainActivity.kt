package com.leafvibe.leafmath

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.*

private val LeafNavy = Color(0xFF0F1B2B)
private val LeafPanel = Color(0xFF192A3D)
private val LeafGreen = Color(0xFF22C55E)

private data class MathEntry(
    val id: Long, val title: String, val category: String,
    val expression: String, val explanation: String,
    val kind: String = "Formule", val favorite: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("leafmath", MODE_PRIVATE)
        val incomingShare = if (intent?.action == Intent.ACTION_SEND && intent?.type == "text/plain") intent?.getStringExtra(Intent.EXTRA_TEXT) else null
        if (incomingShare != null) setIntent(Intent(this, MainActivity::class.java))
        setContent {
            var entries by remember {
                val parsed = runCatching { JSONArray(prefs.getString("entries", "[]")) }.getOrElse { JSONArray() }
                val loaded = mutableListOf<MathEntry>()
                for (i in 0 until parsed.length()) {
                    val o = parsed.optJSONObject(i) ?: continue
                    loaded += MathEntry(o.optLong("id", i.toLong()), o.optString("title"), o.optString("category"),
                        o.optString("expression"), o.optString("explanation"), o.optString("kind", "Formule"), o.optBoolean("favorite"))
                }
                val initial = (if (prefs.contains("entries")) loaded else sampleEntries()).toMutableList()
                if (incomingShare != null) {
                    val payload = runCatching { JSONObject(incomingShare) }.getOrNull()
                    val sharedTitle = payload?.optString("title").orEmpty().ifBlank { "Formule partagée" }
                    val sharedFormula = payload?.optString("formula").orEmpty().ifBlank { payload?.optString("expression").orEmpty().ifBlank { incomingShare } }
                    val sharedExplanation = payload?.optString("explanation").orEmpty().ifBlank { "Importé depuis une autre application LeafVibe." }
                    initial.add(MathEntry(System.currentTimeMillis(), sharedTitle, "Depuis LeafPhysiqueChimie", sharedFormula, sharedExplanation, "Formule"))
                }
                mutableStateOf(initial.toList())
            }
            fun save(list: List<MathEntry>) {
                val array = JSONArray()
                list.forEach { e -> array.put(JSONObject().put("id", e.id).put("title", e.title)
                    .put("category", e.category).put("expression", e.expression).put("explanation", e.explanation)
                    .put("kind", e.kind).put("favorite", e.favorite)) }
                prefs.edit().putString("entries", array.toString()).apply()
                entries = list
            }
            LaunchedEffect(incomingShare) { if (incomingShare != null) save(entries) }
            LeafMathScreen(entries = entries, onSave = ::save)
        }
    }
}

private fun sampleEntries() = listOf(
    MathEntry(1, "Théorème de Pythagore", "Géométrie", "a² + b² = c²",
        "Dans un triangle rectangle, le carré de l'hypoténuse est égal à la somme des carrés des deux autres côtés."),
    MathEntry(2, "Aire d'un cercle", "Géométrie", "A = π × r²",
        "r représente le rayon. Exemple : pour r = 3 cm, A = π × 9 ≈ 28,27 cm²."),
    MathEntry(3, "Vitesse moyenne", "Physique", "v = d / t",
        "La vitesse moyenne est la distance parcourue divisée par la durée du trajet."),
    MathEntry(4, "Discriminant", "Algèbre", "Δ = b² − 4ac",
        "Pour ax² + bx + c = 0. Si Δ > 0 : deux racines réelles ; si Δ = 0 : une racine double ; si Δ < 0 : aucune racine réelle.")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LeafMathScreen(entries: List<MathEntry>, onSave: (List<MathEntry>) -> Unit) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<MathEntry?>(null) }
    var category by remember { mutableStateOf("Tout") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var calc by remember { mutableStateOf("0") }
    var calcMessage by remember { mutableStateOf("") }
    var lastCalculation by remember { mutableStateOf("") }
    var editor by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var title by remember { mutableStateOf("") }
    var expression by remember { mutableStateOf("") }
    var explanation by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("Mes formules") }
    var kind by remember { mutableStateOf("Formule") }

    val categories = listOf("Tout") + entries.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val visible = entries.filter { e ->
        (category == "Tout" || e.category == category) && (!favoritesOnly || e.favorite) &&
            (search.isBlank() || listOf(e.title, e.category, e.expression, e.explanation, e.kind).any { it.contains(search, true) })
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = LeafGreen, background = LeafNavy, surface = LeafPanel)) {
        Scaffold(containerColor = LeafNavy, topBar = {
            Column(Modifier.fillMaxWidth().background(LeafNavy).padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("LeafMath", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text("Calculer • Comprendre • Mémoriser", color = LeafGreen, fontSize = 12.sp)
                    }
                    Image(painter = painterResource(R.drawable.ic_leafmath_brand), contentDescription = "Icône LeafMath", modifier = Modifier.size(42.dp))
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(),
                    placeholder = { Text("Rechercher formule, notion, calcul…") },
                    leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
            }
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = LeafPanel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text(if (selected == null) "ESPACE DE TRAVAIL" else selected!!.title.uppercase(),
                                color = LeafGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(selected?.expression ?: calc, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Medium)
                            if (selected != null) {
                                Text(selected!!.explanation.ifBlank { "Aucune explication enregistrée." }, color = Color(0xFFD4DFEA))
                                Text("${selected!!.category} • ${selected!!.kind}", color = LeafGreen, fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { calc = selected!!.expression; selected = null }) { Text("Copier vers calcul") }
                                    OutlinedButton(onClick = {
                                        val payload = JSONObject().put("source", "LeafMath").put("title", selected!!.title)
                                            .put("formula", selected!!.expression).put("explanation", selected!!.explanation)
                                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, payload.toString())
                                        context.startActivity(Intent.createChooser(send, "Partager vers une application LeafVibe"))
                                    }) { Icon(Icons.Default.Share, null); Text("Partager") }
                                    OutlinedButton(onClick = { selected = null }) { Text("Fermer") }
                                }
                            } else Text("Choisis une fiche ci-dessous ou effectue un calcul.", color = Color.LightGray, fontSize = 12.sp)
                        }
                    }
                }
                item { SectionTitle("CALCULATRICE") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("sin cos tan ln", "log √ π e", "7 8 9 ÷", "4 5 6 ×", "1 2 3 −", "C 0 = +", "( ) ^ %", "⌫ ! abs").forEach { line ->
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                line.split(" ").forEach { key ->
                                    Button(onClick = {
                                        when (key) {
                                            "C" -> { calc = "0"; calcMessage = ""; lastCalculation = "" }
                                            "=" -> { lastCalculation = calc; val result = MathEvaluator.evaluate(calc); calc = result.first; calcMessage = result.second }
                                            "√" -> { calc = "sqrt($calc)" }
                                            "sin", "cos", "tan", "ln", "log", "abs" -> { calc = "$key($calc)" }
                                            "π" -> calc = if (calc == "0") "pi" else "$calc*pi"
                                            "e" -> calc = if (calc == "0") "e" else "$calc*e"
                                            "⌫" -> calc = if (calc.length <= 1) "0" else calc.dropLast(1)
                                            else -> { lastCalculation = ""; calcMessage = ""; calc = if (calc == "0" && key.firstOrNull()?.isDigit() == true) key else calc + key }
                                        }
                                    }, modifier = Modifier.weight(1f).height(44.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (key in listOf("=", "+", "−", "×", "÷")) LeafGreen else LeafPanel,
                                            contentColor = if (key in listOf("=", "+", "−", "×", "÷")) LeafNavy else Color.White),
                                        contentPadding = PaddingValues(0.dp)) { Text(key, fontSize = 17.sp) }
                                }
                            }
                        }
                        if (calcMessage.isNotBlank()) Text(calcMessage, color = Color(0xFFFFC857), fontSize = 12.sp)
                        OutlinedButton(onClick = {
                            if (calc.isNotBlank() && calcMessage.isBlank()) {
                                onSave(entries + MathEntry(System.currentTimeMillis(), "Calcul : $calc", "Mes calculs",
                                    if (lastCalculation.isBlank()) calc else "$lastCalculation = $calc",
                                    "Expression et résultat enregistrés depuis la calculatrice.", "Exemple"))
                            }
                        }) { Icon(Icons.Default.BookmarkAdd, null); Text("Enregistrer le calcul") }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("BIBLIOTHÈQUE", color = LeafGreen, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { editingId = null; title = ""; expression = ""; explanation = ""; categoryInput = "Mes formules"; kind = "Formule"; editor = true }) {
                            Icon(Icons.Default.Add, null); Text("Ajouter")
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        categories.forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = favoritesOnly, onClick = { favoritesOnly = !favoritesOnly },
                            label = { Text("Favoris uniquement") }, leadingIcon = { Icon(Icons.Default.Star, null) })
                        Spacer(Modifier.weight(1f))
                        Text("${visible.size} fiche(s)", color = Color.LightGray, fontSize = 11.sp)
                    }
                }
                items(visible, key = { it.id }) { item ->
                    Card(onClick = { selected = item }, colors = CardDefaults.cardColors(containerColor = LeafPanel),
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(item.expression, color = LeafGreen, fontSize = 16.sp)
                                Text("${item.category} • ${item.kind}", color = Color.LightGray, fontSize = 11.sp)
                            }
                            IconButton(onClick = { onSave(entries.map { if (it.id == item.id) it.copy(favorite = !it.favorite) else it }) }) {
                                Icon(if (item.favorite) Icons.Default.Star else Icons.Default.StarBorder, null, tint = LeafGreen)
                            }
                            IconButton(onClick = { editingId = item.id; title = item.title; expression = item.expression
                                explanation = item.explanation; categoryInput = item.category; kind = item.kind; editor = true }) {
                                Icon(Icons.Default.Edit, null, tint = Color.LightGray)
                            }
                        }
                    }
                }
                if (visible.isEmpty()) item { Text("Aucun résultat. Essaie une autre recherche ou ajoute une fiche.", color = Color.LightGray) }
                item { Text("Fonctionnement hors connexion • Sauvegarde locale", color = Color.Gray, fontSize = 11.sp) }
            }
        }
        if (editor) {
            AlertDialog(onDismissRequest = { editor = false }, title = { Text(if (editingId == null) "Nouvel élément" else "Modifier l'élément") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        OutlinedTextField(title, { title = it }, label = { Text("Titre") }, singleLine = true)
                        OutlinedTextField(expression, { expression = it }, label = { Text("Équation / calcul") })
                        OutlinedTextField(explanation, { explanation = it }, label = { Text("Explication / étapes") })
                        OutlinedTextField(categoryInput, { categoryInput = it }, label = { Text("Catégorie") }, singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Formule", "Exemple", "Raisonnement").forEach { k ->
                                FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k, fontSize = 10.sp) })
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = {
                    if (title.isNotBlank() && expression.isNotBlank()) {
                        val entry = MathEntry(editingId ?: System.currentTimeMillis(), title.trim(),
                            categoryInput.trim().ifBlank { "Sans catégorie" }, expression.trim(), explanation.trim(), kind,
                            entries.firstOrNull { it.id == editingId }?.favorite ?: false)
                        val updated = if (editingId == null) entries + entry else entries.map { if (it.id == editingId) entry else it }
                        onSave(updated)
                    }
                    editor = false
                }) { Text("Enregistrer") } },
                dismissButton = { Row {
                    if (editingId != null) TextButton(onClick = { onSave(entries.filterNot { it.id == editingId }); editor = false }) { Text("Supprimer", color = Color.Red) }
                    TextButton(onClick = { editor = false }) { Text("Annuler") }
                } })
        }
    }
}

@Composable
private fun SectionTitle(label: String) {
    Text(label, color = LeafGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
}

/** Recursive-descent calculator: parentheses, unary signs, + - * /, powers and sqrt(). */
private class MathEvaluator(private val input: String) {
    private var pos = 0
    private fun skip() { while (pos < input.length && input[pos].isWhitespace()) pos++ }
    private fun eat(c: Char): Boolean { skip(); if (pos < input.length && input[pos] == c) { pos++; return true }; return false }
    private fun expression(): Double {
        var x = term()
        while (true) { x = when { eat('+') -> x + term(); eat('-') || eat('−') -> x - term(); else -> return x } }
    }
    private fun term(): Double {
        var x = power()
        while (true) { x = when { eat('*') || eat('×') -> x * power(); eat('/') || eat('÷') -> { val divisor = power(); if (divisor == 0.0) error("Division par zéro"); x / divisor }; else -> return x } }
    }
    // Unary signs sit below exponentiation: -2^2 is -4, while 2^-2 is 0.25.
    private fun power(): Double {
        val base = atom()
        return if (eat('^')) base.pow(unary()) else base
    }
    private fun unary(): Double {
        if (eat('+')) return unary()
        if (eat('-') || eat('−')) return -unary()
        return power()
    }
    private fun atom(): Double {
        skip()
        if (pos < input.length && input[pos].isLetter()) {
            val start = pos
            while (pos < input.length && input[pos].isLetter()) pos++
            val name = input.substring(start, pos).lowercase()
            if (name == "pi") return postfix(Math.PI)
            if (name == "e") return postfix(Math.E)
            if (!eat('(')) error("Parenthèses attendues après $name")
            val arg = expression()
            if (!eat(')')) error("Parenthèse manquante")
            val value = when (name) {
                "sqrt" -> { if (arg < 0) error("Racine négative"); sqrt(arg) }
                "sin" -> sin(Math.toRadians(arg))
                "cos" -> cos(Math.toRadians(arg))
                "tan" -> { val rad = Math.toRadians(arg); if (abs(cos(rad)) < 1e-12) error("Tangente non définie"); tan(rad) }
                "ln" -> { if (arg <= 0) error("ln exige un nombre positif"); ln(arg) }
                "log" -> { if (arg <= 0) error("log exige un nombre positif"); log10(arg) }
                "abs" -> abs(arg)
                "exp" -> exp(arg)
                else -> error("Fonction inconnue : $name")
            }
            return postfix(value)
        }
        if (eat('(')) { val v = expression(); if (!eat(')')) error("Parenthèse manquante"); return postfix(v) }
        skip()
        val start = pos
        var dot = false
        while (pos < input.length && (input[pos].isDigit() || (input[pos] == '.' && !dot))) {
            if (input[pos] == '.') dot = true
            pos++
        }
        if (start == pos) error("Nombre attendu")
        return postfix(input.substring(start, pos).toDouble())
    }
    private fun postfix(initial: Double): Double {
        var value = initial
        while (true) {
            when {
                eat('%') -> value /= 100.0
                eat('!') -> {
                    if (value < 0 || value > 170 || value % 1.0 != 0.0) error("Factorielle : entier de 0 à 170 requis")
                    var result = 1.0
                    for (n in 2..value.toInt()) result *= n
                    value = result
                }
                else -> return value
            }
        }
    }
    fun calculate(): Double {
        val result = expression(); skip()
        if (pos != input.length) error("Symbole inattendu")
        if (!result.isFinite()) error("Résultat non défini")
        return result
    }
    companion object {
        fun evaluate(source: String): Pair<String, String> = try {
            val value = MathEvaluator(source.replace(",", ".")).calculate()
            val out = if (abs(value) < 1e15 && value % 1.0 == 0.0) value.toLong().toString() else "%.10g".format(java.util.Locale.US, value)
            out to ""
        } catch (e: ArithmeticException) { "Erreur" to "Division par zéro." }
          catch (e: Throwable) { source to (e.message ?: "Expression invalide.") }
    }
}

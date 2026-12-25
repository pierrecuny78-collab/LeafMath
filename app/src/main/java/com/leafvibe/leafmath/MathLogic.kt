package com.leafvibe.leafmath

import java.text.Normalizer
import java.util.Locale
import kotlin.math.*

data class MathEntry(
    val id: Long,
    val title: String,
    val category: String,
    val expression: String,
    val explanation: String,
    val kind: String = "Formule",
    val favorite: Boolean = false,
    val collection: String = "Bibliothèque",
    val tags: String = "",
    val note: String = "",
    val result: String = "",
    val calculatorId: String = "",
    val inputsJson: String = "",
    val destination: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class CustomCategory(
    val id: String,
    val name: String,
    val universe: String = "Mes catégories",
    val parent: String = "",
    val custom: Boolean = true,
    val hidden: Boolean = false,
    val color: String = "Vert",
    val order: Int = 0
)

data class Destination(
    val categoryKey: String,
    val collection: String = "Mes calculs",
    val folderUri: String = "",
    val folderName: String = ""
)

data class MathSettings(
    val calm: Boolean = false,
    val dark: Boolean = true,
    val precision: Int = 6,
    val angleDegrees: Boolean = true,
    val accent: String = "Vert"
)

data class InputDef(val key: String, val label: String, val unit: String = "", val default: String = "", val hint: String = "")

enum class CalcKind {
    PRODUCT, RATIO, LINEAR, PERCENT_OF, PERCENT_CHANGE, DISCOUNT, TAX_ADD, TAX_REMOVE,
    AREA_RECT, AREA_CIRCLE, AREA_TRIANGLE, VOLUME_BOX, VOLUME_CYLINDER, PYTHAGORAS, HYPOTENUSE_ANGLE,
    SIMPLE_INTEREST, COMPOUND, LOAN, OHM_VOLTAGE, OHM_CURRENT, OHM_RESISTANCE, ELECTRIC_POWER,
    ENERGY_COST, RESISTORS_PARALLEL, CAPACITORS_SERIES, SPEED, TRAVEL_TIME, FUEL,
    BMI, BMR, CONCRETE, CONCRETE_BAGS, PAINT, TILES, BRICKS, GEAR, TORQUE_POWER, RPM_LINEAR,
    MOLARITY, DILUTION, PH, QUADRATIC, MEAN, MEDIAN, STDDEV, COMBINATION, PERMUTATION,
    CONVERSION, RECIPE_SCALE, UNIT_PRICE, MARGIN, DATE_DIFF, BASE_CONVERT, SUBNET,
    DENSITY, PRESSURE, FORCE, KINETIC, POTENTIAL, FREQUENCY, WAVELENGTH, DILUTION_RATIO,
    SLOPE, DISTANCE_POINTS, CIRCLE, SPHERE, CONE, TRAPEZOID, ANGLE_SUM, FACTORIAL_GCD, NOTE_FREQ
}

data class CalculatorDef(
    val id: String,
    val title: String,
    val universe: String,
    val category: String,
    val subcategory: String,
    val formula: String,
    val inputs: List<InputDef>,
    val outputUnit: String,
    val kind: CalcKind,
    val factor: Double = 1.0,
    val offset: Double = 0.0,
    val explanation: String = "",
    val keywords: String = "",
    val warning: String = ""
) {
    val path: String get() = "$universe › $category › $subcategory"
    val searchText: String get() = normalizeText("$title $universe $category $subcategory $formula $keywords ${inputs.joinToString(" ") { it.label }}")
}

data class CalcResult(val value: Double?, val display: String, val steps: List<String>, val extra: String = "")

fun normalizeText(s: String): String =
    Normalizer.normalize(s.lowercase(Locale.FRENCH), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "").replace("œ", "oe").replace("æ", "ae")

fun slug(s: String): String = normalizeText(s).replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "sans-nom" }

fun formatNumber(value: Double, precision: Int = 6): String {
    if (!value.isFinite()) return "Non défini"
    val p = precision.coerceIn(0, 12)
    val text = if (abs(value) < 1e15 && value % 1.0 == 0.0 && p >= 0) {
        if (p == 0) value.toLong().toString() else value.toLong().toString()
    } else {
        String.format(Locale.US, "%.${p}f", value).trimEnd('0').trimEnd('.')
    }
    return text.replace(".", ",")
}

fun parseNumber(raw: String): Double? = raw.trim().replace(" ", "").replace(",", ".").toDoubleOrNull()

class MathEvaluator(private val input: String, private val angleDegrees: Boolean = true) {
    private var pos = 0
    private fun skip() { while (pos < input.length && input[pos].isWhitespace()) pos++ }
    private fun peek(): Char? { skip(); return input.getOrNull(pos) }
    private fun eat(c: Char): Boolean { skip(); if (pos < input.length && input[pos] == c) { pos++; return true }; return false }
    private fun expression(): Double {
        var x = term()
        while (true) x = when { eat('+') -> x + term(); eat('-') || eat('−') -> x - term(); else -> return x }
    }
    private fun term(): Double {
        var x = unary()
        while (true) {
            x = when {
                eat('*') || eat('×') -> x * unary()
                eat('/') || eat('÷') -> { val d = unary(); if (d == 0.0) error("Division par zéro"); x / d }
                peek()?.let { it.isDigit() || it.isLetter() || it == '(' } == true -> x * unary()
                else -> return x
            }
        }
    }
    private fun power(): Double {
        val base = atom()
        return if (eat('^')) base.pow(unary()) else base
    }
    private fun unary(): Double = when {
        eat('+') -> unary()
        eat('-') || eat('−') -> -unary()
        else -> power()
    }
    private fun angle(x: Double) = if (angleDegrees) Math.toRadians(x) else x
    private fun inverseAngle(x: Double) = if (angleDegrees) Math.toDegrees(x) else x
    private fun atom(): Double {
        skip()
        if (pos < input.length && input[pos].isLetter()) {
            val start = pos
            while (pos < input.length && (input[pos].isLetter() || input[pos].isDigit())) pos++
            val name = input.substring(start, pos).lowercase(Locale.ROOT)
            when (name) {
                "pi" -> return postfix(PI)
                "tau" -> return postfix(2 * PI)
                "e" -> return postfix(E)
                "phi" -> return postfix((1 + sqrt(5.0)) / 2)
            }
            if (!eat('(')) error("Parenthèses attendues après $name")
            val arg = expression()
            if (!eat(')')) error("Parenthèse manquante")
            val value = when (name) {
                "sqrt" -> { if (arg < 0) error("Racine négative"); sqrt(arg) }
                "cbrt" -> cbrt(arg)
                "sin" -> sin(angle(arg)); "cos" -> cos(angle(arg))
                "tan" -> { val r = angle(arg); if (abs(cos(r)) < 1e-12) error("Tangente non définie"); tan(r) }
                "asin" -> { if (arg !in -1.0..1.0) error("asin exige une valeur entre -1 et 1"); inverseAngle(asin(arg)) }
                "acos" -> { if (arg !in -1.0..1.0) error("acos exige une valeur entre -1 et 1"); inverseAngle(acos(arg)) }
                "atan" -> inverseAngle(atan(arg))
                "sinh" -> sinh(arg); "cosh" -> cosh(arg); "tanh" -> tanh(arg)
                "ln" -> { if (arg <= 0) error("ln exige un nombre positif"); ln(arg) }
                "log" -> { if (arg <= 0) error("log exige un nombre positif"); log10(arg) }
                "log2" -> { if (arg <= 0) error("log2 exige un nombre positif"); log2(arg) }
                "abs" -> abs(arg); "exp" -> exp(arg); "floor" -> floor(arg); "ceil" -> ceil(arg); "round" -> round(arg)
                else -> error("Fonction inconnue : $name")
            }
            return postfix(value)
        }
        if (eat('(')) { val v = expression(); if (!eat(')')) error("Parenthèse manquante"); return postfix(v) }
        skip(); val start = pos; var dot = false
        while (pos < input.length && (input[pos].isDigit() || (input[pos] == '.' && !dot))) {
            if (input[pos] == '.') dot = true; pos++
        }
        if (start == pos) error("Nombre attendu")
        return postfix(input.substring(start, pos).toDouble())
    }
    private fun postfix(initial: Double): Double {
        var value = initial
        while (true) when {
            eat('%') -> value /= 100.0
            eat('!') -> {
                if (value < 0 || value > 170 || value % 1.0 != 0.0) error("Factorielle : entier de 0 à 170 requis")
                var r = 1.0; for (n in 2..value.toInt()) r *= n; value = r
            }
            else -> return value
        }
    }
    fun calculate(): Double {
        val result = expression(); skip()
        if (pos != input.length) error("Symbole inattendu")
        if (!result.isFinite()) error("Résultat non défini")
        return result
    }
    companion object {
        fun evaluate(source: String, angleDegrees: Boolean = true, precision: Int = 10): Pair<String, String> = try {
            val value = MathEvaluator(source.replace(",", ".").replace("π", "pi"), angleDegrees).calculate()
            formatNumber(value, precision) to ""
        } catch (e: Throwable) { source to (e.message ?: "Expression invalide.") }
    }
}

object JsonMini {
    fun parse(text: String): Any? {
        val p = Parser(text); val v = p.value(); p.skip()
        if (!p.end()) error("JSON : contenu en trop")
        return v
    }
    fun stringify(value: Any?): String = when (value) {
        null -> "null"; is String -> quote(value); is Boolean -> value.toString()
        is Number -> if (value.toDouble().isFinite()) value.toString() else "null"
        is Map<*, *> -> value.entries.joinToString(",", "{", "}") { quote(it.key.toString()) + ":" + stringify(it.value) }
        is Iterable<*> -> value.joinToString(",", "[", "]") { stringify(it) }
        else -> quote(value.toString())
    }
    private fun quote(s: String): String = buildString {
        append('"')
        for (c in s) when (c) {
            '"' -> append("\\\""); '\\' -> append("\\\\"); '\n' -> append("\\n"); '\r' -> append("\\r"); '\t' -> append("\\t")
            else -> if (c.code < 32) append(String.format("\\u%04x", c.code)) else append(c)
        }
        append('"')
    }
    private class Parser(private val s: String) {
        var pos = 0
        fun end() = pos >= s.length
        fun skip() { while (pos < s.length && s[pos].isWhitespace()) pos++ }
        fun value(): Any? { skip(); if (end()) error("JSON vide"); return when (s[pos]) {
            '{' -> obj(); '[' -> arr(); '"' -> str(); 't' -> lit("true", true); 'f' -> lit("false", false); 'n' -> lit("null", null); else -> num()
        } }
        private fun lit(word: String, v: Any?): Any? { if (!s.startsWith(word, pos)) error("JSON invalide"); pos += word.length; return v }
        private fun obj(): Map<String, Any?> { pos++; skip(); val m = linkedMapOf<String, Any?>(); if (!end() && s[pos] == '}') { pos++; return m }
            while (true) { skip(); val k = str(); skip(); if (end() || s[pos] != ':') error("JSON : ':' attendu"); pos++; m[k] = value(); skip(); if (!end() && s[pos] == '}') { pos++; return m }; if (end() || s[pos] != ',') error("JSON : ',' attendue"); pos++ } }
        private fun arr(): List<Any?> { pos++; skip(); val l = mutableListOf<Any?>(); if (!end() && s[pos] == ']') { pos++; return l }
            while (true) { l += value(); skip(); if (!end() && s[pos] == ']') { pos++; return l }; if (end() || s[pos] != ',') error("JSON : ',' attendue"); pos++ } }
        private fun str(): String { if (end() || s[pos] != '"') error("JSON : texte attendu"); pos++; val b = StringBuilder()
            while (pos < s.length) { val c = s[pos++]; when (c) { '"' -> return b.toString(); '\\' -> { if (end()) error("JSON : échappement incomplet"); when (val e = s[pos++]) {
                '"' -> b.append('"'); '\\' -> b.append('\\'); '/' -> b.append('/'); 'b' -> b.append('\b'); 'f' -> b.append('\u000C'); 'n' -> b.append('\n'); 'r' -> b.append('\r'); 't' -> b.append('\t')
                'u' -> { if (pos + 4 > s.length) error("JSON : unicode incomplet"); b.append(s.substring(pos, pos + 4).toInt(16).toChar()); pos += 4 }
                else -> error("JSON : échappement inconnu") } }; else -> b.append(c) } }
            error("JSON : texte non fermé") }
        private fun num(): Double { val start = pos; while (pos < s.length && s[pos] in "-+0123456789.eE") pos++; if (start == pos) error("JSON : valeur invalide"); return s.substring(start, pos).toDouble() }
    }
}

@Suppress("UNCHECKED_CAST")
fun asMap(v: Any?): Map<String, Any?> = v as? Map<String, Any?> ?: emptyMap()
fun asList(v: Any?): List<Any?> = v as? List<Any?> ?: emptyList()
fun Any?.str(): String = this?.toString() ?: ""
fun Any?.dbl(): Double = (this as? Number)?.toDouble() ?: this?.toString()?.toDoubleOrNull() ?: 0.0
fun Any?.lng(): Long = (this as? Number)?.toLong() ?: this?.toString()?.toLongOrNull() ?: 0L
fun Any?.bool(): Boolean = this as? Boolean ?: this?.toString()?.toBooleanStrictOrNull() ?: false

fun entryToMap(e: MathEntry): Map<String, Any?> = linkedMapOf(
    "id" to e.id, "title" to e.title, "category" to e.category, "expression" to e.expression,
    "explanation" to e.explanation, "kind" to e.kind, "favorite" to e.favorite,
    "collection" to e.collection, "tags" to e.tags, "note" to e.note, "result" to e.result,
    "calculatorId" to e.calculatorId, "inputsJson" to e.inputsJson, "destination" to e.destination,
    "createdAt" to e.createdAt, "updatedAt" to e.updatedAt
)
fun entryFromMap(m: Map<String, Any?>, fallbackId: Long = 0): MathEntry = MathEntry(
    id = m["id"].lng().takeIf { it != 0L } ?: fallbackId,
    title = m["title"].str(), category = m["category"].str().ifBlank { "Sans catégorie" },
    expression = m["expression"].str(), explanation = m["explanation"].str(),
    kind = m["kind"].str().ifBlank { "Formule" }, favorite = m["favorite"].bool(),
    collection = m["collection"].str().ifBlank { "Bibliothèque" }, tags = m["tags"].str(), note = m["note"].str(),
    result = m["result"].str(), calculatorId = m["calculatorId"].str(), inputsJson = m["inputsJson"].str(),
    destination = m["destination"].str(), createdAt = m["createdAt"].lng(), updatedAt = m["updatedAt"].lng()
)
fun parseLegacyEntries(json: String?): List<MathEntry> {
    if (json.isNullOrBlank()) return emptyList()
    val root = runCatching { JsonMini.parse(json) }.getOrNull() ?: return emptyList()
    return asList(root).mapIndexedNotNull { i, v -> asMap(v).takeIf { it.isNotEmpty() }?.let { entryFromMap(it, i.toLong() + 1) } }
}
fun entriesToLegacyJson(entries: List<MathEntry>): String = JsonMini.stringify(entries.map { entryToMap(it) })

fun categoryToMap(c: CustomCategory): Map<String, Any?> = linkedMapOf("id" to c.id, "name" to c.name, "universe" to c.universe,
    "parent" to c.parent, "custom" to c.custom, "hidden" to c.hidden, "color" to c.color, "order" to c.order)
fun categoryFromMap(m: Map<String, Any?>): CustomCategory = CustomCategory(
    m["id"].str().ifBlank { slug(m["name"].str()) }, m["name"].str(), m["universe"].str().ifBlank { "Mes catégories" },
    m["parent"].str(), m["custom"].bool(), m["hidden"].bool(), m["color"].str().ifBlank { "Vert" }, m["order"].dbl().toInt())
fun destinationToMap(d: Destination): Map<String, Any?> = linkedMapOf("categoryKey" to d.categoryKey, "collection" to d.collection,
    "folderUri" to d.folderUri, "folderName" to d.folderName)
fun destinationFromMap(m: Map<String, Any?>): Destination = Destination(m["categoryKey"].str(),
    m["collection"].str().ifBlank { "Mes calculs" }, m["folderUri"].str(), m["folderName"].str())
fun calculatorToMap(c: CalculatorDef): Map<String, Any?> = linkedMapOf("id" to c.id, "title" to c.title, "universe" to c.universe,
    "category" to c.category, "subcategory" to c.subcategory, "formula" to c.formula,
    "inputs" to c.inputs.map { linkedMapOf("key" to it.key, "label" to it.label, "unit" to it.unit, "default" to it.default, "hint" to it.hint) },
    "outputUnit" to c.outputUnit, "kind" to c.kind.name, "factor" to c.factor, "offset" to c.offset,
    "explanation" to c.explanation, "keywords" to c.keywords, "warning" to c.warning)
fun calculatorFromMap(m: Map<String, Any?>): CalculatorDef? {
    val kind = runCatching { CalcKind.valueOf(m["kind"].str()) }.getOrNull() ?: return null
    val inputs = asList(m["inputs"]).map { val im = asMap(it); InputDef(im["key"].str(), im["label"].str(), im["unit"].str(), im["default"].str(), im["hint"].str()) }
        .filter { it.key.isNotBlank() && it.label.isNotBlank() }
    if (m["title"].str().isBlank() || inputs.isEmpty()) return null
    return CalculatorDef(m["id"].str().ifBlank { "pack-" + slug(m["title"].str()) }, m["title"].str(),
        m["universe"].str().ifBlank { "Packs importés" }, m["category"].str().ifBlank { "Calculateurs importés" },
        m["subcategory"].str().ifBlank { "Personnalisés" }, m["formula"].str(), inputs, m["outputUnit"].str(), kind,
        m["factor"].dbl().takeIf { it != 0.0 } ?: 1.0, m["offset"].dbl(), m["explanation"].str(), m["keywords"].str(), m["warning"].str())
}

data class ImportBundle(
    val entries: List<MathEntry> = emptyList(), val categories: List<CustomCategory> = emptyList(),
    val destinations: List<Destination> = emptyList(), val calculators: List<CalculatorDef> = emptyList(),
    val settings: MathSettings? = null
)
fun exportBundleJson(entries: List<MathEntry>, categories: List<CustomCategory>, destinations: List<Destination>,
                     calculators: List<CalculatorDef>, settings: MathSettings): String = JsonMini.stringify(linkedMapOf(
    "app" to "LeafMath", "version" to 4, "exportedAt" to System.currentTimeMillis(),
    "entries" to entries.map { entryToMap(it) }, "categories" to categories.map { categoryToMap(it) },
    "destinations" to destinations.map { destinationToMap(it) }, "calculators" to calculators.map { calculatorToMap(it) },
    "settings" to linkedMapOf("calm" to settings.calm, "dark" to settings.dark, "precision" to settings.precision,
        "angleDegrees" to settings.angleDegrees, "accent" to settings.accent)))
fun parseImportBundle(json: String): ImportBundle {
    val root = JsonMini.parse(json)
    if (root is List<*>) return ImportBundle(entries = parseLegacyEntries(json))
    val m = asMap(root)
    val settingsMap = asMap(m["settings"])
    return ImportBundle(
        entries = asList(m["entries"]).mapIndexedNotNull { i, v -> asMap(v).takeIf { it.isNotEmpty() }?.let { entryFromMap(it, i.toLong() + 1) } },
        categories = asList(m["categories"]).mapNotNull { asMap(it).takeIf { x -> x.isNotEmpty() }?.let(::categoryFromMap) },
        destinations = asList(m["destinations"]).mapNotNull { asMap(it).takeIf { x -> x.isNotEmpty() }?.let(::destinationFromMap) },
        calculators = asList(m["calculators"]).mapNotNull { calculatorFromMap(asMap(it)) },
        settings = if (settingsMap.isEmpty()) null else MathSettings(settingsMap["calm"].bool(), settingsMap["dark"].bool(),
            settingsMap["precision"].dbl().toInt().coerceIn(0, 12), settingsMap["angleDegrees"].bool(), settingsMap["accent"].str().ifBlank { "Vert" })
    )
}
data class MergeResult<T>(val items: List<T>, val added: Int, val updated: Int)
fun mergeEntries(existing: List<MathEntry>, incoming: List<MathEntry>): MergeResult<MathEntry> {
    val byId = existing.associateBy { it.id }.toMutableMap(); var added = 0; var updated = 0
    for (e in incoming) {
        val old = byId[e.id]
        if (old == null) { byId[e.id] = e; added++ } else {
            byId[e.id] = e.copy(favorite = old.favorite || e.favorite,
                note = e.note.ifBlank { old.note }, tags = e.tags.ifBlank { old.tags },
                collection = if (e.collection == "Bibliothèque" && old.collection != "Bibliothèque") old.collection else e.collection)
            updated++
        }
    }
    return MergeResult(byId.values.sortedByDescending { max(it.updatedAt, it.id) }, added, updated)
}
fun <T> mergeById(existing: List<T>, incoming: List<T>, id: (T) -> String): MergeResult<T> {
    val byId = existing.associateBy(id).toMutableMap(); var added = 0; var updated = 0
    for (item in incoming) { if (byId.containsKey(id(item))) updated++ else added++; byId[id(item)] = item }
    return MergeResult(byId.values.toList(), added, updated)
}
fun destinationFor(categoryKey: String, destinations: List<Destination>): Destination =
    destinations.firstOrNull { it.categoryKey == categoryKey }
        ?: destinations.firstOrNull { it.categoryKey == "*" }
        ?: Destination(categoryKey, "Mes calculs")

fun computeCalculator(def: CalculatorDef, raw: Map<String, String>, precision: Int = 6): CalcResult {
    fun v(key: String): Double {
        val input = def.inputs.firstOrNull { it.key == key }
        val text = raw[key]?.takeIf { it.isNotBlank() } ?: input?.default.orEmpty()
        return parseNumber(text) ?: error("Valeur manquante ou invalide : ${input?.label ?: key}")
    }
    fun list(key: String): List<Double> {
        val input = def.inputs.firstOrNull { it.key == key }
        val text = raw[key]?.takeIf { it.isNotBlank() } ?: input?.default.orEmpty()
        val values = text.split(Regex("[;\\s]+")).filter { it.isNotBlank() }.map { parseNumber(it) ?: error("Nombre invalide : $it") }
        if (values.isEmpty()) error("Entre au moins un nombre")
        return values
    }
    fun result(value: Double, steps: List<String>, extra: String = ""): CalcResult {
        if (!value.isFinite()) error("Résultat non défini")
        return CalcResult(value, formatNumber(value, precision) + if (def.outputUnit.isBlank()) "" else " ${def.outputUnit}", steps, extra)
    }
    fun positive(x: Double, label: String): Double { if (x <= 0) error("$label doit être positif"); return x }
    fun nonZero(x: Double, label: String): Double { if (x == 0.0) error("$label ne peut pas valoir zéro"); return x }
    val a = runCatching { v("a") }.getOrNull(); val b = runCatching { v("b") }.getOrNull()
    val c = runCatching { v("c") }.getOrNull(); val d = runCatching { v("d") }.getOrNull()
    return when (def.kind) {
        CalcKind.PRODUCT -> { val x = a!!; val y = b!!; val z = c ?: 1.0; result(x * y * z * def.factor + def.offset,
            listOf("${formatNumber(x)} × ${formatNumber(y)}" + if (c != null) " × ${formatNumber(z)}" else "", "Facteur : ${formatNumber(def.factor)}")) }
        CalcKind.RATIO, CalcKind.DENSITY, CalcKind.PRESSURE, CalcKind.SLOPE, CalcKind.MOLARITY, CalcKind.UNIT_PRICE ->
            result(a!! / nonZero(b!!, "Le diviseur") * def.factor, listOf("${formatNumber(a)} ÷ ${formatNumber(b)} = ${formatNumber(a / b)}"))
        CalcKind.LINEAR, CalcKind.CONVERSION -> result(a!! * def.factor + def.offset,
            listOf("${formatNumber(a)} × ${formatNumber(def.factor)}" + if (def.offset != 0.0) " + ${formatNumber(def.offset)}" else ""))
        CalcKind.PERCENT_OF -> result(a!! * b!! / 100.0, listOf("${formatNumber(b)} % de ${formatNumber(a)}", "${formatNumber(a)} × ${formatNumber(b)} ÷ 100"))
        CalcKind.PERCENT_CHANGE -> { val change = (b!! - a!!) / nonZero(a, "La valeur de départ") * 100
            result(change, listOf("Écart : ${formatNumber(b - a)}", "Écart ÷ départ × 100"), if (change >= 0) "Augmentation" else "Baisse") }
        CalcKind.DISCOUNT -> { val final = a!! * (1 - b!! / 100); result(final, listOf("Remise : ${formatNumber(a * b / 100)}", "Prix final : ${formatNumber(final)}")) }
        CalcKind.TAX_ADD -> result(a!! * (1 + b!! / 100), listOf("Taxe : ${formatNumber(a * b / 100)}", "Total TTC"))
        CalcKind.TAX_REMOVE -> result(a!! / (1 + b!! / 100), listOf("Prix TTC ÷ (1 + taux ÷ 100)"))
        CalcKind.AREA_RECT -> result(a!! * b!! * def.factor, listOf("Longueur × largeur"))
        CalcKind.AREA_CIRCLE -> result(PI * a!! * a * def.factor, listOf("π × rayon²"))
        CalcKind.AREA_TRIANGLE -> result(a!! * b!! / 2, listOf("Base × hauteur ÷ 2"))
        CalcKind.VOLUME_BOX -> result(a!! * b!! * c!! * def.factor, listOf("Longueur × largeur × hauteur"))
        CalcKind.VOLUME_CYLINDER -> result(PI * a!! * a * b!! * def.factor, listOf("π × rayon² × hauteur"))
        CalcKind.PYTHAGORAS -> result(sqrt(a!! * a + b!! * b), listOf("√(a² + b²)"))
        CalcKind.HYPOTENUSE_ANGLE -> { val hyp = a!! / cos(Math.toRadians(b!!)); result(hyp, listOf("Adjacent ÷ cos(angle)"),
            "Opposé ≈ ${formatNumber(a * tan(Math.toRadians(b)))}") }
        CalcKind.SIMPLE_INTEREST -> { val interest = a!! * b!! / 100 * c!!; result(a + interest,
            listOf("Intérêts : ${formatNumber(interest)}", "Capital + intérêts")) }
        CalcKind.COMPOUND -> { val total = a!! * (1 + b!! / 100).pow(c!!); result(total,
            listOf("Capital × (1 + taux) ^ durée", "Gains : ${formatNumber(total - a)}")) }
        CalcKind.LOAN -> { val monthlyRate = b!! / 100 / 12; val n = positive(c!!, "Le nombre de mois")
            val payment = if (monthlyRate == 0.0) a!! / n else a!! * monthlyRate / (1 - (1 + monthlyRate).pow(-n))
            result(payment, listOf("Taux mensuel : ${formatNumber(monthlyRate * 100)} %", "Coût total : ${formatNumber(payment * n)}"),
                "Intérêts totaux ≈ ${formatNumber(payment * n - a)}") }
        CalcKind.OHM_VOLTAGE -> result(a!! * b!!, listOf("U = R × I"))
        CalcKind.OHM_CURRENT -> result(a!! / nonZero(b!!, "La résistance"), listOf("I = U ÷ R"))
        CalcKind.OHM_RESISTANCE -> result(a!! / nonZero(b!!, "Le courant"), listOf("R = U ÷ I"))
        CalcKind.ELECTRIC_POWER -> result(a!! * b!! * def.factor, listOf("P = U × I"))
        CalcKind.ENERGY_COST -> { val kwh = a!! * b!! * (c ?: 1.0) / 1000; val cost = kwh * (d ?: 0.0)
            result(if (d == null) kwh else cost, listOf("Énergie : ${formatNumber(kwh)} kWh", "Coût = kWh × prix du kWh")) }
        CalcKind.RESISTORS_PARALLEL -> { val values = list("a").map { positive(it, "Chaque résistance") }
            result(1 / values.sumOf { 1 / it }, listOf("1 ÷ somme des inverses")) }
        CalcKind.CAPACITORS_SERIES -> { val values = list("a").map { positive(it, "Chaque capacité") }
            result(1 / values.sumOf { 1 / it }, listOf("Série : 1 ÷ somme des inverses")) }
        CalcKind.SPEED -> result(a!! / nonZero(b!!, "La durée") * def.factor, listOf("Distance ÷ durée"))
        CalcKind.TRAVEL_TIME -> { val hours = a!! / nonZero(b!!, "La vitesse"); result(hours * def.factor,
            listOf("Distance ÷ vitesse"), "Durée ≈ ${formatNumber(hours)} h, soit ${formatNumber(hours * 60)} min") }
        CalcKind.FUEL -> { val liters = a!! * b!! / 100; val cost = liters * (c ?: 0.0)
            result(if (c == null) liters else cost, listOf("Carburant : ${formatNumber(liters)} L", "Coût = litres × prix au litre")) }
        CalcKind.BMI -> { val bmi = a!! / (b!! * b); val label = when { bmi < 18.5 -> "Insuffisance pondérale (repère)"; bmi < 25 -> "Zone de référence"; bmi < 30 -> "Surpoids (repère)"; else -> "Obésité (repère)" }
            result(bmi, listOf("Masse ÷ taille²"), label) }
        CalcKind.BMR -> { val base = 10 * a!! + 6.25 * b!! - 5 * c!! + def.offset; result(base * (d ?: 1.0),
            listOf("Mifflin-St Jeor", "Puis × niveau d’activité si renseigné")) }
        CalcKind.CONCRETE -> { val volume = a!! * b!! * c!!; result(volume * def.factor,
            listOf("Volume : ${formatNumber(volume)} m³", "Marge/pertes selon facteur ${formatNumber(def.factor)}")) }
        CalcKind.CONCRETE_BAGS -> { val volume = a!! * b!! * c!!; val bags = ceil(volume * def.factor / positive(d ?: 0.035, "Le rendement par sac"))
            result(bags, listOf("Volume : ${formatNumber(volume)} m³", "Sacs arrondis au supérieur")) }
        CalcKind.PAINT -> { val area = a!! * b!! - (c ?: 0.0); val liters = max(0.0, area) * (d ?: 2.0) / positive(def.factor, "Le rendement")
            result(liters, listOf("Surface nette : ${formatNumber(max(0.0, area))} m²", "Couches : ${formatNumber(d ?: 2.0)}")) }
        CalcKind.TILES -> { val area = a!! * b!!; val tileArea = c!! * (d ?: c); val count = ceil(area / positive(tileArea, "La surface d’un carreau") * def.factor)
            result(count, listOf("Surface : ${formatNumber(area)} m²", "Marge de coupe incluse selon facteur")) }
        CalcKind.BRICKS -> { val area = a!! * b!!; val count = ceil(area * def.factor); result(count,
            listOf("Surface : ${formatNumber(area)} m²", "Unités au m² : ${formatNumber(def.factor)}")) }
        CalcKind.GEAR -> result(b!! / nonZero(a!!, "Les dents d’entrée") * def.factor, listOf("Dents sortie ÷ dents entrée"),
            "Vitesse de sortie ≈ ${formatNumber((c ?: 0.0) * a / b)} tr/min si entrée renseignée")
        CalcKind.TORQUE_POWER -> result(a!! * b!! * 2 * PI / 60 / 1000, listOf("Couple × vitesse angulaire", "Résultat en kW"))
        CalcKind.RPM_LINEAR -> result(PI * a!! * b!! / 60 * def.factor, listOf("π × diamètre × tours/min ÷ 60"))
        CalcKind.DILUTION -> result(a!! * b!! / nonZero(c!!, "Le volume final"), listOf("C1 × V1 ÷ V2"))
        CalcKind.DILUTION_RATIO -> result(a!! / nonZero(b!!, "Le total") * def.factor, listOf("Part ÷ total"))
        CalcKind.PH -> { positive(a!!, "La concentration"); result(-log10(a), listOf("pH = −log10([H+])")) }
        CalcKind.QUADRATIC -> { nonZero(a!!, "a"); val delta = b!! * b - 4 * a * c!!
            if (delta < 0) CalcResult(null, "Aucune racine réelle", listOf("Δ = ${formatNumber(delta)}"), "Δ < 0")
            else { val x1 = (-b - sqrt(delta)) / (2 * a); val x2 = (-b + sqrt(delta)) / (2 * a)
                CalcResult(x1, "x₁ = ${formatNumber(x1, precision)} ; x₂ = ${formatNumber(x2, precision)}",
                    listOf("Δ = b² − 4ac = ${formatNumber(delta)}", "x = (−b ± √Δ) ÷ 2a")) } }
        CalcKind.MEAN -> { val values = list("a"); result(values.average(), listOf("Somme ÷ nombre de valeurs", "n = ${values.size}")) }
        CalcKind.MEDIAN -> { val values = list("a").sorted(); val mid = values.size / 2
            result(if (values.size % 2 == 1) values[mid] else (values[mid - 1] + values[mid]) / 2, listOf("Valeur centrale après tri")) }
        CalcKind.STDDEV -> { val values = list("a"); val mean = values.average(); val variance = values.sumOf { (it - mean).pow(2) } / values.size
            result(sqrt(variance), listOf("Moyenne : ${formatNumber(mean)}", "Écart-type population")) }
        CalcKind.COMBINATION, CalcKind.PERMUTATION -> { val n = a!!.toInt(); val k = b!!.toInt()
            if (n < 0 || k < 0 || k > n || n > 170) error("Il faut 0 ≤ k ≤ n ≤ 170")
            var value = 1.0; val terms = if (def.kind == CalcKind.PERMUTATION) k else min(k, n - k)
            for (i in 1..terms) value = value * (n - terms + i) / i
            if (def.kind == CalcKind.PERMUTATION) { value = 1.0; for (i in 0 until k) value *= (n - i) }
            result(value, listOf(if (def.kind == CalcKind.COMBINATION) "n! ÷ (k!(n−k)!)" else "n! ÷ (n−k)!")) }
        CalcKind.RECIPE_SCALE -> result(a!! * c!! / nonZero(b!!, "Les portions de départ"), listOf("Quantité × portions voulues ÷ portions de départ"))
        CalcKind.MARGIN -> { val margin = (b!! - a!!) / nonZero(b, "Le prix de vente") * 100
            result(margin, listOf("Bénéfice : ${formatNumber(b - a)}", "Bénéfice ÷ prix de vente × 100")) }
        CalcKind.DATE_DIFF -> { val start = parseDateDays(raw["a"].orEmpty()); val end = parseDateDays(raw["b"].orEmpty())
            result(abs(end - start).toDouble(), listOf("Différence absolue entre les deux dates"), if (end >= start) "La seconde date est après la première" else "La seconde date est avant la première") }
        CalcKind.BASE_CONVERT -> { val from = (b ?: 10.0).toInt(); val to = (c ?: 16.0).toInt()
            if (from !in 2..36 || to !in 2..36) error("Les bases doivent être entre 2 et 36")
            val text = raw["a"].orEmpty().trim().ifBlank { def.inputs.first().default }
            val value = text.toLongOrNull(from) ?: error("Nombre invalide en base $from")
            CalcResult(value.toDouble(), value.toString(to).uppercase(Locale.ROOT), listOf("Base $from → décimal $value → base $to")) }
        CalcKind.SUBNET -> { val prefix = a!!.toInt(); if (prefix !in 0..32) error("Préfixe entre 0 et 32")
            val hosts = if (prefix >= 31) (1L shl (32 - prefix)) else (1L shl (32 - prefix)) - 2
            result(hosts.toDouble(), listOf("Adresses totales : ${1L shl (32 - prefix)}", "Hôtes utilisables classiques")) }
        CalcKind.FORCE -> result(a!! * b!!, listOf("F = m × a"))
        CalcKind.KINETIC -> result(0.5 * a!! * b!! * b, listOf("Ec = ½ × m × v²"))
        CalcKind.POTENTIAL -> result(a!! * 9.80665 * b!!, listOf("Ep = m × g × h", "g = 9,80665 m/s²"))
        CalcKind.FREQUENCY -> result(1 / nonZero(a!!, "La période"), listOf("f = 1 ÷ T"))
        CalcKind.NOTE_FREQ -> result(440.0 * 2.0.pow(a!! / 12.0), listOf("f = 440 × 2^(demi-tons ÷ 12)"))
        CalcKind.WAVELENGTH -> result(a!! / nonZero(b!!, "La fréquence"), listOf("λ = vitesse ÷ fréquence"))
        CalcKind.DISTANCE_POINTS -> result(hypot(c!! - a!!, d!! - b!!), listOf("√((x₂−x₁)² + (y₂−y₁)²)"))
        CalcKind.CIRCLE -> result(2 * PI * a!! * def.factor, listOf(if (def.factor == 1.0) "Circonférence = 2πr" else "Aire = πr²"))
        CalcKind.SPHERE -> result(4.0 / 3.0 * PI * a!!.pow(3) * def.factor, listOf("Volume = 4/3 πr³"))
        CalcKind.CONE -> result(PI * a!! * a * b!! / 3, listOf("Volume = πr²h ÷ 3"))
        CalcKind.TRAPEZOID -> result((a!! + b!!) * c!! / 2, listOf("(grande base + petite base) × hauteur ÷ 2"))
        CalcKind.ANGLE_SUM -> result(180 - a!! - b!!, listOf("180° − les deux angles connus"))
        CalcKind.FACTORIAL_GCD -> { var x = abs(a!!.toLong()); var y = abs(b!!.toLong())
            if (x == 0L && y == 0L) error("PGCD non défini pour 0 et 0")
            while (y != 0L) { val t = x % y; x = y; y = t }
            result(x.toDouble(), listOf("Algorithme d’Euclide"), "PPCM ≈ ${if (x == 0L) 0 else abs(a.toLong() * b.toLong()) / x}") }
    }
}

fun parseDateDays(text: String): Long {
    val parts = text.trim().split(Regex("[/\\-.]")).map { it.toIntOrNull() ?: error("Date au format JJ/MM/AAAA") }
    if (parts.size != 3) error("Date au format JJ/MM/AAAA")
    val (day, month, year) = if (parts[0] > 31) Triple(parts[2], parts[1], parts[0]) else Triple(parts[0], parts[1], parts[2])
    if (month !in 1..12 || day !in 1..31 || year !in 1..9999) error("Date invalide")
    val y = if (month <= 2) year - 1 else year
    val era = floorDiv(y, 400); val yoe = y - era * 400
    val mp = (month + 9) % 12; val doy = (153 * mp + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097L + doe - 719468L
}
private fun floorDiv(a: Int, b: Int): Int = if (a >= 0) a / b else -((-a + b - 1) / b)

fun searchCalculators(calculators: List<CalculatorDef>, query: String): List<CalculatorDef> {
    val q = normalizeText(query).trim(); if (q.isBlank()) return calculators
    val terms = q.split(Regex("\\s+")).filter { it.isNotBlank() }
    val scored = mutableListOf<Pair<CalculatorDef, Int>>()
    for (calc in calculators) {
        val text = calc.searchText
        if (terms.all { term -> text.contains(term) }) {
            var score = 0
            for (term in terms) score += if (normalizeText(calc.title).contains(term)) 3 else 1
            scored += calc to score
        }
    }
    return scored.sortedByDescending { it.second }.map { it.first }
}

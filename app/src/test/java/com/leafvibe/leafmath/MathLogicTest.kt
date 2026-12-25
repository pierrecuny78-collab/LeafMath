package com.leafvibe.leafmath

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class MathLogicTest {
    private fun close(expected: Double, actual: Double?, delta: Double = 1e-6) {
        assertNotNull(actual); assertTrue("attendu $expected, obtenu $actual", abs(expected - actual!!) <= delta)
    }
    private fun calc(id: String): CalculatorDef = builtInCalculators.first { it.id == id }

    @Test fun parserPrioritiesAndSigns() {
        assertEquals("-4", MathEvaluator.evaluate("-2^2").first)
        assertEquals("0,25", MathEvaluator.evaluate("2^-2").first)
        assertEquals("14", MathEvaluator.evaluate("2+3*4").first)
        assertEquals("20", MathEvaluator.evaluate("(2+3)*4").first)
        assertTrue(MathEvaluator.evaluate("2pi/2").first.startsWith("3,14159"))
    }
    @Test fun parserFunctionsAndErrors() {
        assertEquals("1", MathEvaluator.evaluate("sin(90)").first)
        assertEquals("1", MathEvaluator.evaluate("sin(pi/2)", angleDegrees = false).first)
        assertTrue(MathEvaluator.evaluate("1/0").second.contains("zéro"))
        assertTrue(MathEvaluator.evaluate("sqrt(-1)").second.contains("Racine"))
        assertEquals("120", MathEvaluator.evaluate("5!").first)
    }
    @Test fun catalogIsGiantAndHonest() {
        val stats = catalogStats(builtInCalculators)
        assertTrue(stats.universes >= 12)
        assertTrue(stats.categories >= 72)
        assertTrue(stats.subcategories >= 288)
        assertTrue(stats.calculators >= 650)
        assertTrue(stats.nodes >= 1000)
        assertEquals(builtInCalculators.size, builtInCalculators.map { it.id }.distinct().size)
        assertTrue(builtInCalculators.all { it.inputs.isNotEmpty() && it.formula.isNotBlank() })
    }
    @Test fun captureParitySearch() {
        for (query in listOf("béton", "câble", "engrenage", "chimie", "mph", "pied à coulisse", "maison", "vitesse")) {
            assertTrue("recherche $query", searchCalculators(builtInCalculators, query).isNotEmpty())
        }
    }
    @Test fun constructionCalculators() {
        close(3.15, computeCalculator(calc("calc-volume-de-beton-d-une-dalle"),
            mapOf("a" to "5", "b" to "4", "c" to "0,15")).value)
        close(2.1, computeCalculator(calc("calc-surface-a-peindre-et-litres"),
            mapOf("a" to "5", "b" to "2,5", "c" to "2", "d" to "2")).value)
        assertTrue(computeCalculator(calc("calc-nombre-de-parpaings"), mapOf("a" to "6", "b" to "2,5")).value!! > 150)
    }
    @Test fun electricAndMechanicalCalculators() {
        close(50.0, computeCalculator(calc("calc-loi-d-ohm-tension"), mapOf("a" to "100", "b" to "0,5")).value)
        close(2300.0, computeCalculator(calc("calc-puissance-electrique"), mapOf("a" to "230", "b" to "10")).value)
        close(2.0, computeCalculator(calc("calc-rapport-d-engrenages"), mapOf("a" to "20", "b" to "40", "c" to "1500")).value)
        close(10.0, computeCalculator(calc("calc-autonomie-d-une-batterie"), mapOf("a" to "100", "b" to "12", "c" to "120")).value)
    }
    @Test fun scienceTransportMoneyCalculators() {
        close(3.0, computeCalculator(calc("calc-ph-depuis-la-concentration"), mapOf("a" to "0,001")).value)
        close(96.56064, computeCalculator(calc("calc-conversion-mph-vers-km-h"), mapOf("a" to "60")).value, 1e-4)
        close(120.0, computeCalculator(calc("calc-tva-ajouter"), mapOf("a" to "100", "b" to "20")).value)
        assertTrue(computeCalculator(calc("calc-mensualite-de-credit"),
            mapOf("a" to "10000", "b" to "4", "c" to "60")).value!! in 180.0..190.0)
    }
    @Test fun digitalHealthDailyCalculators() {
        val base = computeCalculator(calc("calc-conversion-de-base"), mapOf("a" to "255", "b" to "10", "c" to "16"))
        assertEquals("FF", base.display)
        close(254.0, computeCalculator(calc("calc-hotes-d-un-sous-reseau-ipv4"), mapOf("a" to "24")).value)
        assertTrue(computeCalculator(calc("calc-imc"), mapOf("a" to "70", "b" to "1,75")).value!! in 22.0..23.5)
        close(300.0, computeCalculator(calc("calc-proportions-d-une-recette"),
            mapOf("a" to "200", "b" to "4", "c" to "6")).value)
        close(880.0, computeCalculator(calc("calc-frequence-d-une-note"), mapOf("a" to "12")).value, 1e-6)
    }
    @Test fun statsAndQuadratic() {
        close(14.25, computeCalculator(calc("calc-moyenne-d-une-serie"), mapOf("a" to "10 12 15 20")).value)
        close(13.5, computeCalculator(calc("calc-mediane-d-une-serie"), mapOf("a" to "10 12 15 20")).value)
        val q = computeCalculator(calc("calc-equation-du-second-degre"), mapOf("a" to "1", "b" to "-5", "c" to "6"))
        assertTrue(q.display.contains("2") && q.display.contains("3"))
    }
    @Test fun legacyMigrationPreservesEntries() {
        val legacy = """[{"id":7,"title":"Pythagore","category":"Géométrie","expression":"a²+b²=c²","explanation":"Triangle","kind":"Formule","favorite":true}]"""
        val entries = parseLegacyEntries(legacy)
        assertEquals(1, entries.size); assertEquals(7L, entries[0].id); assertTrue(entries[0].favorite)
        assertEquals("Bibliothèque", entries[0].collection)
        val roundTrip = parseLegacyEntries(entriesToLegacyJson(entries))
        assertEquals(entries, roundTrip)
    }
    @Test fun exportImportRoundTripNoDuplicates() {
        val entries = listOf(MathEntry(42, "Béton", "Béton et maçonnerie", "V=L×l×h", "Dalle", "Calcul",
            favorite = true, collection = "Chantier", result = "3 m³", destination = "Béton et maçonnerie › Chantier"))
        val categories = listOf(CustomCategory("perso-test", "Mes chantiers"))
        val destinations = listOf(Destination("Béton et maçonnerie", "Chantier", "content://tree/test", "Chantiers"))
        val calculators = listOf(builtInCalculators.first().copy(id = "pack-test", title = "Calculateur pack"))
        val json = exportBundleJson(entries, categories, destinations, calculators, MathSettings(calm = true, precision = 4))
        val bundle = parseImportBundle(json)
        assertEquals(entries, bundle.entries); assertEquals(categories, bundle.categories)
        assertEquals(destinations, bundle.destinations); assertEquals(1, bundle.calculators.size)
        val merged = mergeEntries(entries, bundle.entries)
        assertEquals(0, merged.added); assertEquals(1, merged.updated); assertEquals(1, merged.items.size)
        assertTrue(merged.items[0].favorite)
    }
    @Test fun destinationsAndCategoriesMerge() {
        val dest = destinationFor("Béton et maçonnerie", listOf(Destination("*", "Partout"), Destination("Béton et maçonnerie", "Chantier")))
        assertEquals("Chantier", dest.collection)
        val merged = mergeById(listOf(CustomCategory("a", "A")), listOf(CustomCategory("a", "A2"), CustomCategory("b", "B"))) { it.id }
        assertEquals(1, merged.added); assertEquals(1, merged.updated); assertEquals(2, merged.items.size)
    }
    @Test fun generatedCalculatorsReallyCompute() {
        var checked = 0
        for (calc in builtInCalculators) {
            val values = calc.inputs.associate { it.key to it.default.ifBlank { "2" } }
            val result = runCatching { computeCalculator(calc, values) }.getOrNull()
            assertNotNull("calculateur ${calc.id} ${calc.title}", result)
            checked++
        }
        assertEquals(builtInCalculators.size, checked)
    }
}

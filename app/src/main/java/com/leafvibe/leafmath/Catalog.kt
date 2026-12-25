package com.leafvibe.leafmath

data class CategorySpec(val universe: String, val category: String, val subcategories: List<String>)
data class CatalogStats(val universes: Int, val categories: Int, val subcategories: Int, val calculators: Int, val formulas: Int, val nodes: Int)

private fun s(universe: String, category: String, subs: String) = CategorySpec(universe, category, subs.split("|"))
private fun i(key: String, label: String, unit: String = "", default: String = "") = InputDef(key, label, unit, default)

val categorySpecs: List<CategorySpec> = listOf(
    // Maths
    s("Maths", "Arithmétique", "Opérations|Fractions et pourcentages|Proportions|Nombres premiers et diviseurs"),
    s("Maths", "Algèbre", "Équations|Systèmes|Polynômes|Inéquations"),
    s("Maths", "Géométrie", "Triangles|Cercles|Surfaces|Volumes"),
    s("Maths", "Analyse", "Fonctions|Dérivées et variations|Suites|Limites et intégrales"),
    s("Maths", "Statistiques", "Moyennes et médianes|Dispersion|Séries de données|Indices et évolution"),
    s("Maths", "Probabilités et logique", "Probabilités|Combinatoire|Logique et ensembles|Jeux de hasard"),
    // Construction & maison
    s("Construction & maison", "Béton et maçonnerie", "Dalle et fondations|Dosage du béton|Parpaings et briques|Mortier et enduit"),
    s("Construction & maison", "Gros œuvre", "Terrassement|Charpente et toiture|Murs et cloisons|Escaliers"),
    s("Construction & maison", "Rénovation", "Peinture|Carrelage et sols|Placo et isolation|Portes et fenêtres"),
    s("Construction & maison", "Maison pièce par pièce", "Cuisine|Salle de bain|Chambre et salon|Garage et atelier"),
    s("Construction & maison", "Extérieur et jardin", "Terrasse et clôture|Piscine|Jardin et potager|Abri et véranda"),
    s("Construction & maison", "Devis et matériaux", "Quantités de matériaux|Prix et devis|Main-d’œuvre|Transport de matériaux"),
    // Électricité & énergie
    s("Électricité & énergie", "Circuits électriques", "Loi d’Ohm|Résistances|Condensateurs|Puissance électrique"),
    s("Électricité & énergie", "Installation électrique", "Section de câble|Chute de tension|Protection et disjoncteurs|Triphasé"),
    s("Électricité & énergie", "Énergie et consommation", "Consommation kWh|Facture d’énergie|Appareils électriques|Économies d’énergie"),
    s("Électricité & énergie", "Solaire et batteries", "Panneaux solaires|Batteries et autonomie|Onduleurs|Stockage"),
    s("Électricité & énergie", "Électronique", "Signaux et fréquences|Composants|Alimentations|Mesures électroniques"),
    s("Électricité & énergie", "Éclairage et chauffage", "Éclairage|Chauffage électrique|Climatisation|Ventilation"),
    // Mécanique & atelier
    s("Mécanique & atelier", "Engrenages et transmission", "Engrenages|Poulies et courroies|Chaînes|Rapports de transmission"),
    s("Mécanique & atelier", "Atelier et mesures", "Pied à coulisse et tolérances|Perçage et taraudage|Filetages|Mesures et conversions"),
    s("Mécanique & atelier", "Matériaux", "Poids des matériaux|Résistance des matériaux|Bois et menuiserie|Métal et soudure"),
    s("Mécanique & atelier", "Hydraulique et pneumatique", "Pression et débit|Vérins|Pompes|Air comprimé"),
    s("Mécanique & atelier", "Automobile technique", "Moteur et couple|Roues et pneus|Freinage|Consommation technique"),
    s("Mécanique & atelier", "Fabrication", "Impression 3D|CNC et découpe|Modélisme et échelles|Prototypes"),
    // Sciences
    s("Sciences", "Physique", "Mécanique|Énergie et forces|Ondes et fréquences|Thermodynamique"),
    s("Sciences", "Chimie et laboratoire", "Moles et molarité|Dilutions|pH et concentrations|Mélanges"),
    s("Sciences", "Astronomie et météo", "Distances spatiales|Planètes et Lune|Météo|Climat et environnement"),
    s("Sciences", "Terre et nature", "Géologie|Océans et rivières|Écologie|Agriculture scientifique"),
    s("Sciences", "Biologie", "Cellules et croissance|Génétique|Plantes|Animaux"),
    s("Sciences", "Optique et acoustique", "Lumière et lentilles|Son et décibels|Photo optique|Fréquences musicales"),
    // Transport
    s("Transport", "Vitesse et trajet", "Vitesse moyenne|Temps de trajet|Distance et allure|Conversion mph et km/h"),
    s("Transport", "Véhicules", "Automobile|Moto|Vélo|Véhicule électrique"),
    s("Transport", "Voyage et GPS", "Coordonnées et distances|Budget voyage|Fuseaux et durées|Cartes et échelles"),
    s("Transport", "Logistique", "Livraison|Stock et colis|Déménagement|Transport de charges"),
    s("Transport", "Aviation et nautisme", "Aviation|Bateau et voile|Train|Mobilité urbaine"),
    s("Transport", "Carburant et coûts", "Consommation|Prix du trajet|Péages et stationnement|Location de véhicule"),
    // Argent & entreprise
    s("Argent & entreprise", "Budget et prix", "Budget familial|Prix unitaires|Remises et soldes|Partage de facture"),
    s("Argent & entreprise", "Banque et crédit", "Crédit et mensualités|Épargne et intérêts|Investissement|Assurance"),
    s("Argent & entreprise", "Immobilier", "Achat et frais|Location et loyers|Rendement locatif|Travaux et valeur"),
    s("Argent & entreprise", "Entreprise", "Devis et factures|Marge et bénéfice|Stocks|Gestion de projet"),
    s("Argent & entreprise", "Impôts et paie", "Salaire et heures|TVA et taxes|Retraite|Charges et cotisations"),
    s("Argent & entreprise", "Commerce", "Vente et e-commerce|Marketing|Achats et fournisseurs|Import-export"),
    // Numérique & création
    s("Numérique & création", "Informatique", "Bases et nombres|Données et fichiers|Algorithmique|Programmation"),
    s("Numérique & création", "Réseaux et données", "IP et sous-réseaux|Débit et transfert|Cloud et sauvegarde|Statistiques de données"),
    s("Numérique & création", "Photo et vidéo", "Résolution et ratio|Vidéo et débit|Photo et exposition|Montage et durée"),
    s("Numérique & création", "Audio et musique", "Tempo et mesures|Fréquences et notes|Audio numérique|Durées musicales"),
    s("Numérique & création", "Design et impression", "Imprimerie et papier|Couleurs et formats|Textile et broderie|Design et proportions"),
    s("Numérique & création", "Jeux et 3D", "Jeux vidéo|Modélisation 3D|Rendu|Probabilités de jeu"),
    // Santé & sport
    s("Santé & sport", "Nutrition", "Calories|Protéines et macros|Hydratation|Portions"),
    s("Santé & sport", "Sport", "Course à pied|Musculation|Cyclisme|Natation et sports"),
    s("Santé & sport", "Corps et mesures", "IMC et masse|Métabolisme|Fréquence cardiaque|Sommeil"),
    s("Santé & sport", "Récupération", "Repos et charge|Progression|Objectifs|Bien-être"),
    s("Santé & sport", "Cuisine santé", "Recettes équilibrées|Substitutions|Conservation|Menus"),
    s("Santé & sport", "Activités extérieures", "Randonnée|Escalade|Plongée et voile|Ski et trail"),
    // Quotidien & loisirs
    s("Quotidien & loisirs", "Cuisine et recettes", "Proportions de recettes|Pâtisserie|Conversions cuisine|Menus et courses"),
    s("Quotidien & loisirs", "Temps et dates", "Durées|Dates et âges|Calendriers|Plannings"),
    s("Quotidien & loisirs", "Éducation", "Notes et moyennes|Examens et concours|Lecture et mémoire|Sciences scolaires"),
    s("Quotidien & loisirs", "Jeux et probabilités", "Dés et cartes|Loterie et chances|Jeux de société|Collections"),
    s("Quotidien & loisirs", "Textile et maison", "Couture|Tailles et vêtements|Nettoyage et dosages|Rangements"),
    s("Quotidien & loisirs", "Événements", "Fêtes et invités|Cadeaux et budget|Anniversaires|Voyages personnels"),
    // Métiers & nature
    s("Métiers & nature", "Artisanat", "Boulangerie et pâtisserie|Coiffure et esthétique|Horlogerie et bijouterie|Réparation et entretien"),
    s("Métiers & nature", "Agriculture et animaux", "Potager et maraîchage|Élevage|Apiculture|Animaux de compagnie"),
    s("Métiers & nature", "Commerce et services", "Restauration|Services à la personne|Événementiel|Formation"),
    s("Métiers & nature", "Industrie", "Production|Qualité et tolérances|Maintenance|Sécurité"),
    s("Métiers & nature", "Création", "Arts et design|Spectacle et cinéma|Photographie|Écriture et édition"),
    s("Métiers & nature", "Loisirs spécialisés", "Pêche et chasse|Astronomie amateur|Modélisme|Collections spécialisées"),
    // Bibliothèque & projets
    s("Bibliothèque & projets", "Formules", "Formules mathématiques|Formules sciences|Formules chantier|Formules personnelles"),
    s("Bibliothèque & projets", "Mes projets", "Budget de projet|Temps de projet|Progression|Objectifs"),
    s("Bibliothèque & projets", "Projets Leaf", "APK et versions|Dépôts GitHub|Catégories Leaf|Idées et prototypes"),
    s("Bibliothèque & projets", "Collections", "Collections de calculs|Favoris|Récents|Aléatoire"),
    s("Bibliothèque & projets", "Packs et imports", "Packs JSON|Calculateurs importés|Catégories importées|Sauvegardes"),
    s("Bibliothèque & projets", "Historique et favoris", "Historique des calculs|Calculs favoris|Notes et étiquettes|Destinations")
)

val universeSymbols = mapOf(
    "Maths" to "∑", "Construction & maison" to "🏠", "Électricité & énergie" to "⚡",
    "Mécanique & atelier" to "⚙", "Sciences" to "🔬", "Transport" to "🚗",
    "Argent & entreprise" to "€", "Numérique & création" to "💻", "Santé & sport" to "♥",
    "Quotidien & loisirs" to "☀", "Métiers & nature" to "🌿", "Bibliothèque & projets" to "🍃"
)

private fun warningFor(universe: String, category: String): String = when {
    universe.contains("Construction") || category.contains("électrique", true) || universe.contains("Électricité") ->
        "Estimation de calcul : vérifier les normes et, pour la sécurité, un professionnel qualifié."
    universe.contains("Santé") -> "Repère général uniquement, pas un avis médical."
    universe.contains("Argent") -> "Estimation : vérifier contrat, taux, taxes et conditions réelles."
    else -> ""
}

private fun generatedCalculators(spec: CategorySpec, sub: String): List<CalculatorDef> {
    val baseId = slug("${spec.universe}-${spec.category}-$sub")
    val warning = warningFor(spec.universe, spec.category)
    fun def(suffix: String, title: String, formula: String, inputs: List<InputDef>, unit: String, kind: CalcKind, factor: Double = 1.0, expl: String) =
        CalculatorDef("$baseId-$suffix", "$sub — $title", spec.universe, spec.category, sub, formula, inputs, unit, kind, factor,
            explanation = expl, keywords = "$sub ${spec.category} ${spec.universe}", warning = warning)
    return when (spec.universe) {
        "Construction & maison" -> listOf(
            def("surface", "surface", "Surface = longueur × largeur", listOf(i("a", "Longueur", "m", "5"), i("b", "Largeur", "m", "4")), "m²", CalcKind.AREA_RECT, expl = "Surface utile avant marges et découpes."),
            def("cout", "quantité et coût", "Coût = quantité × prix unitaire", listOf(i("a", "Quantité", "", "10"), i("b", "Prix unitaire", "€", "25"), i("c", "Facteur / marge", "", "1")), "€", CalcKind.PRODUCT, expl = "Ajoute une marge avec le facteur, par exemple 1,1 pour +10 %.")
        )
        "Électricité & énergie" -> listOf(
            def("puissance", "puissance", "P = U × I", listOf(i("a", "Tension", "V", "230"), i("b", "Courant", "A", "10")), "W", CalcKind.ELECTRIC_POWER, expl = "Puissance électrique instantanée."),
            def("energie", "énergie et coût", "kWh = W × heures × jours ÷ 1000", listOf(i("a", "Puissance", "W", "1000"), i("b", "Heures par jour", "h", "2"), i("c", "Jours", "", "30"), i("d", "Prix du kWh", "€", "0,25")), "€", CalcKind.ENERGY_COST, expl = "Coût estimé sur la période.")
        )
        "Mécanique & atelier" -> listOf(
            def("rapport", "rapport", "Rapport = sortie ÷ entrée", listOf(i("a", "Valeur d’entrée", "", "20"), i("b", "Valeur de sortie", "", "40")), "", CalcKind.RATIO, expl = "Rapport sans unité entre deux valeurs."),
            def("puissance", "couple et puissance", "P(kW) = couple × 2π × tr/min ÷ 60000", listOf(i("a", "Couple", "N·m", "50"), i("b", "Vitesse", "tr/min", "1500")), "kW", CalcKind.TORQUE_POWER, expl = "Puissance mécanique transmise.")
        )
        "Transport" -> listOf(
            def("vitesse", "vitesse moyenne", "v = distance ÷ durée", listOf(i("a", "Distance", "km", "120"), i("b", "Durée", "h", "2")), "km/h", CalcKind.SPEED, expl = "Vitesse moyenne du trajet."),
            def("cout-trajet", "carburant et coût", "Litres = distance × consommation ÷ 100", listOf(i("a", "Distance", "km", "300"), i("b", "Consommation", "L/100 km", "6"), i("c", "Prix au litre", "€", "1,80")), "€", CalcKind.FUEL, expl = "Coût carburant estimé.")
        )
        "Argent & entreprise" -> listOf(
            def("cout", "coût total", "Total = quantité × prix", listOf(i("a", "Quantité", "", "10"), i("b", "Prix unitaire", "€", "49"), i("c", "Facteur / TVA ou marge", "", "1")), "€", CalcKind.PRODUCT, expl = "Total avec facteur optionnel."),
            def("remise", "remise", "Prix final = prix × (1 − remise ÷ 100)", listOf(i("a", "Prix de départ", "€", "100"), i("b", "Remise", "%", "20")), "€", CalcKind.DISCOUNT, expl = "Prix après remise.")
        )
        "Numérique & création" -> listOf(
            def("debit", "taille et débit", "Temps = taille ÷ débit", listOf(i("a", "Taille", "Mo", "1000"), i("b", "Débit", "Mo/s", "25")), "s", CalcKind.RATIO, expl = "Temps de transfert estimé."),
            def("ratio", "proportion", "Part = valeur × pourcentage ÷ 100", listOf(i("a", "Valeur totale", "", "1920"), i("b", "Pourcentage", "%", "50")), "", CalcKind.PERCENT_OF, expl = "Part proportionnelle d’une valeur.")
        )
        "Santé & sport" -> listOf(
            def("part", "proportion", "Part = total × pourcentage ÷ 100", listOf(i("a", "Total", "", "2000"), i("b", "Pourcentage", "%", "30")), "", CalcKind.PERCENT_OF, expl = "Part d’un total, par exemple calories ou charge."),
            def("progression", "progression", "Variation = (arrivée − départ) ÷ départ × 100", listOf(i("a", "Valeur de départ", "", "10"), i("b", "Valeur d’arrivée", "", "12")), "%", CalcKind.PERCENT_CHANGE, expl = "Progression ou baisse en pourcentage.")
        )
        "Maths" -> listOf(
            def("pourcentage", "pourcentage", "Part = total × pourcentage ÷ 100", listOf(i("a", "Total", "", "200"), i("b", "Pourcentage", "%", "15")), "", CalcKind.PERCENT_OF, expl = "Calcul de pourcentage direct."),
            def("variation", "variation", "Variation = (arrivée − départ) ÷ départ × 100", listOf(i("a", "Valeur de départ", "", "80"), i("b", "Valeur d’arrivée", "", "100")), "%", CalcKind.PERCENT_CHANGE, expl = "Taux d’évolution.")
        )
        "Sciences" -> listOf(
            def("ratio", "rapport / densité", "Rapport = valeur ÷ référence", listOf(i("a", "Valeur mesurée", "", "50"), i("b", "Référence / volume", "", "10")), "", CalcKind.RATIO, expl = "Rapport, densité ou concentration selon les unités saisies."),
            def("proportion", "proportion", "Part = total × pourcentage ÷ 100", listOf(i("a", "Total", "", "100"), i("b", "Pourcentage", "%", "25")), "", CalcKind.PERCENT_OF, expl = "Part proportionnelle.")
        )
        else -> listOf(
            def("quantite", "quantité et coût", "Total = quantité × prix unitaire", listOf(i("a", "Quantité", "", "10"), i("b", "Prix unitaire", "€", "20"), i("c", "Facteur / marge", "", "1")), "€", CalcKind.PRODUCT, expl = "Quantité, budget ou coût total."),
            def("partage", "partage / rendement", "Part = total ÷ nombre de parts", listOf(i("a", "Total", "", "100"), i("b", "Nombre de parts / référence", "", "4")), "", CalcKind.RATIO, expl = "Partage égal ou rendement par unité.")
        )
    }
}

private fun e(title: String, path: String, formula: String, inputs: List<InputDef>, unit: String, kind: CalcKind,
              factor: Double = 1.0, offset: Double = 0.0, expl: String = "", keywords: String = ""): CalculatorDef {
    val p = path.split("|")
    return CalculatorDef("calc-" + slug(title), title, p[0], p[1], p[2], formula, inputs, unit, kind, factor, offset,
        expl, keywords, warningFor(p[0], p[1]))
}
private fun ab(a: String, au: String, ad: String, b: String, bu: String, bd: String) = listOf(i("a", a, au, ad), i("b", b, bu, bd))
private fun abc(a: String, au: String, ad: String, b: String, bu: String, bd: String, c: String, cu: String, cd: String) =
    listOf(i("a", a, au, ad), i("b", b, bu, bd), i("c", c, cu, cd))
private fun abcd(a: String, au: String, ad: String, b: String, bu: String, bd: String, c: String, cu: String, cd: String, d: String, du: String, dd: String) =
    listOf(i("a", a, au, ad), i("b", b, bu, bd), i("c", c, cu, cd), i("d", d, du, dd))

val explicitCalculators: List<CalculatorDef> = listOf(
    // Maths
    e("Pourcentage d’une valeur", "Maths|Arithmétique|Fractions et pourcentages", "Part = total × % ÷ 100", ab("Total", "", "200", "Pourcentage", "%", "15"), "", CalcKind.PERCENT_OF),
    e("Variation en pourcentage", "Maths|Arithmétique|Fractions et pourcentages", "(arrivée − départ) ÷ départ × 100", ab("Départ", "", "80", "Arrivée", "", "100"), "%", CalcKind.PERCENT_CHANGE),
    e("Règle de trois", "Maths|Arithmétique|Proportions", "Résultat = valeur × cible ÷ référence", abc("Valeur connue", "", "30", "Référence", "", "10", "Cible", "", "25"), "", CalcKind.RECIPE_SCALE),
    e("PGCD et PPCM", "Maths|Arithmétique|Nombres premiers et diviseurs", "Algorithme d’Euclide", ab("Premier entier", "", "84", "Deuxième entier", "", "30"), "", CalcKind.FACTORIAL_GCD),
    e("Équation du second degré", "Maths|Algèbre|Équations", "Δ = b² − 4ac ; x = (−b ± √Δ) ÷ 2a", abc("a", "", "1", "b", "", "-5", "c", "", "6"), "", CalcKind.QUADRATIC),
    e("Pente d’une droite", "Maths|Algèbre|Équations", "Pente = Δy ÷ Δx", ab("Δy", "", "6", "Δx", "", "3"), "", CalcKind.SLOPE),
    e("Distance entre deux points", "Maths|Géométrie|Triangles", "d = √((x₂−x₁)² + (y₂−y₁)²)", abcd("x₁", "", "0", "y₁", "", "0", "x₂", "", "3", "y₂", "", "4"), "", CalcKind.DISTANCE_POINTS),
    e("Pythagore — hypoténuse", "Maths|Géométrie|Triangles", "c = √(a² + b²)", ab("Côté a", "m", "3", "Côté b", "m", "4"), "m", CalcKind.PYTHAGORAS),
    e("Angle manquant d’un triangle", "Maths|Géométrie|Triangles", "Angle = 180° − angle 1 − angle 2", ab("Angle 1", "°", "50", "Angle 2", "°", "60"), "°", CalcKind.ANGLE_SUM),
    e("Aire d’un rectangle", "Maths|Géométrie|Surfaces", "A = longueur × largeur", ab("Longueur", "m", "5", "Largeur", "m", "4"), "m²", CalcKind.AREA_RECT),
    e("Aire d’un triangle", "Maths|Géométrie|Surfaces", "A = base × hauteur ÷ 2", ab("Base", "m", "6", "Hauteur", "m", "4"), "m²", CalcKind.AREA_TRIANGLE),
    e("Aire d’un trapèze", "Maths|Géométrie|Surfaces", "A = (a + b) × h ÷ 2", abc("Grande base", "m", "8", "Petite base", "m", "5", "Hauteur", "m", "4"), "m²", CalcKind.TRAPEZOID),
    e("Aire d’un cercle", "Maths|Géométrie|Cercles", "A = πr²", listOf(i("a", "Rayon", "m", "3")), "m²", CalcKind.AREA_CIRCLE),
    e("Circonférence d’un cercle", "Maths|Géométrie|Cercles", "C = 2πr", listOf(i("a", "Rayon", "m", "3")), "m", CalcKind.CIRCLE),
    e("Volume d’un pavé", "Maths|Géométrie|Volumes", "V = L × l × h", abc("Longueur", "m", "2", "Largeur", "m", "1,5", "Hauteur", "m", "1"), "m³", CalcKind.VOLUME_BOX),
    e("Volume d’un cylindre", "Maths|Géométrie|Volumes", "V = πr²h", ab("Rayon", "m", "0,5", "Hauteur", "m", "2"), "m³", CalcKind.VOLUME_CYLINDER),
    e("Volume d’une sphère", "Maths|Géométrie|Volumes", "V = 4/3 πr³", listOf(i("a", "Rayon", "m", "1")), "m³", CalcKind.SPHERE),
    e("Volume d’un cône", "Maths|Géométrie|Volumes", "V = πr²h ÷ 3", ab("Rayon", "m", "1", "Hauteur", "m", "3"), "m³", CalcKind.CONE),
    e("Moyenne d’une série", "Maths|Statistiques|Moyennes et médianes", "Moyenne = somme ÷ nombre", listOf(i("a", "Valeurs séparées par espaces", "", "10 12 15 20")), "", CalcKind.MEAN),
    e("Médiane d’une série", "Maths|Statistiques|Moyennes et médianes", "Valeur centrale après tri", listOf(i("a", "Valeurs séparées par espaces", "", "10 12 15 20")), "", CalcKind.MEDIAN),
    e("Écart-type d’une série", "Maths|Statistiques|Dispersion", "√(moyenne des écarts²)", listOf(i("a", "Valeurs séparées par espaces", "", "10 12 15 20")), "", CalcKind.STDDEV),
    e("Combinaisons C(n,k)", "Maths|Probabilités et logique|Combinatoire", "C(n,k) = n! ÷ (k!(n−k)!)", ab("n", "", "10", "k", "", "3"), "", CalcKind.COMBINATION),
    e("Arrangements A(n,k)", "Maths|Probabilités et logique|Combinatoire", "A(n,k) = n! ÷ (n−k)!", ab("n", "", "10", "k", "", "3"), "", CalcKind.PERMUTATION),
    e("Probabilité en pourcentage", "Maths|Probabilités et logique|Probabilités", "P = cas favorables ÷ cas possibles × 100", ab("Cas favorables", "", "1", "Cas possibles", "", "6"), "%", CalcKind.DILUTION_RATIO, 100.0),
    // Construction
    e("Volume de béton d’une dalle", "Construction & maison|Béton et maçonnerie|Dalle et fondations", "V = L × l × épaisseur", abc("Longueur", "m", "5", "Largeur", "m", "4", "Épaisseur", "m", "0,15"), "m³", CalcKind.CONCRETE, 1.05, expl = "Marge de 5 % incluse."),
    e("Sacs de ciment pour une dalle", "Construction & maison|Béton et maçonnerie|Dosage du béton", "Sacs = volume × dosage ÷ rendement par sac", abcd("Longueur", "m", "5", "Largeur", "m", "4", "Épaisseur", "m", "0,15", "Rendement par sac", "m³", "0,035"), "sacs", CalcKind.CONCRETE_BAGS, 1.05),
    e("Dosage béton — ciment", "Construction & maison|Béton et maçonnerie|Dosage du béton", "Ciment = volume × dosage", ab("Volume de béton", "m³", "1", "Dosage", "kg/m³", "350"), "kg", CalcKind.PRODUCT, keywords = "bétonnière ciment sable gravier"),
    e("Dosage béton — eau", "Construction & maison|Béton et maçonnerie|Dosage du béton", "Eau = volume × litres par m³", ab("Volume de béton", "m³", "1", "Eau par m³", "L/m³", "175"), "L", CalcKind.PRODUCT),
    e("Nombre de parpaings", "Construction & maison|Béton et maçonnerie|Parpaings et briques", "Nombre ≈ surface × 10", ab("Longueur du mur", "m", "6", "Hauteur du mur", "m", "2,5"), "parpaings", CalcKind.BRICKS, 10.5, expl = "Estimation pour parpaing 20×50 cm, marge incluse."),
    e("Nombre de briques", "Construction & maison|Béton et maçonnerie|Parpaings et briques", "Nombre ≈ surface × briques au m²", ab("Longueur du mur", "m", "6", "Hauteur du mur", "m", "2,5"), "briques", CalcKind.BRICKS, 60.0),
    e("Surface à peindre et litres", "Construction & maison|Rénovation|Peinture", "Litres = surface nette × couches ÷ rendement", abcd("Longueur du mur", "m", "5", "Hauteur", "m", "2,5", "Ouvertures à retirer", "m²", "2", "Nombre de couches", "", "2"), "L", CalcKind.PAINT, 10.0, expl = "Rendement pris à 10 m²/L."),
    e("Nombre de carreaux", "Construction & maison|Rénovation|Carrelage et sols", "Carreaux = surface ÷ surface d’un carreau + marge", abcd("Longueur pièce", "m", "4", "Largeur pièce", "m", "3", "Longueur carreau", "m", "0,6", "Largeur carreau", "m", "0,6"), "carreaux", CalcKind.TILES, 1.1),
    e("Surface de toiture", "Construction & maison|Gros œuvre|Charpente et toiture", "Surface ≈ longueur × largeur ÷ cos(pente)", abc("Longueur", "m", "10", "Largeur projetée", "m", "6", "Pente", "°", "30"), "m²", CalcKind.HYPOTENUSE_ANGLE),
    e("Hauteur de marche d’escalier", "Construction & maison|Gros œuvre|Escaliers", "Hauteur = hauteur totale ÷ nombre de marches", ab("Hauteur totale", "cm", "280", "Nombre de marches", "", "16"), "cm", CalcKind.RATIO),
    e("Volume d’une piscine rectangulaire", "Construction & maison|Extérieur et jardin|Piscine", "V = L × l × profondeur moyenne", abc("Longueur", "m", "8", "Largeur", "m", "4", "Profondeur moyenne", "m", "1,5"), "m³", CalcKind.VOLUME_BOX),
    e("Devis travaux avec marge", "Construction & maison|Devis et matériaux|Prix et devis", "Total = quantité × prix × facteur", abc("Quantité", "", "20", "Prix unitaire", "€", "85", "Facteur marge/TVA", "", "1,2"), "€", CalcKind.PRODUCT),
    // Électricité
    e("Loi d’Ohm — tension", "Électricité & énergie|Circuits électriques|Loi d’Ohm", "U = R × I", ab("Résistance", "Ω", "100", "Courant", "A", "0,5"), "V", CalcKind.OHM_VOLTAGE),
    e("Loi d’Ohm — courant", "Électricité & énergie|Circuits électriques|Loi d’Ohm", "I = U ÷ R", ab("Tension", "V", "230", "Résistance", "Ω", "46"), "A", CalcKind.OHM_CURRENT),
    e("Loi d’Ohm — résistance", "Électricité & énergie|Circuits électriques|Loi d’Ohm", "R = U ÷ I", ab("Tension", "V", "12", "Courant", "A", "2"), "Ω", CalcKind.OHM_RESISTANCE),
    e("Puissance électrique", "Électricité & énergie|Circuits électriques|Puissance électrique", "P = U × I", ab("Tension", "V", "230", "Courant", "A", "10"), "W", CalcKind.ELECTRIC_POWER),
    e("Résistances en parallèle", "Électricité & énergie|Circuits électriques|Résistances", "1/R = 1/R₁ + 1/R₂ + …", listOf(i("a", "Résistances séparées par espaces", "Ω", "100 100 200")), "Ω", CalcKind.RESISTORS_PARALLEL),
    e("Condensateurs en série", "Électricité & énergie|Circuits électriques|Condensateurs", "1/C = 1/C₁ + 1/C₂ + …", listOf(i("a", "Capacités séparées par espaces", "µF", "10 10")), "µF", CalcKind.CAPACITORS_SERIES),
    e("Consommation et coût d’un appareil", "Électricité & énergie|Énergie et consommation|Consommation kWh", "kWh = W × h × jours ÷ 1000", abcd("Puissance", "W", "2000", "Heures par jour", "h", "1", "Jours", "", "30", "Prix du kWh", "€", "0,25"), "€", CalcKind.ENERGY_COST),
    e("Autonomie d’une batterie", "Électricité & énergie|Solaire et batteries|Batteries et autonomie", "Énergie utile ÷ puissance", abc("Capacité", "Ah", "100", "Tension", "V", "12", "Puissance utilisée", "W", "120"), "h", CalcKind.DILUTION, expl = "Résultat théorique sans pertes ni profondeur de décharge."),
    e("Production solaire estimée", "Électricité & énergie|Solaire et batteries|Panneaux solaires", "kWh = kWc × heures soleil × rendement", abc("Puissance crête", "kWc", "3", "Heures de soleil", "h", "4", "Rendement", "", "0,85"), "kWh", CalcKind.PRODUCT),
    e("Fréquence depuis la période", "Électricité & énergie|Électronique|Signaux et fréquences", "f = 1 ÷ T", listOf(i("a", "Période", "s", "0,02")), "Hz", CalcKind.FREQUENCY),
    // Mécanique
    e("Rapport d’engrenages", "Mécanique & atelier|Engrenages et transmission|Engrenages", "Rapport = dents sortie ÷ dents entrée", abc("Dents d’entrée", "", "20", "Dents de sortie", "", "40", "Vitesse d’entrée", "tr/min", "1500"), "", CalcKind.GEAR),
    e("Puissance depuis le couple", "Mécanique & atelier|Engrenages et transmission|Rapports de transmission", "P = couple × 2π × tr/min ÷ 60000", ab("Couple", "N·m", "50", "Vitesse", "tr/min", "1500"), "kW", CalcKind.TORQUE_POWER),
    e("Vitesse linéaire d’une poulie", "Mécanique & atelier|Engrenages et transmission|Poulies et courroies", "v = π × diamètre × tr/min ÷ 60", ab("Diamètre", "m", "0,2", "Vitesse", "tr/min", "1500"), "m/s", CalcKind.RPM_LINEAR),
    e("Poids d’une pièce métallique", "Mécanique & atelier|Matériaux|Poids des matériaux", "Masse = volume × densité", ab("Volume", "m³", "0,01", "Densité", "kg/m³", "7850"), "kg", CalcKind.PRODUCT),
    e("Pression hydraulique", "Mécanique & atelier|Hydraulique et pneumatique|Pression et débit", "P = force ÷ surface", ab("Force", "N", "10000", "Surface", "m²", "0,01"), "Pa", CalcKind.PRESSURE),
    e("Force depuis masse et accélération", "Mécanique & atelier|Automobile technique|Moteur et couple", "F = m × a", ab("Masse", "kg", "1000", "Accélération", "m/s²", "3"), "N", CalcKind.FORCE),
    e("Filament impression 3D — coût", "Mécanique & atelier|Fabrication|Impression 3D", "Coût = masse × prix au kg ÷ 1000", ab("Masse de la pièce", "g", "80", "Prix du filament", "€/kg", "25"), "€", CalcKind.PRODUCT, 0.001),
    // Sciences
    e("Vitesse moyenne physique", "Sciences|Physique|Mécanique", "v = d ÷ t", ab("Distance", "m", "100", "Durée", "s", "20"), "m/s", CalcKind.SPEED),
    e("Énergie cinétique", "Sciences|Physique|Énergie et forces", "Ec = ½mv²", ab("Masse", "kg", "2", "Vitesse", "m/s", "10"), "J", CalcKind.KINETIC),
    e("Énergie potentielle", "Sciences|Physique|Énergie et forces", "Ep = mgh", ab("Masse", "kg", "2", "Hauteur", "m", "5"), "J", CalcKind.POTENTIAL),
    e("Densité", "Sciences|Physique|Mécanique", "ρ = masse ÷ volume", ab("Masse", "kg", "10", "Volume", "m³", "0,01"), "kg/m³", CalcKind.DENSITY),
    e("Molarité", "Sciences|Chimie et laboratoire|Moles et molarité", "C = moles ÷ volume", ab("Quantité de matière", "mol", "0,5", "Volume", "L", "2"), "mol/L", CalcKind.MOLARITY),
    e("Dilution C1V1 = C2V2", "Sciences|Chimie et laboratoire|Dilutions", "C2 = C1 × V1 ÷ V2", abc("Concentration départ", "mol/L", "1", "Volume départ", "L", "0,1", "Volume final", "L", "1"), "mol/L", CalcKind.DILUTION),
    e("pH depuis la concentration", "Sciences|Chimie et laboratoire|pH et concentrations", "pH = −log10([H+])", listOf(i("a", "Concentration H+", "mol/L", "0,001")), "", CalcKind.PH),
    e("Longueur d’onde", "Sciences|Optique et acoustique|Lumière et lentilles", "λ = vitesse ÷ fréquence", ab("Vitesse de l’onde", "m/s", "343", "Fréquence", "Hz", "440"), "m", CalcKind.WAVELENGTH),
    // Transport
    e("Conversion mph vers km/h", "Transport|Vitesse et trajet|Conversion mph et km/h", "km/h = mph × 1,609344", listOf(i("a", "Vitesse", "mph", "60")), "km/h", CalcKind.CONVERSION, 1.609344),
    e("Conversion km/h vers mph", "Transport|Vitesse et trajet|Conversion mph et km/h", "mph = km/h ÷ 1,609344", listOf(i("a", "Vitesse", "km/h", "90")), "mph", CalcKind.CONVERSION, 0.621371192),
    e("Temps de trajet", "Transport|Vitesse et trajet|Temps de trajet", "Temps = distance ÷ vitesse", ab("Distance", "km", "300", "Vitesse moyenne", "km/h", "90"), "h", CalcKind.TRAVEL_TIME),
    e("Coût carburant d’un trajet", "Transport|Carburant et coûts|Consommation", "Litres = distance × conso ÷ 100", abc("Distance", "km", "500", "Consommation", "L/100 km", "6,5", "Prix au litre", "€", "1,80"), "€", CalcKind.FUEL),
    e("Circonférence d’une roue", "Transport|Véhicules|Automobile", "C = 2πr", listOf(i("a", "Rayon de roue", "m", "0,32")), "m", CalcKind.CIRCLE),
    // Argent
    e("TVA — ajouter", "Argent & entreprise|Impôts et paie|TVA et taxes", "TTC = HT × (1 + TVA ÷ 100)", ab("Prix HT", "€", "100", "TVA", "%", "20"), "€", CalcKind.TAX_ADD),
    e("TVA — retirer", "Argent & entreprise|Impôts et paie|TVA et taxes", "HT = TTC ÷ (1 + TVA ÷ 100)", ab("Prix TTC", "€", "120", "TVA", "%", "20"), "€", CalcKind.TAX_REMOVE),
    e("Mensualité de crédit", "Argent & entreprise|Banque et crédit|Crédit et mensualités", "Mensualité selon capital, taux annuel et durée", abc("Capital emprunté", "€", "10000", "Taux annuel", "%", "4", "Durée", "mois", "60"), "€/mois", CalcKind.LOAN),
    e("Épargne à intérêts composés", "Argent & entreprise|Banque et crédit|Épargne et intérêts", "Total = capital × (1 + taux) ^ années", abc("Capital", "€", "1000", "Taux annuel", "%", "3", "Durée", "années", "10"), "€", CalcKind.COMPOUND),
    e("Intérêts simples", "Argent & entreprise|Banque et crédit|Épargne et intérêts", "Total = capital + capital × taux × durée", abc("Capital", "€", "1000", "Taux annuel", "%", "3", "Durée", "années", "5"), "€", CalcKind.SIMPLE_INTEREST),
    e("Marge commerciale", "Argent & entreprise|Entreprise|Marge et bénéfice", "Marge = (vente − coût) ÷ vente × 100", ab("Coût", "€", "60", "Prix de vente", "€", "100"), "%", CalcKind.MARGIN),
    e("Prix unitaire", "Argent & entreprise|Budget et prix|Prix unitaires", "Prix unitaire = prix ÷ quantité", ab("Prix total", "€", "12", "Quantité", "kg", "3"), "€/unité", CalcKind.UNIT_PRICE),
    e("Rendement locatif brut", "Argent & entreprise|Immobilier|Rendement locatif", "Rendement = loyers annuels ÷ prix × 100", ab("Loyers annuels", "€", "7200", "Prix d’achat", "€", "150000"), "%", CalcKind.DILUTION_RATIO, 100.0),
    // Numérique
    e("Conversion de base", "Numérique & création|Informatique|Bases et nombres", "Nombre converti entre bases 2 à 36", abc("Nombre à convertir", "", "255", "Base de départ", "", "10", "Base d’arrivée", "", "16"), "", CalcKind.BASE_CONVERT),
    e("Hôtes d’un sous-réseau IPv4", "Numérique & création|Réseaux et données|IP et sous-réseaux", "Hôtes = 2^(32−préfixe) − 2", listOf(i("a", "Préfixe CIDR", "", "24")), "hôtes", CalcKind.SUBNET),
    e("Temps de transfert de fichier", "Numérique & création|Réseaux et données|Débit et transfert", "Temps = taille ÷ débit", ab("Taille", "Mo", "2000", "Débit", "Mo/s", "25"), "s", CalcKind.RATIO),
    e("Ratio d’image — hauteur", "Numérique & création|Photo et vidéo|Résolution et ratio", "Hauteur = largeur × ratio vertical ÷ ratio horizontal", abc("Largeur", "px", "1920", "Ratio horizontal", "", "16", "Ratio vertical", "", "9"), "px", CalcKind.RECIPE_SCALE),
    e("Tempo — durée d’une mesure", "Numérique & création|Audio et musique|Tempo et mesures", "Durée = temps par mesure × 60 ÷ BPM", ab("Temps par mesure", "", "4", "Tempo", "BPM", "120"), "s", CalcKind.RATIO, 60.0),
    e("Fréquence d’une note", "Numérique & création|Audio et musique|Fréquences et notes", "f = 440 × 2^(demi-tons ÷ 12)", listOf(i("a", "Demi-tons depuis le La 440", "", "12")), "Hz", CalcKind.NOTE_FREQ),
    // Santé / quotidien
    e("IMC", "Santé & sport|Corps et mesures|IMC et masse", "IMC = masse ÷ taille²", ab("Masse", "kg", "70", "Taille", "m", "1,75"), "", CalcKind.BMI),
    e("Métabolisme de base — homme", "Santé & sport|Corps et mesures|Métabolisme", "10×kg + 6,25×cm − 5×âge + 5", abcd("Masse", "kg", "70", "Taille", "cm", "175", "Âge", "ans", "35", "Niveau d’activité", "", "1,55"), "kcal/jour", CalcKind.BMR, offset = 5.0),
    e("Métabolisme de base — femme", "Santé & sport|Corps et mesures|Métabolisme", "10×kg + 6,25×cm − 5×âge − 161", abcd("Masse", "kg", "60", "Taille", "cm", "165", "Âge", "ans", "35", "Niveau d’activité", "", "1,55"), "kcal/jour", CalcKind.BMR, offset = -161.0),
    e("Allure de course", "Santé & sport|Sport|Course à pied", "Allure = durée ÷ distance", ab("Durée", "min", "50", "Distance", "km", "10"), "min/km", CalcKind.RATIO),
    e("Proportions d’une recette", "Quotidien & loisirs|Cuisine et recettes|Proportions de recettes", "Quantité × portions voulues ÷ portions de départ", abc("Quantité de départ", "g", "200", "Portions de départ", "", "4", "Portions voulues", "", "6"), "g", CalcKind.RECIPE_SCALE),
    e("Différence entre deux dates", "Quotidien & loisirs|Temps et dates|Dates et âges", "Nombre de jours entre deux dates", ab("Première date JJ/MM/AAAA", "", "01/01/2026", "Deuxième date JJ/MM/AAAA", "", "25/12/2026"), "jours", CalcKind.DATE_DIFF),
    e("Moyenne de notes pondérée", "Quotidien & loisirs|Éducation|Notes et moyennes", "Somme pondérée ÷ somme des coefficients", abc("Note 1 × coefficient", "", "14", "Note 2 × coefficient", "", "16", "Somme des coefficients", "", "2"), "/20", CalcKind.RATIO),
    e("Chances de loterie — probabilité", "Quotidien & loisirs|Jeux et probabilités|Loterie et chances", "Probabilité = cas favorables ÷ cas possibles", ab("Cas favorables", "", "1", "Cas possibles", "", "1000000"), "%", CalcKind.DILUTION_RATIO, 100.0, expl = "Probabilité seulement, aucune prédiction."),
    // Conversions utiles
    e("Pouces vers millimètres", "Mécanique & atelier|Atelier et mesures|Mesures et conversions", "mm = pouces × 25,4", listOf(i("a", "Longueur", "pouces", "1")), "mm", CalcKind.CONVERSION, 25.4),
    e("Millimètres vers pouces", "Mécanique & atelier|Atelier et mesures|Mesures et conversions", "pouces = mm ÷ 25,4", listOf(i("a", "Longueur", "mm", "25,4")), "pouces", CalcKind.CONVERSION, 0.0393700787),
    e("Celsius vers Fahrenheit", "Sciences|Physique|Thermodynamique", "°F = °C × 9/5 + 32", listOf(i("a", "Température", "°C", "20")), "°F", CalcKind.CONVERSION, 1.8, 32.0),
    e("Fahrenheit vers Celsius", "Sciences|Physique|Thermodynamique", "°C = (°F − 32) × 5/9", listOf(i("a", "Température", "°F", "68")), "°C", CalcKind.CONVERSION, 0.555555556, -17.7777778),
    e("Litres vers mètres cubes", "Construction & maison|Devis et matériaux|Quantités de matériaux", "m³ = litres ÷ 1000", listOf(i("a", "Volume", "L", "1000")), "m³", CalcKind.CONVERSION, 0.001),
    e("Kilowatts vers chevaux", "Mécanique & atelier|Automobile technique|Moteur et couple", "ch = kW × 1,35962", listOf(i("a", "Puissance", "kW", "100")), "ch", CalcKind.CONVERSION, 1.35962)
)

val builtInCalculators: List<CalculatorDef> by lazy {
    val generated = categorySpecs.flatMap { spec -> spec.subcategories.flatMap { sub -> generatedCalculators(spec, sub) } }
    (explicitCalculators + generated).distinctBy { it.id }
}

fun catalogStats(calculators: List<CalculatorDef>): CatalogStats {
    val universes = calculators.map { it.universe }.distinct().size
    val categories = calculators.map { it.universe to it.category }.distinct().size
    val subcategories = calculators.map { Triple(it.universe, it.category, it.subcategory) }.distinct().size
    val formulas = calculators.map { it.formula }.distinct().size
    return CatalogStats(universes, categories, subcategories, calculators.size, formulas,
        universes + categories + subcategories + calculators.size)
}

fun sampleEntries(): List<MathEntry> = listOf(
    MathEntry(1, "Théorème de Pythagore", "Géométrie", "a² + b² = c²",
        "Dans un triangle rectangle, le carré de l'hypoténuse est égal à la somme des carrés des deux autres côtés."),
    MathEntry(2, "Aire d'un cercle", "Géométrie", "A = π × r²",
        "r représente le rayon. Exemple : pour r = 3 cm, A = π × 9 ≈ 28,27 cm²."),
    MathEntry(3, "Vitesse moyenne", "Physique", "v = d / t",
        "La vitesse moyenne est la distance parcourue divisée par la durée du trajet."),
    MathEntry(4, "Discriminant", "Algèbre", "Δ = b² − 4ac",
        "Pour ax² + bx + c = 0. Si Δ > 0 : deux racines réelles ; si Δ = 0 : une racine double ; si Δ < 0 : aucune racine réelle.")
)

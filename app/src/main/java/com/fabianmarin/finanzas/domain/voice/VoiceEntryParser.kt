package com.fabianmarin.finanzas.domain.voice

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.text.Normalizer

/** Lo que se entendió de una frase como "gasté 15 mil en almuerzo". */
data class VoiceEntry(val amountCents: Long?, val type: TransactionType?, val category: Category?, val note: String)

/**
 * Entiende frases dichas en voz alta para el gasto rápido: el valor ("15 mil", "15.000", "quince mil",
 * "un millón doscientos"), si es gasto o ingreso, la categoría y una nota.
 */
object VoiceEntryParser {

    private val incomeWords =
        listOf("me pagaron", "me pago", "recibi", "gane", "me entraron", "me entro", "me consignaron", "cobre", "vendi")
    private val expenseWords = listOf("gaste", "pague", "compre", "me costo", "salio", "di ", "preste")

    /** Palabras comunes que apuntan a una categoría por defecto. */
    private val keywords: Map<String, List<String>> = mapOf(
        "alimentacion" to
            listOf(
                "almuerzo", "desayuno", "comida", "cena", "restaurante", "empanada",
                "pizza", "hamburguesa", "tinto", "cafe", "onces", "corrientazo",
            ),
        "mercado" to listOf("mercado", "supermercado", "tienda", "d1", "ara", "exito", "fruta", "verdura"),
        "transporte" to
            listOf("bus", "buseta", "taxi", "uber", "didi", "gasolina", "pasaje", "transmilenio", "metro", "moto", "parqueadero", "peaje"),
        "vivienda" to listOf("arriendo", "alquiler", "administracion"),
        "servicios" to listOf("luz", "agua", "gas", "internet", "celular", "recarga", "plan de datos", "netflix", "spotify"),
        "salud" to listOf("droga", "drogueria", "medicina", "pastillas", "medico", "cita", "eps"),
        "educacion" to listOf("colegio", "universidad", "curso", "libro", "fotocopias"),
        "entretenimiento" to listOf("cine", "rumba", "cerveza", "trago", "fiesta", "partido", "juego"),
        "ropa" to listOf("ropa", "camisa", "pantalon", "zapatos", "tenis", "chaqueta"),
        "mascotas" to listOf("perro", "gato", "concentrado", "veterinario"),
        "salario" to listOf("sueldo", "salario", "pago de la semana", "quincena", "jornal"),
    )

    private val units = mapOf(
        "un" to 1, "uno" to 1, "una" to 1, "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5, "seis" to 6, "siete" to 7,
        "ocho" to 8, "nueve" to 9, "diez" to 10, "once" to 11, "doce" to 12, "trece" to 13, "catorce" to 14, "quince" to 15,
        "dieciseis" to 16, "diecisiete" to 17, "dieciocho" to 18, "diecinueve" to 19, "veinte" to 20, "veintiun" to 21,
        "veintiuno" to 21, "veintidos" to 22, "veintitres" to 23, "veinticuatro" to 24, "veinticinco" to 25, "veintiseis" to 26,
        "veintisiete" to 27, "veintiocho" to 28, "veintinueve" to 29, "treinta" to 30, "cuarenta" to 40, "cincuenta" to 50,
        "sesenta" to 60, "setenta" to 70, "ochenta" to 80, "noventa" to 90, "cien" to 100, "ciento" to 100,
        "doscientos" to 200, "trescientos" to 300, "cuatrocientos" to 400, "quinientos" to 500, "seiscientos" to 600,
        "setecientos" to 700, "ochocientos" to 800, "novecientos" to 900, "medio" to 0,
    )

    fun parse(text: String, categories: List<Category>): VoiceEntry {
        val normalized = normalize(text)
        val type = when {
            incomeWords.any { normalized.contains(it) } -> TransactionType.INCOME
            expenseWords.any { normalized.contains(it) } -> TransactionType.EXPENSE
            else -> null
        }
        val amount = amountOf(normalized)
        val candidates = categories.filter { type == null || it.type == type }
        // "Me pagaron" sin más detalle casi siempre es el pago del trabajo.
        val category = categoryFor(normalized, candidates)
            ?: candidates.takeIf { type == TransactionType.INCOME }?.firstOrNull { normalize(it.name) == "salario" }
        return VoiceEntry(amount, type ?: category?.type, category, noteOf(text))
    }

    /** Valor en centavos, o null si la frase no trae un número. */
    internal fun amountOf(normalized: String): Long? {
        val tokens = normalized
            .replace(Regex("(\\d)[.,](\\d{3})"), "$1$2")
            .replace(Regex("(\\d)[.,](\\d{3})"), "$1$2")
            .replace(Regex("(\\d+)\\s*k\\b"), "$1 mil")
            .replace("$", " ")
            .split(Regex("[\\s]+"))
            .filter { it.isNotBlank() }
        var total = 0L
        var group = 0L
        var found = false
        var halfPending = false
        for (token in tokens) {
            val digits = token.toLongOrNull()
            when {
                digits != null -> {
                    group += digits
                    found = true
                }

                token == "y" -> Unit

                token == "mil" -> {
                    total += (if (group == 0L) 1 else group) * 1_000
                    group = 0
                    found = true
                }

                token == "millon" || token == "millones" -> {
                    total += (if (group == 0L) 1 else group) * 1_000_000
                    group = 0
                    found = true
                    halfPending = false
                }

                token == "medio" && total >= 1_000_000 -> total += 500_000

                token == "medio" -> halfPending = true

                units.containsKey(token) -> {
                    group += units.getValue(token)
                    found = true
                }

                found && token in setOf("pesos", "de", "barras", "lucas") -> Unit

                found -> if (token in setOf("en", "para", "por", "del", "el", "la", "los", "las")) break
            }
        }
        if (halfPending && total >= 1_000) total += 500
        val value = total + group
        return if (found && value > 0) value * 100 else null
    }

    private fun categoryFor(normalized: String, categories: List<Category>): Category? {
        val words = normalized.split(Regex("[^a-z0-9ñ]+")).toSet()
        categories.firstOrNull { category -> normalize(category.name).let { name -> name.isNotBlank() && normalized.contains(name) } }
            ?.let { return it }
        val key = keywords.entries.firstOrNull { (_, list) ->
            list.any { word -> if (' ' in word) normalized.contains(word) else word in words }
        }?.key ?: return null
        return categories.firstOrNull { normalize(it.name) == key }
    }

    /** Nota: lo que va después de "en", "de" o "para" (sin el valor), con la primera letra en mayúscula. */
    private fun noteOf(text: String): String {
        val match = Regex("\\b(en|para|de un|de una|del|de)\\s+(.+)$", RegexOption.IGNORE_CASE).find(text.trim()) ?: return ""
        val note = match.groupValues[2].trim().trimEnd('.', '!', '?')
        if (note.any { it.isDigit() } || note.split(" ").any { normalize(it) in setOf("mil", "millon", "millones", "pesos") }) return ""
        return note.replaceFirstChar { it.uppercase() }
    }

    internal fun normalize(text: String): String = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace('\u00A0', ' ')
        .trim()
}

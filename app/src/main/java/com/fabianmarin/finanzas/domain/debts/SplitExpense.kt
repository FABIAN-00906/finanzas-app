package com.fabianmarin.finanzas.domain.debts

/** Gasto pagado completo pero dividido entre varias personas: lo de los demás queda como deuda a favor. */
object SplitExpense {
    const val MIN_PEOPLE = 2
    const val MAX_PEOPLE = 8
    private const val ROUND_TO = 100L

    /** Lo que deben los demás cuando [people] personas (contándome) dividen [totalCents] por partes iguales, redondeado al peso. */
    fun othersShare(totalCents: Long, people: Int): Long {
        require(totalCents > 0) { "El gasto debe tener un valor" }
        require(people in MIN_PEOPLE..MAX_PEOPLE) { "Se divide entre $MIN_PEOPLE y $MAX_PEOPLE personas" }
        val exact = totalCents * (people - 1) / people.toDouble()
        return Math.round(exact / ROUND_TO) * ROUND_TO
    }

    /** Nota de la deuda que se crea: "Almuerzo (dividido entre 3)". */
    fun debtNote(description: String, people: Int): String =
        if (people == MIN_PEOPLE) "$description (a medias)" else "$description (dividido entre $people)"
}

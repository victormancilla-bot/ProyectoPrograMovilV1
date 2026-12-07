package bo.edu.ucb.encuentra.core.util

/**
 * M03/S06 · Datos personales que no deben salir del teléfono ni quedar visibles en una foto pública: carnet (CI),
 * números de tarjeta, teléfonos, correos y nombres después de "nombre:" o "a nombre de".
 */
object SensitiveText {
    /** CI boliviano: 5 a 8 dígitos, opcionalmente con extensión de departamento (LP, CB, SC…) o complemento. */
    val CI = Regex("""\b\d{5,8}(?:\s?-?\s?(?:LP|CB|SC|OR|PT|TJ|CH|BE|PD|[0-9][A-Z]))?\b""", RegexOption.IGNORE_CASE)
    /** Tarjeta: 13 a 19 dígitos, con o sin espacios o guiones cada 4. */
    val CARD = Regex("""\b(?:\d[ -]?){12,18}\d\b""")
    val EMAIL = Regex("""[\w.+-]+@[\w-]+\.[\w.]+""")
    val PHONE = Regex("""(?:\+?591[ -]?)?\b[67]\d{7}\b""")
    val NAME_LABEL = Regex("""(?:nombre|a nombre de|titular)\s*:?\s*([A-ZÁÉÍÓÚÑ][a-záéíóúñ]+(?:\s+[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+){0,3})""")

    private val all = listOf(EMAIL, CARD, PHONE, CI)

    /** ¿El texto tiene algún dato sensible? (S06: decide si la región de una foto se difumina) */
    fun containsSensitive(text: String): Boolean = all.any { it.containsMatchIn(text) } || NAME_LABEL.containsMatchIn(text)

    /** Texto sin los datos sensibles (M03: lo único que se manda al proxy de similitud). */
    fun redact(text: String): String {
        var out = NAME_LABEL.replace(text) { m -> m.value.replace(m.groupValues[1], "") }
        all.forEach { out = it.replace(out, " ") }
        return out.replace(Regex("""\s+"""), " ").trim()
    }
}

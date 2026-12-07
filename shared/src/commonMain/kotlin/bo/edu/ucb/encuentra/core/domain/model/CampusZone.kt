package bo.edu.ucb.encuentra.core.domain.model

/**
 * Zona del campus donde se perdió o encontró un objeto (dropdown "¿Dónde lo perdiste?").
 * Corresponde a las ubicaciones reales de la UCB Sede Cochabamba (Campus Tupuraya 1 y Tupuraya 2).
 */
enum class CampusZone(val label: String) {
    BIBLIOTECA_CENTRAL("Biblioteca Central"),
    BLOQUE_A("Tupuraya 1 - Bloque A"),
    BLOQUE_B("Tupuraya 1 - Bloque B"),
    BLOQUE_C("Tupuraya 1 - Bloque C"),
    TUPURAYA_2_BLOQUE_A("Tupuraya 2 - Bloque A"),
    TUPURAYA_2_BLOQUE_B("Tupuraya 2 - Bloque B"),
    TUPURAYA_2_BLOQUE_C("Tupuraya 2 - Bloque C"),
    BLOQUE_D("Tupuraya 2 - Bloque D"),
    BLOQUE_E("Tupuraya 2 - Bloque E"),
    BLOQUE_F("Tupuraya 2 - Bloque F"),
    BLOQUE_G("Tupuraya 2 - Bloque G"),
    BLOQUE_H("Tupuraya 2 - Bloque H"),
    BLOQUE_I("Tupuraya 2 - Bloque I"),
    BLOQUE_J("Tupuraya 2 - Bloque J"),
    CAFETERIA("Cafetería Principal"),
    CANCHAS_DEPORTIVAS("Canchas Deportivas / Coliseo"),
    AUDITORIO("Auditorio / Paraninfo"),
    LABORATORIOS("Laboratorios"),
    TERRAZA("Terraza / Balcón"),
    PARQUEO("Parqueo Tupuraya 1"),
    PARQUEO_TUPURAYA_2("Parqueo Tupuraya 2"),
    ADMINISTRACION("Administración"),
    OTRO("Otro lugar")
}

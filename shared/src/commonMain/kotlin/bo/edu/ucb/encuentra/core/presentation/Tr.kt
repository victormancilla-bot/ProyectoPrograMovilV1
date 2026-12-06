package bo.edu.ucb.encuentra.core.presentation

import androidx.compose.runtime.Composable
import bo.edu.ucb.encuentra.resources.*
import bo.edu.ucb.encuentra.feature.foundform.domain.usecase.ValidateFoundItemUseCase
import bo.edu.ucb.encuentra.feature.reportwizard.domain.usecase.ValidateReportStepUseCase
import org.jetbrains.compose.resources.StringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.rememberResourceEnvironment

/**
 * F09 · Catálogo estilo gettext para los textos que nacen fuera de la UI (etiquetas de enums del dominio, mensajes de
 * validación y de los ViewModels): el texto en español es la clave y la pantalla lo traduce al mostrarlo con [tr].
 * Así el dominio no depende de Compose. Generado desde las claves de composeResources (se sincronizan con Localise.biz).
 */
private val catalog: Map<String, Pair<StringResource, List<Any>>> by lazy {
    mapOf(
        "Hace un momento" to (Res.string.hace_un_momento to emptyList<Any>()),
        "Hace 1 hora" to (Res.string.hace_1_hora to emptyList<Any>()),
        "Hace 1 día" to (Res.string.hace_1_dia to emptyList<Any>()),
        "1 día" to (Res.string.n1_dia to emptyList<Any>()),
        "Lugar" to (Res.string.lugar to emptyList<Any>()),
        "Descripción" to (Res.string.descripcion to emptyList<Any>()),
        "No indicado" to (Res.string.no_indicado to emptyList<Any>()),
        "donado" to (Res.string.donado_minuscula to emptyList<Any>()),
        "descartado" to (Res.string.descartado_minuscula to emptyList<Any>()),
        "1 coincidencia nueva" to (Res.string.n1_coincidencia_nueva to emptyList<Any>()),
        "1 objeto por vencer" to (Res.string.n1_objeto_por_vencer to emptyList<Any>()),
        "1 objeto vencido" to (Res.string.n1_objeto_vencido to emptyList<Any>()),
        "1 persona" to (Res.string.n1_persona to emptyList<Any>()),
        "1 por vencer" to (Res.string.n1_por_vencer to emptyList<Any>()),
        "1 reporte activo" to (Res.string.n1_reporte_activo to emptyList<Any>()),
        "1 vencido" to (Res.string.n1_vencido to emptyList<Any>()),
        "30 días" to (Res.string.n30_dias to emptyList<Any>()),
        "7 días" to (Res.string.n7_dias to emptyList<Any>()),
        "90 días" to (Res.string.n90_dias to emptyList<Any>()),
        "Admin" to (Res.string.admin to emptyList<Any>()),
        "Administración" to (Res.string.administracion to emptyList<Any>()),
        "Agrega al menos una pregunta de control" to (Res.string.agrega_al_menos_una_pregunta_de to emptyList<Any>()),
        "Alertas" to (Res.string.alertas to emptyList<Any>()),
        "Amarillo" to (Res.string.amarillo to emptyList<Any>()),
        "Aprobado" to (Res.string.aprobado to emptyList<Any>()),
        "Apuntes/Fotocopias" to (Res.string.apuntes_fotocopias to emptyList<Any>()),
        "Atributos" to (Res.string.atributos to emptyList<Any>()),
        "Auditorio" to (Res.string.auditorio to emptyList<Any>()),
        "Auditoría" to (Res.string.auditoria to emptyList<Any>()),
        "Audífonos" to (Res.string.audifonos to emptyList<Any>()),
        "Azul" to (Res.string.azul to emptyList<Any>()),
        "Biblioteca Central" to (Res.string.biblioteca_central to emptyList<Any>()),
        "Billeteras" to (Res.string.billeteras to emptyList<Any>()),
        "Blanco" to (Res.string.blanco to emptyList<Any>()),
        "Bloque A" to (Res.string.bloque_a to emptyList<Any>()),
        "Bloque B" to (Res.string.bloque_b to emptyList<Any>()),
        "Bloque C" to (Res.string.bloque_c to emptyList<Any>()),
        "Bloque D" to (Res.string.bloque_d to emptyList<Any>()),
        "Bodega" to (Res.string.bodega to emptyList<Any>()),
        "Buscando" to (Res.string.buscando to emptyList<Any>()),
        "Buscar" to (Res.string.buscar to emptyList<Any>()),
        "Cada pregunta: máximo ${ValidateFoundItemUseCase.QUESTION_MAX} caracteres" to (Res.string.cada_pregunta_maximo_caracteres to listOf<Any>(ValidateFoundItemUseCase.QUESTION_MAX)),
        "Cada respuesta: máximo ${ValidateFoundItemUseCase.ANSWER_MAX} caracteres" to (Res.string.cada_respuesta_maximo_caracteres to listOf<Any>(ValidateFoundItemUseCase.ANSWER_MAX)),
        "Cafetería Principal" to (Res.string.cafeteria_principal to emptyList<Any>()),
        "Café" to (Res.string.cafe to emptyList<Any>()),
        "Calculadoras" to (Res.string.calculadoras to emptyList<Any>()),
        "Canchas Deportivas" to (Res.string.canchas_deportivas to emptyList<Any>()),
        "Cargadores" to (Res.string.cargadores to emptyList<Any>()),
        "Carnet universitario" to (Res.string.carnet_universitario to emptyList<Any>()),
        "Celulares" to (Res.string.celulares to emptyList<Any>()),
        "Cerrado" to (Res.string.cerrado to emptyList<Any>()),
        "Chamarras/Abrigos" to (Res.string.chamarras_abrigos to emptyList<Any>()),
        "Claro" to (Res.string.claro to emptyList<Any>()),
        "Coincide" to (Res.string.coincide to emptyList<Any>()),
        "Coincidencias" to (Res.string.coincidencias_2 to emptyList<Any>()),
        "Color" to (Res.string.color to emptyList<Any>()),
        "Comparamos tu reporte con lo que registra Objetos Perdidos y te notificamos cuando hay una coincidencia." to (Res.string.comparamos_tu_reporte_con_lo_que to emptyList<Any>()),
        "Confirmación" to (Res.string.confirmacion to emptyList<Any>()),
        "Confirmado" to (Res.string.confirmado_2 to emptyList<Any>()),
        "Cuadernos" to (Res.string.cuadernos to emptyList<Any>()),
        "Cuando te aprueben, pasa por Objetos Perdidos con tu carnet universitario. Los objetos se guardan " to (Res.string.cuando_te_aprueben_pasa_por_objetos to emptyList<Any>()),
        "Custodia cambiada" to (Res.string.custodia_cambiada to emptyList<Any>()),
        "Cédula de identidad" to (Res.string.cedula_de_identidad to emptyList<Any>()),
        "Datos exportados" to (Res.string.datos_exportados to emptyList<Any>()),
        "Decide si se donan o se descartan." to (Res.string.decide_si_se_donan_o_se to emptyList<Any>()),
        "Demuestra que es tuyo" to (Res.string.demuestra_que_es_tuyo to emptyList<Any>()),
        "Descartado" to (Res.string.descartado to emptyList<Any>()),
        "Descartar" to (Res.string.descartar to emptyList<Any>()),
        "Disponible" to (Res.string.disponible to emptyList<Any>()),
        "Documentos" to (Res.string.documentos to emptyList<Any>()),
        "Donado" to (Res.string.donado to emptyList<Any>()),
        "Donar" to (Res.string.donar to emptyList<Any>()),
        "Dorado" to (Res.string.dorado to emptyList<Any>()),
        "Dónde y cuándo" to (Res.string.donde_y_cuando_2 to emptyList<Any>()),
        "El rango puede ser de ${ValidateReportStepUseCase.MAX_RANGE_DAYS} días como máximo" to (Res.string.el_rango_puede_ser_de_dias to listOf<Any>(ValidateReportStepUseCase.MAX_RANGE_DAYS)),
        "Electrónica" to (Res.string.electronica to emptyList<Any>()),
        "Elige dónde lo perdiste" to (Res.string.elige_donde_lo_perdiste to emptyList<Any>()),
        "Elige dónde se encontró" to (Res.string.elige_donde_se_encontro to emptyList<Any>()),
        "Elige el color predominante" to (Res.string.elige_el_color_predominante to emptyList<Any>()),
        "Elige el color principal" to (Res.string.elige_el_color_principal to emptyList<Any>()),
        "Elige la categoría" to (Res.string.elige_la_categoria to emptyList<Any>()),
        "Elige la categoría y cuenta cómo es, dónde y cuándo lo perdiste. Mientras más detalles, mejor." to (Res.string.elige_la_categoria_y_cuenta_como to emptyList<Any>()),
        "Elige la franja horaria" to (Res.string.elige_la_franja_horaria to emptyList<Any>()),
        "Elige la subcategoría" to (Res.string.elige_la_subcategoria to emptyList<Any>()),
        "Elige una categoría" to (Res.string.elige_una_categoria to emptyList<Any>()),
        "Elige una subcategoría" to (Res.string.elige_una_subcategoria to emptyList<Any>()),
        "En verificación" to (Res.string.en_verificacion to emptyList<Any>()),
        "Entrega programada" to (Res.string.entrega_programada to emptyList<Any>()),
        "Entregado" to (Res.string.entregado to emptyList<Any>()),
        "Escribe la respuesta esperada de cada pregunta" to (Res.string.escribe_la_respuesta_esperada_de_cada to emptyList<Any>()),
        "Escribe qué es (mínimo ${ValidateFoundItemUseCase.TITLE_MIN} letras)" to (Res.string.escribe_que_es_minimo_letras to listOf<Any>(ValidateFoundItemUseCase.TITLE_MIN)),
        "Escribe qué es (mínimo ${ValidateReportStepUseCase.TITLE_MIN} letras)" to (Res.string.escribe_que_es_minimo_letras to listOf<Any>(ValidateReportStepUseCase.TITLE_MIN)),
        "Español" to (Res.string.espanol to emptyList<Any>()),
        "Este año" to (Res.string.este_ano to emptyList<Any>()),
        "Estudiante" to (Res.string.estudiante to emptyList<Any>()),
        "Estudiantes" to (Res.string.estudiantes to emptyList<Any>()),
        "Fecha" to (Res.string.fecha to emptyList<Any>()),
        "General" to (Res.string.general to emptyList<Any>()),
        "Gorras" to (Res.string.gorras to emptyList<Any>()),
        "Gris" to (Res.string.gris to emptyList<Any>()),
        "Hoy" to (Res.string.hoy to emptyList<Any>()),
        "Indica desde y hasta cuándo pudo perderse" to (Res.string.indica_desde_y_hasta_cuando_pudo to emptyList<Any>()),
        "Indica dónde queda guardado el objeto" to (Res.string.indica_donde_queda_guardado_el_objeto to emptyList<Any>()),
        "Indica la fecha y hora del hallazgo" to (Res.string.indica_la_fecha_y_hora_del to emptyList<Any>()),
        "Inicio" to (Res.string.inicio to emptyList<Any>()),
        "Inventario" to (Res.string.inventario to emptyList<Any>()),
        "La fecha del hallazgo no puede ser futura" to (Res.string.la_fecha_del_hallazgo_no_puede to emptyList<Any>()),
        "Laboratorios" to (Res.string.laboratorios to emptyList<Any>()),
        "Laptops" to (Res.string.laptops to emptyList<Any>()),
        "Las fechas no pueden ser futuras" to (Res.string.las_fechas_no_pueden_ser_futuras to emptyList<Any>()),
        "Lentes" to (Res.string.lentes to emptyList<Any>()),
        "Libros" to (Res.string.libros to emptyList<Any>()),
        "Libros/Cuadernos" to (Res.string.libros_cuadernos to emptyList<Any>()),
        "Llaveros" to (Res.string.llaveros to emptyList<Any>()),
        "Llaves" to (Res.string.llaves to emptyList<Any>()),
        "Llaves de casa" to (Res.string.llaves_de_casa to emptyList<Any>()),
        "Llaves de vehículo" to (Res.string.llaves_de_vehiculo to emptyList<Any>()),
        "Locker" to (Res.string.locker to emptyList<Any>()),
        "Marca" to (Res.string.marca to emptyList<Any>()),
        "Match confirmado" to (Res.string.match_confirmado to emptyList<Any>()),
        "Mañana" to (Res.string.manana to emptyList<Any>()),
        "Mochilas" to (Res.string.mochilas to emptyList<Any>()),
        "Morado" to (Res.string.morado to emptyList<Any>()),
        "Máximo ${ValidateFoundItemUseCase.BRAND_MAX} caracteres" to (Res.string.maximo_caracteres to listOf<Any>(ValidateFoundItemUseCase.BRAND_MAX)),
        "Máximo ${ValidateFoundItemUseCase.FEATURES_MAX} caracteres" to (Res.string.maximo_caracteres to listOf<Any>(ValidateFoundItemUseCase.FEATURES_MAX)),
        "Máximo ${ValidateFoundItemUseCase.MAX_QUESTIONS} preguntas" to (Res.string.maximo_preguntas to listOf<Any>(ValidateFoundItemUseCase.MAX_QUESTIONS)),
        "Máximo ${ValidateFoundItemUseCase.TITLE_MAX} caracteres" to (Res.string.maximo_caracteres to listOf<Any>(ValidateFoundItemUseCase.TITLE_MAX)),
        "Máximo ${ValidateReportStepUseCase.BRAND_MAX} caracteres" to (Res.string.maximo_caracteres to listOf<Any>(ValidateReportStepUseCase.BRAND_MAX)),
        "Máximo ${ValidateReportStepUseCase.DETAIL_MAX} caracteres" to (Res.string.maximo_caracteres to listOf<Any>(ValidateReportStepUseCase.DETAIL_MAX)),
        "Máximo ${ValidateReportStepUseCase.FEATURES_MAX} caracteres" to (Res.string.maximo_caracteres to listOf<Any>(ValidateReportStepUseCase.FEATURES_MAX)),
        "Máximo ${ValidateReportStepUseCase.TITLE_MAX} caracteres" to (Res.string.maximo_caracteres to listOf<Any>(ValidateReportStepUseCase.TITLE_MAX)),
        "Naranja" to (Res.string.naranja to emptyList<Any>()),
        "Negro" to (Res.string.negro to emptyList<Any>()),
        "No coincide" to (Res.string.no_coincide to emptyList<Any>()),
        "No hay filas con esos filtros." to (Res.string.no_hay_filas_con_esos_filtros to emptyList<Any>()),
        "No hay objetos vencidos ni por vencer." to (Res.string.no_hay_objetos_vencidos_ni_por to emptyList<Any>()),
        "No leídas" to (Res.string.no_leidas to emptyList<Any>()),
        "No se pudieron calcular las métricas" to (Res.string.no_se_pudieron_calcular_las_metricas to emptyList<Any>()),
        "No se pudieron cargar las alertas" to (Res.string.no_se_pudieron_cargar_las_alertas to emptyList<Any>()),
        "No se pudieron cargar las cuentas" to (Res.string.no_se_pudieron_cargar_las_cuentas to emptyList<Any>()),
        "No se pudieron cargar los datos" to (Res.string.no_se_pudieron_cargar_los_datos to emptyList<Any>()),
        "No se pudo cambiar el rol" to (Res.string.no_se_pudo_cambiar_el_rol to emptyList<Any>()),
        "No se pudo cargar el catálogo" to (Res.string.no_se_pudo_cargar_el_catalogo to emptyList<Any>()),
        "No se pudo cargar la auditoría" to (Res.string.no_se_pudo_cargar_la_auditoria to emptyList<Any>()),
        "No se pudo cargar la retención" to (Res.string.no_se_pudo_cargar_la_retencion to emptyList<Any>()),
        "No se pudo compartir el archivo en este dispositivo." to (Res.string.no_se_pudo_compartir_el_archivo to emptyList<Any>()),
        "No se pudo completar" to (Res.string.no_se_pudo_completar to emptyList<Any>()),
        "No se pudo exportar" to (Res.string.no_se_pudo_exportar to emptyList<Any>()),
        "No se pudo revisar" to (Res.string.no_se_pudo_revisar to emptyList<Any>()),
        "No sé" to (Res.string.no_se to emptyList<Any>()),
        "Noche" to (Res.string.noche to emptyList<Any>()),
        "Número no válido (ej. 71234567 o +591 71234567)" to (Res.string.numero_no_valido_ej_71234567_o to emptyList<Any>()),
        "Objeto" to (Res.string.objeto to emptyList<Any>()),
        "Objeto descartado" to (Res.string.objeto_descartado to emptyList<Any>()),
        "Objeto donado" to (Res.string.objeto_donado to emptyList<Any>()),
        "Objeto entregado" to (Res.string.objeto_entregado to emptyList<Any>()),
        "Objeto registrado" to (Res.string.objeto_registrado to emptyList<Any>()),
        "Oficina" to (Res.string.oficina to emptyList<Any>()),
        "Oscuro" to (Res.string.oscuro to emptyList<Any>()),
        "Otro" to (Res.string.otro to emptyList<Any>()),
        "Otro lugar" to (Res.string.otro_lugar to emptyList<Any>()),
        "Otros" to (Res.string.otros to emptyList<Any>()),
        "Otros documentos" to (Res.string.otros_documentos to emptyList<Any>()),
        "Panel" to (Res.string.panel to emptyList<Any>()),
        "Paraguas" to (Res.string.paraguas to emptyList<Any>()),
        "Parqueo" to (Res.string.parqueo to emptyList<Any>()),
        "Pendiente" to (Res.string.pendiente to emptyList<Any>()),
        "Perfil" to (Res.string.perfil to emptyList<Any>()),
        "Persona" to (Res.string.persona to emptyList<Any>()),
        "Plateado" to (Res.string.plateado to emptyList<Any>()),
        "Por vencer" to (Res.string.por_vencer to emptyList<Any>()),
        "Preguntas respondidas" to (Res.string.preguntas_respondidas to emptyList<Any>()),
        "Propuesto" to (Res.string.propuesto to emptyList<Any>()),
        "Rango" to (Res.string.rango to emptyList<Any>()),
        "Rechazado" to (Res.string.rechazado to emptyList<Any>()),
        "Reclamado" to (Res.string.reclamado to emptyList<Any>()),
        "Reclamo" to (Res.string.reclamo_2 to emptyList<Any>()),
        "Reclamo aprobado" to (Res.string.reclamo_aprobado to emptyList<Any>()),
        "Reclamo creado" to (Res.string.reclamo_creado to emptyList<Any>()),
        "Reclamo rechazado" to (Res.string.reclamo_rechazado to emptyList<Any>()),
        "Reclamos" to (Res.string.reclamos to emptyList<Any>()),
        "Recuperado" to (Res.string.recuperado to emptyList<Any>()),
        "Recógelo con tu carnet" to (Res.string.recogelo_con_tu_carnet to emptyList<Any>()),
        "Reporta lo que perdiste" to (Res.string.reporta_lo_que_perdiste to emptyList<Any>()),
        "Reportar" to (Res.string.reportar to emptyList<Any>()),
        "Reporte" to (Res.string.reporte to emptyList<Any>()),
        "Reporte cerrado" to (Res.string.reporte_cerrado to emptyList<Any>()),
        "Responde las preguntas de control sobre detalles que solo el dueño conoce. El staff revisa tu reclamo." to (Res.string.responde_las_preguntas_de_control_sobre to emptyList<Any>()),
        "Retención" to (Res.string.retencion to emptyList<Any>()),
        "Retención vencida" to (Res.string.retencion_vencida to emptyList<Any>()),
        "Revisa si alguien los reclama a tiempo." to (Res.string.revisa_si_alguien_los_reclama_a to emptyList<Any>()),
        "Rojo" to (Res.string.rojo to emptyList<Any>()),
        "Rol cambiado" to (Res.string.rol_cambiado to emptyList<Any>()),
        "Ropa/Accesorios" to (Res.string.ropa_accesorios to emptyList<Any>()),
        "Rosado" to (Res.string.rosado to emptyList<Any>()),
        "Se quitó tu WhatsApp de contacto." to (Res.string.se_quito_tu_whatsapp_de_contacto to emptyList<Any>()),
        "Sede " to (Res.string.sede to emptyList<Any>()),
        "Sede Cochabamba" to (Res.string.sede_cochabamba to emptyList<Any>()),
        "Sede La Paz" to (Res.string.sede_la_paz to emptyList<Any>()),
        "Sede Santa Cruz" to (Res.string.sede_santa_cruz to emptyList<Any>()),
        "Sede Tarija" to (Res.string.sede_tarija to emptyList<Any>()),
        "Sin respuesta esperada" to (Res.string.sin_respuesta_esperada to emptyList<Any>()),
        "Sistema" to (Res.string.sistema to emptyList<Any>()),
        "Staff" to (Res.string.staff to emptyList<Any>()),
        "Tablets" to (Res.string.tablets to emptyList<Any>()),
        "Tarde" to (Res.string.tarde to emptyList<Any>()),
        "Tarjetas bancarias" to (Res.string.tarjetas_bancarias to emptyList<Any>()),
        "Te avisamos si aparece" to (Res.string.te_avisamos_si_aparece to emptyList<Any>()),
        "Te queda 1 intento." to (Res.string.te_queda_1_intento to emptyList<Any>()),
        "Termos/Botellas" to (Res.string.termos_botellas to emptyList<Any>()),
        "Tipo" to (Res.string.tipo to emptyList<Any>()),
        "Todas" to (Res.string.todas to emptyList<Any>()),
        "Todo" to (Res.string.todo to emptyList<Any>()),
        "Todos" to (Res.string.todos to emptyList<Any>()),
        "Toma o sube al menos una foto del objeto" to (Res.string.toma_o_sube_al_menos_una to emptyList<Any>()),
        "Tus respuestas no coinciden con lo registrado." to (Res.string.tus_respuestas_no_coinciden_con_lo to emptyList<Any>()),
        "Vencido" to (Res.string.vencido to emptyList<Any>()),
        "Verde" to (Res.string.verde to emptyList<Any>()),
        "Verificación" to (Res.string.verificacion to emptyList<Any>()),
        "Vigente" to (Res.string.vigente to emptyList<Any>()),
        "WhatsApp guardado: se usará en tus reportes." to (Res.string.whatsapp_guardado_se_usara_en_tus to emptyList<Any>()),
        "Ya lo encontré por mi cuenta" to (Res.string.ya_lo_encontre_por_mi_cuenta to emptyList<Any>()),
        "Ya no lo estoy buscando" to (Res.string.ya_no_lo_estoy_buscando to emptyList<Any>()),
        "\"Hasta\" no puede ser antes de \"Desde\"" to (Res.string.hasta_no_puede_ser_antes_de to emptyList<Any>()),
    )
}

/** Textos del dominio con datos variables ("Se avisó a 2 del staff..."): se reconocen y se traducen con sus datos. */
private val patterns: List<Pair<Regex, StringResource>> by lazy {
    listOf(
        Regex("""^Hace (.+?) min$""") to Res.string.hace_min,
        Regex("""^Hace (.+?) horas$""") to Res.string.hace_horas,
        Regex("""^Hace (.+?) días$""") to Res.string.hace_dias,
        Regex("""^(Tus respuestas no coinciden con lo registrado\.) (.+)$""") to Res.string.mensaje_compuesto,
        Regex("""^(.+?)\ reportes\ activos$""") to Res.string.reportes_activos,
        Regex("""^(.+?)\ objetos\ vencidos$""") to Res.string.objetos_vencidos,
        Regex("""^(.+?)\ objetos\ por\ vencer$""") to Res.string.objetos_por_vencer,
        Regex("""^(.+?)\ por\ vencer$""") to Res.string.por_vencer_3,
        Regex("""^(.+?)\ coincidencias\ nuevas$""") to Res.string.coincidencias_nuevas,
        Regex("""^(.+?)\ días;\ después\ se\ donan\ o\ se\ descartan\.$""") to Res.string.dias_despues_se_donan_o_se,
        Regex("""^(.+?)\ ahora\ es\ (.+?)\.$""") to Res.string.ahora_es,
        Regex("""^(.+?)\ ya\ tiene\ el\ rol\ (.+?)\.$""") to Res.string.ya_tiene_el_rol,
        Regex("""^Se\ avisó\ a\ (.+?)\ del\ staff:\ (.+?)\ y\ (.+?)\ por\ vencer\.$""") to Res.string.se_aviso_a_del_staff_y,
        Regex("""^Te\ quedan\ (.+?)\ intentos\.$""") to Res.string.te_quedan_intentos,
        Regex("""^\"(.+?)\"\ quedó\ como\ (.+?)\.$""") to Res.string.quedo_como,
        Regex("""^¡Hola,\ (.+?)!$""") to Res.string.hola,
        Regex("""^Cuando\ te\ aprueben,\ pasa\ por\ Objetos\ Perdidos\ con\ tu\ carnet\ universitario\.\ Los\ objetos\ se\ guardan\ (.+?)\ días;\ después\ se\ donan\ o\ se\ descartan\.$""") to Res.string.cuando_te_aprueben_pasa_por_objetos_2,
        Regex("""^En\ custodia\ hay\ (.+?)\ y\ (.+?)\.\ (.+?)$""") to Res.string.en_custodia_hay_y,
        Regex("""^En\ custodia\ hay\ (.+?)\.\ (.+?)$""") to Res.string.en_custodia_hay,
        Regex("""^(.+?)\ listo:\ (.+?)\ filas\.$""") to Res.string.listo_filas,
        Regex("""^(.+?)\ •\ (.+?)$""") to Res.string.carrera_y_sede,
        Regex("""^(.+?) días$""") to Res.string.dias,
        Regex("""^(.+?) · (.+)$""") to Res.string.dos_partes_punto,
    )
}

/**
 * Traducciones del catálogo en el idioma actual. Es estado observable: lo que lee [tr] durante la composición se
 * recompone solo cuando [LoadTranslations] termina de cargar el idioma elegido.
 */
private object TranslationCache {
    var templates by mutableStateOf<Map<StringResource, String>>(emptyMap())
}

/** Carga (o recarga al cambiar el idioma) las traducciones del catálogo. Va en la raíz de la app. */
@OptIn(ExperimentalResourceApi::class)
@Composable
fun LoadTranslations(languageKey: Any?) {
    val environment = rememberResourceEnvironment()
    LaunchedEffect(languageKey, environment) {
        val all = (catalog.values.map { it.first } + patterns.map { it.second }).toSet()
        TranslationCache.templates = all.associateWith { getString(environment, it) }
    }
}

private fun format(template: String, args: List<Any>): String =
    args.foldIndexed(template) { i, acc, arg -> acc.replace("%${i + 1}\$s", arg.toString()).replace("%${i + 1}\$d", arg.toString()) }

/**
 * Traduce un texto del dominio al idioma de la app; si no está en el catálogo (dato del usuario) lo deja igual.
 * No es @Composable, así sirve también dentro de lambdas (por ejemplo, para comparar la opción elegida en un chip).
 */
fun String.tr(): String {
    val templates = TranslationCache.templates
    catalog[this]?.let { (res, args) -> return templates[res]?.let { format(it, args) } ?: this }
    for ((regex, res) in patterns) {
        val match = regex.matchEntire(this) ?: continue
        val template = templates[res] ?: return this
        return format(template, match.groupValues.drop(1).map { it.tr() })
    }
    return this
}

/** Para los tests: ¿este texto del dominio tiene traducción? */
fun hasTranslation(text: String): Boolean = text in catalog || patterns.any { it.first.matches(text) }

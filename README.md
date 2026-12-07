# UCB Encuentra

App de objetos perdidos y encontrados de la **UCB Sede Cochabamba (Campus Tupuraya)**. El estudiante reporta lo que perdió, el staff de Objetos Perdidos registra lo que encuentra (con foto e IA), la app propone coincidencias y el dueño lo recupera respondiendo preguntas de control y mostrando su carnet.

Kotlin Multiplatform (Android + iOS) con Compose Multiplatform, Clean Architecture, MVI y Koin · Room 3 offline-first · Firebase (Auth, Firestore, Remote Config, Cloud Messaging) · WorkManager · gRPC (Wire) · ML Kit · Google Maps · Sentry.

Paquete: `bo.edu.ucb.encuentra` · Flavors: `dev` (`bo.edu.ucb.encuentra.dev`) y `prod` (`bo.edu.ucb.encuentra.app`) · **376 tests** + reglas de Firestore probadas en el emulador.

## Arquitectura

```mermaid
flowchart TB
    subgraph App["App Kotlin Multiplatform (shared)"]
        UI["Presentación<br/>Compose Multiplatform + Design System<br/>MVI: State / Event / Effect"]
        DOM["Dominio<br/>Casos de uso + modelos<br/>(matching, reclamos, retención)"]
        DATA["Datos<br/>Repositorios + Room 3 (verdad local)<br/>Sincronización offline-first"]
        UI --> DOM --> DATA
    end
    KOIN(["Koin (DI)"]) -.-> App
    subgraph FB["Firebase (plan Spark)"]
        AUTH["Auth<br/>Google @ucb.edu.bo"]
        FS["Firestore + reglas<br/>reportes, objetos, reclamos,<br/>fotos (Plan B), avisos"]
        RC["Remote Config"]
        FCM["Cloud Messaging"]
    end
    DATA -- "listeners en tiempo real" --> FS
    DATA --> AUTH
    DATA --> RC
    FCM -- push --> UI
    DATA <--> WM["WorkManager<br/>subida diferida, avisos,<br/>logs, retención"]
    WM --> GRPC["LogService (gRPC, Wire)"]
    UI --> ML["ML Kit<br/>etiquetas + texto sensible"]
    UI --> MAPS["Google Maps + ubicación"]
    UI -. errores .-> SENTRY["Sentry"]
```

- **Capas por feature:** `feature/<x>/{data, domain, presentation/{screen, viewmodel}, di}` + `core/`.
- **Offline-first:** las pantallas solo leen Room; Firestore se sincroniza con listeners y lo pendiente lo sube WorkManager cuando vuelve la red.
- **Plan Spark (gratis):** fotos comprimidas en Firestore (sin Storage) y avisos entre teléfonos sin Cloud Functions.
- **Design System** propio en otro repo: https://github.com/MaiteAraucoPorrez/UcbEncuentraDesignSystem (publicado en `ds-repo/`).

## Funcionalidades por rol

| Estudiante | Staff (Objetos Perdidos) | Administrador |
|---|---|---|
| Ingreso con Google UCB | Todo lo del estudiante | Todo lo del staff |
| Reportar objeto perdido (wizard + mapa) | Registrar objeto con fotos e IA | Asignar o quitar staff |
| Posibles coincidencias con su % | Inventario, custodia y retención | Dashboard en tiempo real |
| Catálogo de encontrados (datos limitados) | Verificación de reclamos | Estadísticas y exportación CSV |
| Reclamar con preguntas de control | Programar y confirmar entregas | Registro de auditoría |
| Alertas, notificaciones y push | | |
| Perfil: tema, idioma (es/en), avisos | | |

El detalle de cada tarjeta está en las secciones de abajo (de la más reciente a la más antigua).


## Requisitos

- Android Studio (última estable) con el plugin Kotlin Multiplatform
- JDK 17 o superior
- Android SDK 37
- Para iOS: macOS con Xcode

## Primera vez

1. Clona y cámbiate a `develop`:
   ```bash
   git clone https://github.com/victormancilla-bot/ProyectoPrograMovilV1.git
   cd ProyectoPrograMovilV1
   git switch develop
   ```
2. Copia `local.properties.example` como `local.properties` y llena las claves (pídelas al Integrante A). **Nunca subas `local.properties`.**
   De ahí se genera `Secrets.kt` (`bo.edu.ucb.encuentra.core.config.Secrets`) al compilar.
3. Firebase: coloca `google-services.json` en `androidApp/`. Sin ese archivo la app compila igual, pero Firebase no se inicializa.
4. Abre el proyecto en Android Studio y haz Gradle Sync.

## Cómo correr

- **Android:** en *Build Variants* elige `devDebug` y ejecuta `androidApp`. O por consola:
  ```bash
  ./gradlew :androidApp:assembleDevDebug     # APK en androidApp/build/outputs/apk/dev/debug
  ./gradlew :androidApp:installDevDebug      # instala en el emulador/dispositivo conectado
  ```
- **iOS:** abre `iosApp/` en Xcode y ejecuta.

Ingreso real: **Continuar con Google** con una cuenta `@ucb.edu.bo` (S02). Usuarios de prueba (están en el seed de Room, debajo del botón de Google): el login pide primero el correo y, al tocar **Continuar**, la contraseña `password`:

| Correo | Rol | Entra a |
|---|---|---|
| `estudiante@ucb.edu.bo` | ESTUDIANTE | Inicio · barra: Inicio, Buscar, Reportar, Alertas, Perfil |
| `staff@ucb.edu.bo` | STAFF | Panel · barra: Panel, Inventario, Reclamos, Alertas, Perfil |
| `admin@ucb.edu.bo` | ADMIN | Igual que staff + **Perfil → Roles y permisos** (S03) |
| `ana.gomez@ucb.edu.bo`, `luis.mendoza@ucb.edu.bo`, `carlos.mamani@ucb.edu.bo` | ESTUDIANTE | Inicio (reclamantes del seed) |

En el flavor **dev** hay un **Perfil → Menú de desarrollo** con accesos directos y la demo del Design System (en prod no existe, F07).


## Login y sesión (S01)

- Pantalla del Figma "Login Estudiante": header alto con el escudo, tarjeta blanca, **Continuar** y "Contacta a Sistemas UCB".
- Dos pasos en la misma tarjeta: (1) el correo debe ser **@ucb.edu.bo** (`ValidateInstitutionalEmailUseCase`); (2) contraseña. `AuthenticateUseCase` busca el usuario en Room (`UserRepository`) y responde "Correo o contraseña incorrectos" sin revelar qué correos existen.
- **Sesión persistente** con DataStore (`SessionRepositoryImpl`): guarda solo el id del usuario; al abrir la app se restaura desde Room y se entra directo al home del rol. **Perfil → Cerrar sesión** la borra.
- Para empezar de cero (borra sesión y base): *Ajustes → Apps → UCB Encuentra (dev) → Borrar datos*, o `adb shell pm clear bo.edu.ucb.encuentra.dev`.
- El enlace a Sistemas UCB abre un `mailto:` al correo del parámetro `support_contact` de Remote Config (F08); por defecto `sistemas@ucb.edu.bo`, que es **de prueba** hasta confirmar el contacto real.

## Home del estudiante (L01)

- Pantalla del Figma "Home Estudiante": header con "¡Hola, {nombre}!" y "{carrera} • {sede}" tomados del usuario (no fijo), tarjeta "¿Perdiste algo?" → wizard, **Actividad** y **Accesos rápidos** (Mis reportes, Objetos encontrados, Cómo funciona).
- Actividad en vivo desde Room (`HomeActivityRepository`, `combine` de dos `Flow`): **reportes activos** = Buscando, En verificación o Match confirmado; **coincidencias nuevas** = notificaciones `NEW_MATCH` sin leer (punto rojo si hay). Con el seed: 4 y 1.
- MVI: `HomeState` / `HomeEvent` / `HomeEffect`; tests en `HomeViewModelTest`.
- Pendiente de otras tarjetas: el menú (☰) y la luna de modo oscuro del header (S07).

## Matching fase 1 (M01)

`feature/matching/domain/engine/MatchEngine.kt`: Kotlin puro en `commonMain`, sin UI ni Room.

1. **Filtro duro** (descarta el ruido antes de cualquier IA): misma sede, misma categoría y subcategoría, objeto **DISPONIBLE**, reporte **BUSCANDO** y fechas compatibles (encontrado desde el inicio del rango de pérdida hasta **30 días** después del final).
2. **Score 0–100**:

| Criterio | Puntos | Coincide | No se sabe | No coincide |
|---|---|---|---|---|
| Color | 40 | 40 | 20 | 0 |
| Marca (sin mayúsculas; "Casio fx-991" = "Casio") | 25 | 25 | 12 | 0 |
| Zona | 25 | 25 | 12 ("Otro lugar") | 0 |
| Fechas | 10 | 10 si se encontró dentro del rango | | −1 cada 3 días después |

- Se guardan los pares con score ≥ 30 como **PROPUESTO**, con id fijo por par (`m-<reporte>-<objeto>`): correrlo dos veces no duplica, y no se pisan los descartados.
- `RunMatchingUseCase` implementa el hook `MatchingTrigger`: corre **al enviar un reporte (L04)** contra los objetos DISPONIBLES y **al registrar un hallazgo (H03)** contra los reportes BUSCANDO. Por cada reporte con coincidencias nuevas crea una notificación **NEW_MATCH** al dueño (la cuenta el Home y abre la mejor por deep link). Si el matching falla, el reporte o el objeto igual quedan guardados.
- Tests: `MatchEngineTest` (8, casos borde de fechas, textos, datos desconocidos), `RunMatchingUseCaseTest` (4).

## Mis reportes (L05)

- Pantalla del PDF "Mis Reportes": chips **Todos / Buscando / Verificación** (Verificación = en verificación o con match confirmado) y tarjetas con categoría, nombre, "Reportado: …", ubicación, chip de estado ("Match confirmado", "En verificación", "Vencido"…) y **Ver detalles**. Los que ya no están en curso (cerrados, recuperados, vencidos) aparecen atenuados y al final.
- Lista en vivo desde Room con `Flow` (`MyReportsRepositoryImpl`): crear, cerrar o un match nuevo se ven sin recargar.
- **Detalle del reporte** en la misma pantalla (sin ruta nueva: `NavRoute.kt` está congelado): datos, rango de fechas, ubicación, foto, contacto y **sus coincidencias** con su % (tocar una abre el detalle del match). El botón atrás del teléfono vuelve a la lista (`NavigationBackHandler` de `androidx.navigationevent`, el reemplazo de `BackHandler`).
- **Cerrar reporte** con confirmación y motivo: "Ya lo encontré por mi cuenta" (RECUPERADO) o "Ya no lo estoy buscando" (CERRADO). Solo si está BUSCANDO y es del usuario; queda en la auditoría (`AuditAction.REPORT_CLOSED`). Un reporte cerrado deja de aparecer en Posibles coincidencias y el matching ya no lo toca.
- Estados: cargando, vacío ("Aún no reportaste nada" → Reportar objeto perdido), filtro sin resultados y error con Reintentar.
- Tests: `MyReportsUseCasesTest` (5, con el seed), `MyReportsViewModelTest` (6).

## Matching fase 2 (M02): score ponderado y ranking

- **Score ponderado 0–100** en `MatchEngine`: color, marca, zona, fecha y **texto** (palabras clave del título + descripción, sin tildes ni palabras vacías). Cada criterio da una similitud 0–1 que se multiplica por su peso; los pesos son relativos (no tienen que sumar 100).
- **Pesos y umbrales desde Remote Config** (`RemoteConfigMatchingConfigRepository`, con el mismo data source que F08). Parámetros para crear en la consola de Firebase:

| Parámetro | Por defecto | Qué hace |
|---|---|---|
| `matching_weight_color` | 30 | Peso del color |
| `matching_weight_brand` | 20 | Peso de la marca |
| `matching_weight_zone` | 20 | Peso de la zona |
| `matching_weight_date` | 10 | Peso de la fecha |
| `matching_weight_text` | 20 | Peso del texto |
| `match_threshold` | 30 | Umbral mínimo para proponer (parámetro de F08; antes `matching_min_score`) |
| `matching_top_n` | 5 | Máximo de candidatos por reporte |
| `matching_max_days_to_find` | 30 | Días después de la pérdida en que puede aparecer |

  Mientras no exista `google-services.json`, Firebase no está inicializado y se usan los valores por defecto (sin romper nada). Valores inválidos (pesos negativos o todos en 0) vuelven a los por defecto.
- **Top-N con umbral**: por reporte se proponen los N mejores sobre el mínimo.
- **"No es mío"**: botón en cada tarjeta de Posibles coincidencias (con confirmación). La coincidencia pasa a **DESCARTADO** y el matching nunca la vuelve a proponer; el ranking se re-calcula para que entre el siguiente candidato.
- **Re-matching** (`RunMatchingUseCase`): al crear un reporte, al llegar un hallazgo (para cada reporte afectado) y al editar un reporte (`MatchingTrigger.onReportUpdated`, lo llamará L05). Solo toca reportes **BUSCANDO**; respeta DESCARTADO y CONFIRMADO; actualiza el score de las propuestas que siguen, borra las que quedaron fuera del Top-N y avisa solo por las nuevas.
- Tests: `MatchRankingTest` (7), `RunMatchingUseCaseTest` (9), `MatchEngineTest` (8, con los pesos de la fase 1), `MatchListViewModelTest` (6).

## Posibles coincidencias (M04)

- Pantalla del Figma "Resultados de Matching" (se abre desde "N coincidencias nuevas" del Home): candidatos con `ItemCard` + `ScoreBadge` de color (verde ≥ 80, naranja 50-79, gris < 50) y ranking `#1, #2...` del más al menos parecido. **Nunca un "es / no es"**: siempre un porcentaje.
- Chips por reporte cuando el usuario tiene más de uno con candidatos (primero los que tienen coincidencias por revisar). Los matches descartados ("No es mío", M02) no aparecen; los confirmados dicen "Confirmado".
- **Modificar criterios** vuelve al reporte (Mis reportes, L05). Tocar una tarjeta abre el detalle (M02).
- Estados: cargando, vacío ("Aún no hay coincidencias" → Reportar objeto perdido) y error con **Reintentar**.
- Datos: `MatchRepositoryImpl` combina `lost_reports`, `matches` (nueva consulta `observeActiveByOwner`) y `found_items` de Room, así la lista se actualiza sola cuando M01 agregue matches. Con el seed 2026: Calculadora científica → 92 / 65 / 30 (igual que el mockup) y Cuaderno de Cálculo → 92 confirmado.
- Tests: `ObserveMyMatchesUseCaseTest` (con el seed), `MatchListViewModelTest`.

## Detalle de match (M05)

- Pantalla del PDF "Detalle de Match" (desde una tarjeta de Posibles coincidencias, del detalle de Mis reportes o por deep link `ucbencuentra://match/{id}`): foto del objeto (o el ícono de su categoría si no tiene) con el **% de parecido**, nombre y fecha en que se encontró.
- **Análisis de coincidencia**: "Lo que reportaste" vs "Lo que se encontró" fila por fila (tipo, marca, color con su muestra, lugar y fecha) con **✔ coincide** o **? por verificar**. Usa las mismas similitudes del score (`MatchEngine`, M02): ✔ solo si el dato coincide del todo; distinto o desconocido = ?.
- **Vista limitada del hallazgo** (`FoundItemPreview`): no incluye la descripción del staff, el lugar exacto, la custodia ni las preguntas de control, porque podrían darle las respuestas a quien no es el dueño. La pantalla lo explica en "Información protegida".
- Solo el dueño del reporte ve la coincidencia: con otra sesión, o si ya se descartó, aparece "Coincidencia no disponible".
- **Esto es mío — verificar** → `ClaimMatchUseCase` llama al hook `ClaimRequester` (core), que implementa V02 (`CreateClaimUseCase`, ver abajo). Si el reclamo se crea, los botones se reemplazan por "Reclamo #N enviado"; los errores de V02 ("Ya reclamaste este objeto (Reclamo #N).") se muestran tal cual.
- Si el dueño ya reclamó el objeto, el detalle lo sabe desde Room y muestra su reclamo con el estado en vez de los botones.
- **No es lo mío, seguir buscando** → confirmación y `RejectMatchUseCase` (M02): la coincidencia se descarta, se re-calcula el ranking y se vuelve a la lista.
- Los botones solo aparecen en coincidencias **propuestas** de un reporte abierto; si ya está confirmada o el reporte se cerró se muestra un aviso.
- Tests: `MatchDetailUseCasesTest` (8, con el seed), `MatchDetailViewModelTest` (7).

## Dashboard Administrador (D01)

Pantalla del Figma "Dashboard Admin" (pestaña **Panel** del staff): "Panel — {sede}", 4 contadores, "Registrar objeto encontrado" (abre H03) y "Últimos reclamos pendientes" (los 3 más recientes, con "Hace 2 horas") + **Ver todos** (lista de reclamos). Tocar un reclamo abre su detalle; tocar un contador lleva a Inventario o Reclamos.

| Contador | Qué cuenta |
|---|---|
| Objetos en custodia | objetos DISPONIBLE o RECLAMADO |
| Pendientes de entrega | reclamos APROBADO (el dueño todavía no lo recogió) |
| En verificación | reclamos EN_VERIFICACION (respondieron las preguntas; decide el staff) |
| Por vencer (en rojo) | objetos DISPONIBLE cuya retención vence en los próximos 7 días |

**En tiempo real, sin refrescar** (tema "Base de datos en tiempo real" del plan, como la feature `realtimedatabase` del docente):

- `RealtimeStatsDataSource` escucha el nodo `stats/` de **Firebase Realtime Database** con `reference("stats").valueEvents` (GitLive `firebase-database`).
- Mientras no llega (o si Firebase no está configurado: todavía no hay `google-services.json`, o falta algún contador), se usan los mismos contadores calculados con `COUNT` de **Room**, que también son `Flow` y se actualizan solos. La pantalla indica la fuente: "En vivo · Firebase Realtime Database" o "En vivo · datos del dispositivo".
- "Por vencer" depende de la hora: se recalcula cada 30 minutos aunque la base no cambie.

Nodo a crear en la consola (F08), con números enteros; lo puede mantener N03 desde el servidor:

```json
{ "stats": { "en_custodia": 142, "pendientes_entrega": 18, "en_verificacion": 5, "por_vencer": 3 } }
```

- Tests: `ObserveDashboardStatsUseCaseTest` (sin Firebase → Room, Firebase reemplaza a Room al llegar, nodo faltante, actualización en vivo), `DashboardViewModelTest` (sede, contadores, reclamo nuevo sin refrescar, navegación) y `FormatRelativeTest`.

## Sede Cochabamba

- La app funciona en la **UCB Sede Cochabamba (Campus Tupuraya)**: `Campus.DEFAULT = COCHABAMBA` para las cuentas nuevas, datos de prueba en Cochabamba y mapa del campus centrado en Tupuraya.
- Los teléfonos que ya tenían datos de La Paz los corrigen solos al abrir la app (`DatabaseSeeder`), y las cuentas de Google creadas con el valor anterior pasan a Cochabamba.
- Tópico de push del staff: `staff-cochabamba`.

## iOS (Q07)


- La app iOS usa el mismo código común (Compose Multiplatform). **No se puede compilar desde Windows**: pasos para una Mac y estado de cada punto en [`docs/IOS.md`](docs/IOS.md).
- Hechos para iOS: notificaciones locales (UNUserNotificationCenter), permisos de notificaciones y cámara, textos de permisos en `Info.plist` y **una pantalla nativa SwiftUI** ("Cómo funciona") embebida en Compose con `UIKitViewController`.
- Con fallback: cámara y galería, compartir CSV, mapa, IA de visión, push (APNs) y envío de logs.

## Ubicación con Google Maps (H04)


- **Mapa del campus** en el paso 3 del reporte ("¿Dónde lo perdiste?") y en "Registrar objeto": botón **Marcar en el mapa** debajo de la lista de zonas. Las zonas del campus aparecen como marcadores; tocar el mapa (o una zona) pone el pin. Con el botón **Mi ubicación** se usa el GPS.
- Se guarda **latitud/longitud + la zona más cercana** (`CampusMap.nearestZone`; a más de 120 m de toda zona → "Otro lugar"). La zona sigue siendo lo que usa el matching.
- **Permiso de ubicación** con su explicación (F11); sin permiso, o sin mapa, se elige la zona de la lista (fallback).
- **API key**: `MAPS_API_KEY` en `local.properties` (nunca en git), restringida en Google Cloud al paquete `bo.edu.ucb.encuentra.dev/.app` + SHA-1 de la llave. Sin key no se muestra el mapa.
- iOS: lista de zonas (fallback).
- El punto exacto es privado: no va a la copia pública de los objetos (S04). Room v6.
- Tests: `CampusMapTest` (4).

## Privacidad de fotos: datos sensibles difuminados (S06)


- La **miniatura pública** del catálogo se arma recién después de leer el texto de la foto con **ML Kit Text Recognition** (Android, sin internet) y **pixelar** las líneas con CI, tarjetas, teléfonos, correos o nombres (`SensitiveRegions` + `SensitiveText`, código común).
- El **original** queda solo para el staff (H06/S04). Los **documentos** (carnet, cédula, tarjetas) no tienen miniatura pública.
- Si el detector falla, no se publica una foto sin revisar. iOS: no sube fotos (fallback manual).
- Política completa: [`docs/MODERACION_FOTOS.md`](docs/MODERACION_FOTOS.md).
- Tests: `PhotoPrivacyTest` (4).

## Atributos con visión por computadora (H02)


- **La IA sugiere, el staff confirma.** Al abrir "Registrar objeto" con fotos, la primera foto se analiza y se precargan **categoría, subcategoría y color** con el chip "Sugerido por IA · 87 %". El staff los cambia si hace falta ("Corregido por el staff"). Nada se guarda sin que el staff toque "Registrar".
- **Android:** ML Kit Image Labeling (modelo dentro del APK, funciona sin internet) → `LabelMapper` traduce las etiquetas en inglés ("Mobile phone", "Backpack"…) a nuestras subcategorías.
- **Color dominante en código común** (`DominantColor`): histograma sobre la foto reducida a 48×48 (solo el centro); cada píxel vota por el color más cercano de la paleta de la app.
- **iOS:** `ImageAnalyzer` sin ML Kit → ingreso manual.
- **Se guarda** en el objeto (`ai_suggested`, `ai_confidence`, `ai_corrected`; Room v5 con migración automática).
- Flag `ai_suggestions_enabled` de Remote Config (F08): ahora viene **encendido** por defecto.
- Tests: `AttributeExtractionTest` (6).

## Dataset de validación del matching (M06)

`MatchingDatasetTest` (commonTest) corre el matching completo (M01 filtros + M02 score + M03 semántica) sobre 8 casos realistas del campus: objetos casi iguales que solo se distinguen por un detalle (sticker, nombre en cinta), otra zona, marca olvidada, fecha fuera del rango, otra subcategoría, otra sede, objeto ya entregado y "ningún candidato correcto".

- Cada caso declara el objeto que debería salir primero (o ninguno).
- Se exige que **todos** acierten y que la precisión@1 sea ≥ 90 %.
- Para agregar un caso: sumar un `Case(...)` a la lista; si falla, el mensaje dice cuál salió en su lugar.

## Matching fase 3: similitud semántica (M03)


- **Solo sobre los candidatos** que ya pasaron el filtro duro de M01 (pocos), nunca sobre todo el inventario.
- `SemanticSimilarityProvider` con dos implementaciones:
  - **Local: TF-IDF + coseno** (`TfIdfSimilarity`). Las palabras raras ("pikachu", "xps") pesan más que las comunes; plurales y tildes cuentan como la misma palabra.
  - **Remota con Ktor** (`KtorSemanticSimilarity`): proxy de embeddings propio (la API key vive en el servidor, nunca en la app). URL en Remote Config `matching_semantic_proxy_url`; vacía = solo local. Si el proxy falla, se usa el local.
- **Solo texto no sensible:** antes de comparar se quitan CI, tarjetas, teléfonos, correos y nombres (`SensitiveText.redact`).
- **Mezcla con M02:** `score = (1 − peso) · M02 + peso · semántica · 100`, con `matching_semantic_weight` (por defecto 0.3).
- Tests: `SemanticMatchingTest` (7, incluye un mini dataset de M06).

## Idiomas español / inglés con Localise.biz (F09)

- **Recursos de Compose Multiplatform:** `shared/src/commonMain/composeResources/values/strings.xml` (español, base) y `values-en/strings.xml` (inglés), **794 textos** con las mismas claves. En las pantallas: `stringResource(Res.string.clave, datos...)` (los datos van como `%1$s`, `%2$s`).
- **Idioma de la app** = el elegido en *Perfil → Apariencia e idioma* (S07), aunque el teléfono esté en otro. Se aplica al instante (`LocalAppLocale`, receta oficial de CMP).
- **Textos que nacen fuera de la UI** (etiquetas de enums del dominio, mensajes de validación y de los ViewModels): catálogo estilo *gettext* en `core/presentation/Tr.kt`. El texto en español es la clave y la pantalla lo traduce al mostrarlo con `texto.tr()`; los que llevan datos ("Se avisó a 2 del staff…") se reconocen con un patrón y se traducen con sus datos. Así el dominio no depende de Compose.
- **Quedan en español a propósito** los datos guardados: notas de auditoría, notificaciones ya enviadas, columnas del CSV, nombres de colores (los compara el matching) y lo que escribe el usuario.

### Flujo con Localise.biz

1. Proyecto **UCB Encuentra** en Localise.biz con **Spanish (es)** como base y **English (en)**.
2. **Subir** (Import) `values/strings.xml` como Spanish y `values-en/strings.xml` como English cada vez que se agregan claves en el código.
3. Traducir o corregir en la web (el equipo entra como *Translator*).
4. **Bajar** a la app: poner la clave de exportación (solo lectura) en `local.properties` como `LOCALISE_KEY=...` y correr

   ```bash
   ./gradlew :shared:downloadTranslations
   ```

   Reescribe `values/` y `values-en/`. Si a Localise le falta alguna clave del código, **no escribe nada** y avisa cuáles (paso 2).

- Tests: `StringsResourcesTest` (mismas claves en los dos idiomas, sin textos vacíos, toda clave usada existe) y `HardcodedTextTest` (ninguna pantalla tiene texto escrito a mano; toda etiqueta y mensaje del dominio tiene traducción; los mensajes con datos se reconocen).

## Logs remotos por gRPC (G01)


- **Proto** `shared/src/commonMain/proto/ucb/logs/log_service.proto` (`ApiLog`, `LogBatch`, `LogService.SendLogs`); Wire genera los mensajes y el cliente (`GrpcLogServiceClient`).
- **`AppLogger`** (común): nivel, tag, mensaje, stacktrace, usuario, versión, flavor y plataforma. Recibe los errores de `AppErrors` (F07) y los eventos que se le pasen con `event()`.
- **Buffer en Room** (`app_logs`, Room v4 con migración automática, máximo 500) y **envío por lotes de 100** con WorkManager (`LogUploadWorker`): uno pronto cuando hay un error y uno periódico cada hora, con red y backoff.
- **URL por flavor** (`LOGS_URL`, F07): en dev `http://10.0.2.2:50051` (la PC vista desde el emulador, HTTP/2 sin TLS); en prod `GRPC_LOGS_URL` de `local.properties`. Sin URL no se envía nada.
- **Servidor de prueba:** `tools/log-server` (Node). `npm install && npm start` y se ven los logs en la consola (y en `logs.jsonl`). `node selftest.mjs` manda uno de prueba.
- iOS: guarda los logs pero no los envía (el cliente gRPC de Wire usa OkHttp, que es solo de Android/JVM).
- Tests: `AppLoggerTest` (5).

## Ícono y nombre de la app

- **Ícono adaptativo** (`androidApp/src/main/res`): fondo dorado UCB en degradado (#F7C948 → #F2A900) con una lupa azul UCB que contiene objetos típicos de un universitario (cuaderno y llave): *encontrar lo que se perdió en el campus*. Vectorial (`drawable/ic_launcher_background.xml`, `drawable-v24/ic_launcher_foreground.xml`), con versión **monocromática** para los íconos temáticos de Android 13+ y PNG en `mipmap-*` para Android 7.
- **Nombre por flavor:** `prod` → **UCB Encuentra**; `dev` → *UCB Encuentra (dev)*, para tener las dos instaladas sin confundirlas. Para la demo y la entrega: `./gradlew :androidApp:assembleProdDebug`.

## Flavors dev/prod y Sentry (F07)


- **`buildConfigField` por flavor** (`androidApp/build.gradle.kts`): `SENTRY_DSN`, `LOGS_URL` (servidor gRPC de G01) y `DEBUG_HUB`. Los valores secretos salen de `local.properties` (`SENTRY_DSN`, o `SENTRY_DSN_DEV`/`SENTRY_DSN_PROD`; `GRPC_LOGS_URL`), nunca de git. Ver `local.properties.example`.
- **Sentry Android** (`io.sentry:sentry-android`): se inicia en `MainApplication` solo si hay DSN, con `environment` = flavor y `release` = paquete@versión. Sin datos personales (`sendDefaultPii = false`).
- **Errores en un solo lugar:** `AppErrors.report(error, dónde)` (commonMain). Lo usan la sincronización y los workers; en Android lo manda a Sentry, y G01 lo manda además al log remoto. Las caídas las captura Sentry solo.
- **Hub de debug solo en dev:** el "Menú de desarrollo" del Perfil y sus rutas (`DevMenu`, demo del DS) solo existen con `DEBUG_HUB = true` (flavor dev).
- Tests: `AppErrorsTest` (3).

## Push con Firebase Cloud Messaging (N02)


- **Token por usuario:** al iniciar sesión con cuenta UCB se guarda en `push_tokens/{token}` (con su `userId`); al cerrar sesión se borra (`deleteToken`) y el teléfono sale de los tópicos.
- **Tópicos:** `estudiante` para los estudiantes; `staff` y `staff-<sede>` (por ejemplo `staff-cochabamba`) para el staff y el admin.
- **`UcbMessagingService`**: con la app abierta, el push pasa por el centro de notificaciones (queda en la Bandeja y se muestra). Con la app en segundo plano lo muestra el sistema y, al tocarlo, se abre el deep link del dato `link`.
- **Probar desde la consola de Firebase:** *Messaging → Nueva campaña → Notificaciones*, destino **tópico** `estudiante` (o `staff-cochabamba`) y, en *Opciones adicionales → Datos personalizados*, `link` = `ucbencuentra://match/<id>` y `type` = `NEW_MATCH`.
- Solo se aceptan links `ucbencuentra://`. Sin servidor (plan Spark) no se manda push automático: los avisos de la app viajan por el Plan B de N03.
- **iOS:** necesita APNs (cuenta de Apple Developer y una Mac). Mientras tanto, iOS recibe los avisos por N03.
- Tests: `FcmPushTest` (6).

## Avisos entre teléfonos, Plan B del push (N03)


- **Sin Cloud Functions** (plan Spark): los avisos para otra persona se guardan en `notifications/{id}` de Firestore (`FirestoreNotificationOutbox`, desde el `NotificationCenter` de N01). El teléfono del destinatario escucha **sus** avisos (`NotificationSync`), los guarda en Room y los muestra como notificación local (respeta las preferencias de S07).
- **Disparadores cubiertos:**
  - Nuevo hallazgo → coincidencia → aviso al estudiante (lo calcula el teléfono del staff al registrar; id fijo por coincidencia, así no llega dos veces).
  - Reclamo aprobado / rechazado / entrega programada / entregado → aviso al estudiante.
  - Objeto X días sin reclamar → aviso al staff (chequeo diario de D04).
  - Proxy de embeddings (M03): sin servidor; M03 usa el cálculo local.
- **Con la app cerrada:** `RemoteEventsWorker` (WorkManager, cada 15 min con red) abre la sincronización 25 s, baja lo nuevo y muestra los avisos.
- Los avisos leídos y borrados con "Limpiar" (N04) no vuelven a bajar.
- Reglas: solo el destinatario los lee; cualquiera con cuenta UCB crea avisos nuevos sin leer; el destinatario solo cambia "leída".
- Tests: `NotificationSyncTest` (6) y la prueba de reglas en el emulador.

## Fotos en Firestore + Coil (H06)


- **Plan B de Storage** (plan Spark): cada foto es un documento de Firestore con el JPEG reducido en base64. En Room y en los documentos queda una referencia `fsphoto://colección/id`.
  - `found_item_photos/{itemId}-{n}`: originales a 1024 px, **solo staff**.
  - `found_item_thumbs/{itemId}`: miniatura de 320 px de la primera foto para el catálogo del estudiante (la copia pública lleva `thumbnail`).
  - `report_photos/{reportId}`: foto de referencia del reporte (dueño y staff).
- **Subida** (`PhotoUploadSync`): la foto queda en la caché local (el teléfono la sigue viendo sin internet), la fila de Room pasa a la referencia y la escritura entra a la cola de W01: si no hay red o la app se cierra, la sube el worker con reintentos.
- **Coil 3**: `RemotePhotoFetcher` carga `fsphoto://` (se baja una vez y queda en disco); `file://` y `https://` siguen igual. Se registra en `App` con `setSingletonImageLoaderFactory`.
- iOS: muestra las fotos de Firestore; subir desde iOS queda pendiente (cámara de iOS, Q07).
- Tests: `PhotoSyncTest` (8).

## Sincronización diferida con WorkManager (W01)


- **Cola de pendientes en Room** (`pending_writes`, Room v3 con migración automática): cada subida a Firestore entra a la cola antes de enviarse y sale cuando el servidor la confirma. Solo guarda colección + id: al subir se lee la fila actual, así viaja la última versión.
- **`SyncPendingWorker`** (CoroutineWorker) sube lo pendiente **aunque la app esté cerrada**, con restricción de red. Se programa con un `OneTimeWorkRequest` cada vez que algo entra a la cola (espera 20 s: con la app abierta la sincronización normal suele ganar) y un `PeriodicWorkRequest` de respaldo cada 6 h.
- **Reintentos:** `Result.retry()` con backoff exponencial (30 s, 1 min, 2 min…). Tras 8 fallos la escritura se descarta (por ejemplo, una que las reglas rechazan siempre). Sin sesión de Firebase no se sube nada y la cola espera.
- **iOS:** sin WorkManager; lo pendiente se sube al volver a abrir la app (la sincronización arranca sola al iniciar sesión).
- Para ver el worker: `adb logcat -s UcbSync`.
- Tests: `PendingWritesTest` (5).

## Reglas de seguridad y privacidad (S04)


- **Reportes de pérdida NO públicos:** solo el dueño y el staff los leen (`lost_reports`).
- **Objetos encontrados con campos limitados:** `found_items` (descripción, color, marca, custodia) es **solo del staff**. El estudiante lee `found_items_public`: título, categoría, zona, fecha, estado y preguntas de control. Así nadie arma un reclamo falso copiando la descripción. El teléfono del staff mantiene la copia pública (`publicMirrorSync`); el del estudiante solo la baja.
- Como el estudiante ya no escribe objetos, cuando al staff le llega un reclamo abierto marca el objeto como **RECLAMADO** en su teléfono.
- **Validación de escrituras** en las reglas: campos obligatorios, textos con largo máximo (título 80, descripción 1000…), rango de fechas válido, máximo 5 preguntas/respuestas y 6 fotos; la copia pública no admite campos privados.
- **Storage por rol** (`firebase/storage.rules`): miniatura para toda cuenta UCB, original solo staff. Listas para cuando se active Storage (hoy plan Spark: fotos en Firestore, H06).
- **Pruebas con el emulador de reglas:** `firebase/rules-test` (8 casos). `cd firebase/rules-test && npm install`, luego desde la raíz: `firebase emulators:exec --only firestore --project demo-ucb-encuentra "node --test firebase/rules-test/rules.test.mjs"`.
- Tests Kotlin: 3 nuevos en `OfflineFirstSyncTest` y 1 en `FirestoreActivitySyncTest`.

## Reclamos, coincidencias y auditoría en Firestore (L06b)


- Mismo motor offline-first de L06 (`OfflineFirstSync`) para **`claims`** y **`matches`**, más dos sincronizaciones propias: **`audit_logs`** (append-only) y **`found_item_secrets`** (respuestas esperadas). Todo en `core/data/sync/FirestoreActivitySync.kt`; L06 y L06b corren juntos con `CompositeRemoteSync`.
- **Reclamos en tiempo real:** el estudiante escucha sus reclamos (`claimantId`) y el staff todos; cuando el staff aprueba, programa o entrega desde otro teléfono, el cambio llega a Room y la pantalla se actualiza sola.
- **Coincidencias:** el documento lleva el `ownerId` del reporte (Room no lo guarda) para que el estudiante escuche solo las suyas. Se suben cuando el dueño del reporte ya es conocido.
- **Auditoría:** cada teléfono sube las acciones de su usuario; solo el staff baja las de todos (visor de S05). La clave del documento sale del contenido (`auditKey`), así la misma acción no se duplica en ningún lado.
- **Respuestas esperadas** (`found_item_secrets/{itemId}`): solo staff. El estudiante nunca las recibe: su reclamo pasa a "En verificación" y el staff compara las respuestas en el panel (V03).
- **Números de reclamo:** desde #10000 con un salto al azar, para que dos teléfonos no repitan el número; si igual chocan, esa fila se salta sin detener la sincronización.
- **Reglas** (`firebase/firestore.rules`, publicadas): reclamos (reclamante o staff; el estudiante solo crea en PENDIENTE y cambia sus respuestas), coincidencias (dueño o staff), respuestas esperadas (solo staff) y auditoría con hora del teléfono (no en el futuro).
- Tests: `FirestoreActivitySyncTest` (12, con fakes de Room y Firestore).

## Reportes y objetos en Firestore, offline-first (L06)

- **Room es la verdad local:** las pantallas leen y escriben solo Room; la app funciona igual sin internet.
- **Firestore como remoto** (`lost_reports/{id}`, `found_items/{id}`, mismo id que en Room): `OfflineFirstSync` sube cada cambio local y un **listener en tiempo real** guarda en Room lo que cambia en otros teléfonos. Sin conexión, las escrituras quedan en la cola de Firestore y se envían al reconectar.
- **Al abrir la app gana el remoto** (primera foto de Firestore, sale de su caché); después se suben las filas que solo están en el teléfono. Sin bucles: se recuerda lo último conocido de cada documento y se ignoran los avisos viejos de Room.
- **Mappers DTO ↔ Entity** en `core/data/remote/dto/SyncDtos.kt`. Las respuestas esperadas de las preguntas de control **no** se suben (el estudiante puede leer `found_items`).
- **Quién ve qué:** el estudiante sincroniza solo sus reportes; el staff, todos. Todos leen los objetos encontrados; solo el staff los registra. Las reglas están en `firebase/firestore.rules`.
- Solo con **cuenta de Google**: las cuentas de prueba y los datos del seed (`u-...`) se quedan en el teléfono.
- Tests: `OfflineFirstSyncTest` (repositorios fake de Room y Firestore). Reclamos, matches y auditoría: ver L06b.


## Firebase e inicio de sesión con Google (S02)

**Proyecto Firebase:** `ucb-encuentra-2026` (apps `bo.edu.ucb.encuentra.dev` y `bo.edu.ucb.encuentra.app`, Firestore en `southamerica-east1`).

- **Configurar en tu PC:** descarga `google-services.json` de la consola (Configuración del proyecto → Tus apps) y guárdalo en `androidApp/` (está en `.gitignore`, no se sube). Si no lo tienes, la app compila igual y el botón de Google avisa que falta la configuración.
- **Huellas SHA:** para que Google Sign-In funcione en tu PC, agrega la SHA-1 de tu llave debug (`./gradlew :androidApp:signingReport`) a las dos apps en la consola.
- **Reglas de Firestore:** `firebase/firestore.rules` (se publican con `firebase deploy --only firestore:rules`; `firebase.json` y `.firebaserc` ya apuntan al proyecto).
- **Continuar con Google** (Credential Manager, solo cuentas `ucb.edu.bo`) → Firebase Auth → `users/{uid}`: se crea con rol **ESTUDIANTE** al primer ingreso (las reglas no permiten otro rol al crear) o se respeta el rol que dio un admin. Se guarda en Room y queda la sesión persistente.
- **Solo @ucb.edu.bo:** cualquier otra cuenta se rechaza y se cierra en Firebase.
- **Token expirado y logout:** al abrir la app, si la cuenta es de Google y Firebase ya no tiene sesión, se vuelve al Login; cerrar sesión también cierra Firebase.
- **Cuentas de prueba** (`estudiante@`, `staff@`, `admin@ucb.edu.bo` / `password`) siguen debajo del botón de Google para las demos de staff y admin.
- Requiere **JVM target 17** (las funciones inline de GitLive Firestore vienen compiladas para 17). Tests: `SignInWithGoogleTest`, `LoginViewModelTest`.

## Exportar a CSV (D03)

Reportes de cumplimiento para la oficina: en **Estadísticas**, el ícono de descarga abre **Exportar datos** (solo staff).

- **Inventario** (código, objeto, categoría, tipo, color, marca, zona, lugar exacto, encontrado, estado, retención, vence, custodia, registrado por) o **Auditoría** (fecha, hora, acción, persona, sobre qué, detalle; con los nombres legibles del visor de S05).
- **Filtros:** fecha (30 días, 90 días, este año, todo o rango) y, en el inventario, estado del objeto. La pantalla muestra cuántas filas saldrán.
- **CSV pensado para Excel en español** (`core/util/Csv`): separador `;`, BOM UTF-8 (acentos y ñ), comillas RFC 4180 y protección contra inyección de fórmulas (un `'` delante de lo que empieza con `= + - @`).
- **Compartir (expect/actual):** Android escribe en `cache/exports` (se limpia en cada exportación) y abre "Compartir" con el FileProvider de la app (`res/xml/file_paths.xml`); iOS pendiente.
- Cada exportación queda en la auditoría (`DATA_EXPORTED`). Tests: `ExportTest`.

## Estadísticas (D02)

Datos para la oficina de Objetos Perdidos: botón **Estadísticas** en el Panel (solo staff).

- **Tiempo promedio de retención:** de "encontrado" a que salió de custodia (entregado, donado o descartado). Aparte: promedio hasta la entrega a su dueño y cuántos días llevan los que siguen en custodia.
- **Tasa de recuperación por categoría:** de los objetos encontrados, qué porcentaje volvió a su dueño.
- **Gráfico simple:** barras horizontales de una sola serie (color primario del DS, extremos redondeados, pista recesiva) con el dato escrito en cada fila ("1 de 3 devueltos"), que sirve también como tabla y para lectores de pantalla.
- **Filtro por rango de fechas** (fecha en que se encontró): 30 días, 90 días, este año, todo o un rango con calendario ("desde" y "hasta" inclusivos; si se invierten, se ordenan solos).
- La salida de custodia sale del reclamo entregado (V04) o de la auditoría (donado/descartado, D04). Cálculo puro en `MetricsCalculator` (`feature/dashboard`). Tests: `MetricsTest`.

## Splash, permisos y estados offline (F11)

Pantallas que el PDF no tiene pero toda app real necesita (clases "Permisos en Android" y "Toast, SnackBar").

- **Splash:** en Android 12+ el splash del sistema usa el azul UCB (`Theme.UcbEncuentra`, `res/values-v31/themes.xml`); después, mientras se cargan los datos y la sesión, `SplashScreen` (Compose) con el escudo, el nombre y un indicador.
- **Justificación de permisos:** `AppPermission` (Avisos, Cámara, Ubicación) con para qué se usa y la alternativa si se niega; `rememberPermissionRequester` (expect/actual) y un único `PermissionRationaleDialog` ("Permitir" o "Abrir ajustes" si ya se negó para siempre).
  - Avisos: al entrar, si el teléfono no dio el permiso, se explica una sola vez y recién se pide; con "Ahora no" no se insiste (los avisos siguen en la bandeja).
  - Cámara (H01) usa el mismo diálogo.
  - **Perfil > Permisos:** estado de cada permiso que usa el rol (staff: avisos, cámara, ubicación; estudiante: avisos, ubicación) y botón "Activar"; se relee al volver de Ajustes.
- **Banner sin conexión + Reintentar:** `ConnectivityMonitor` (Android: `ConnectivityManager`, permiso ACCESS_NETWORK_STATE; iOS: siempre conectado por ahora). El banner va sobre la barra inferior; la app sigue funcionando con Room. "Reintentar" vuelve a consultar y, si hay red, refresca Remote Config.
- **Mensajes unificados:** `UserMessages` (core) + un solo `SnackbarHost` en `MainScaffold` con colores del DS (éxito verde, error rojo, información azul). Lo usan Roles (S03), Retención (D04) y Perfil (S07), que antes tenían cada uno su propio aviso.
- Permisos de ubicación declarados para H04 (mapa).

## Perfil y Ajustes (S07)

Pestaña **Perfil** de ambos roles (no está en el PDF; se armó con el DS siguiendo el UserState de ucbp1).

- **Datos del usuario:** iniciales, nombre, correo, facultad • sede y chip del rol.
- **Preferencias en DataStore** (la misma de la sesión): del **teléfono** — tema (Sistema/Claro/Oscuro, se aplica en vivo en `App.kt`) e idioma (Español/English, F09) —; y por **usuario** (varios comparten el teléfono en la demo) — qué avisos mostrar en el sistema (estudiante: Coincidencias y Reclamos; staff: Retención) y el WhatsApp de contacto.
- **Avisos apagados:** el `NotificationCenter` (N01) ya no los muestra en la barra, pero siguen llegando a la bandeja de Alertas (N04).
- **WhatsApp de contacto:** celular boliviano (8 dígitos, +591 opcional); se prellena en el paso 3 del wizard de reporte.
- **Cerrar sesión** con confirmación: borra el token push (`PushTokenRegistry`, hoy `NoPushToken`; N02 lo implementa) y la sesión.
- El admin ve además **Roles y permisos** (S03). "Menú de desarrollo" sigue al final mientras haya pantallas de prueba.
- Tests: `PreferencesTest` y `ReportWizardViewModelTest` (prellenado del WhatsApp).

## Registro de auditoría (S05)

Quién reclamó, cuándo, quién aprobó y quién entregó: sin esto el sistema es indefendible ante un reclamo falso.

- **Append-only de verdad:** el DAO solo tiene `@Insert`, y además dos triggers SQLite (`AuditAppendOnly`, `RoomDatabase.Callback.onOpen`) rechazan cualquier `UPDATE` o `DELETE` sobre `audit_logs` ("audit_logs es append-only"). Se crean con `IF NOT EXISTS` al abrir la base, así aplican también a bases existentes sin migración.
- **Firestore:** reglas en `firebase/firestore.rules` para `audit_logs`: lee solo el staff; cada quien crea registros de SUS acciones (`actorId == auth.uid`, hora del servidor); `update` y `delete` prohibidos para todos.
- **Eventos:** se escriben con `AuditRecorder` desde los use cases: objeto registrado, custodia, reclamo creado, respuestas (también los intentos fallidos), aprobado, rechazado, entrega programada, entregado, donado, descartado, rol cambiado, reporte cerrado.
- **Visor para staff:** botón **Registro de auditoría** en el Panel. Lista por día con nombres legibles (persona, objeto con su código, "Reclamo #1024 · Billetera"). Filtros por **objeto** (texto: nombre, código o n.º de reclamo; los reclamos se encuentran también por el código de su objeto), **persona** (solo quienes hicieron algo) y **fecha** (Hoy, 7 días, 30 días, Todo). Solo lectura.
- Tests: `AuditTrailTest` (cada use case sensible escribe su evento con el actor correcto) y `AuditViewerTest`.

## Objetos encontrados y Cómo funciona (L07)

Pestaña **Buscar** del estudiante y accesos rápidos del Inicio (el PDF no tiene estas pantallas: se armaron con el DS).

- **Catálogo limitado:** solo objetos DISPONIBLES, del más reciente al más antiguo, con `ItemCard`: **categoría, tipo, zona y fecha**. No se muestran el título que escribió el staff, la descripción, el color, la marca, la custodia ni las preguntas de control (con eso cualquiera podría reclamar algo ajeno). El recorte se hace en la capa de datos (`CatalogItem`), así esos campos nunca llegan a la pantalla.
- **Foto difuminada** (`Modifier.blur`, Android 12+): se ve qué tipo de objeto es, pero no stickers, nombres ni documentos. Sin foto, el ícono de la categoría.
- **Filtros** por categoría y por zona (solo se ofrecen las que tienen objetos) y "Quitar filtros".
- **¿Es tuyo? Repórtalo** abre el wizard de reporte: el matching lo conecta con el objeto y el reclamo sigue el flujo normal (preguntas de control + staff).
- **Cómo funciona** en 4 pasos (Reporta → Te avisamos → Demuestra que es tuyo → Recógelo con tu carnet). Los días de retención salen de Remote Config (F08).
- Código: `feature/foundcatalog`. Tests: `FoundCatalogTest`.

## Política de retención automática (D04)

Los objetos encontrados se guardan `retention_days` (Remote Config, 90 por defecto). Al vencer, el staff decide si se **donan** o se **descartan**.

- **Por vencer / Vencido:** se calculan con la fecha de retención (`FoundItem.retentionState`, H07): vencido = ya pasó; por vencer = vence en los próximos 7 días. Solo aplica a objetos DISPONIBLES.
- **WorkManager** (patrón de la clase: expect/actual): `RetentionScheduler` programa un `PeriodicWorkRequest` **diario** (`ExistingPeriodicWorkPolicy.KEEP`, batería no baja) desde `MainApplication`; `RetentionCheckWorker` (`CoroutineWorker` + `KoinComponent`) recupera la sesión y corre `CheckRetentionUseCase`. En iOS queda pendiente (BGTaskScheduler).
- **Aviso al staff (N01):** si hay vencidos o por vencer, cada persona del staff recibe una alerta del canal **Retención** ("2 objetos vencidos"), una por día. Tocarla abre la pantalla de Retención (deep link `ucbencuentra://retention`).
- **Pantalla Retención** (staff): se abre desde la tarjeta **Por vencer** del Panel o desde la notificación. Lista de vencidos con **Donar / Descartar** (confirmación + nota opcional) y por vencer como aviso. El botón de la campana corre el chequeo al momento (sin esperar un día).
- **Cambia estado (H05) y audita (S05):** usa `DonateItemUseCase` / `DiscardItemUseCase` (máquina de estados + auditoría en la misma transacción) y además exige que el objeto haya vencido.
- Datos de demo: el seed trae 2 objetos vencidos (paraguas y chamarra).
- Probar el Worker sin esperar: `adb shell cmd jobscheduler run -f bo.edu.ucb.encuentra.dev <jobId>` (el id sale en `adb shell dumpsys jobscheduler`), o cambiar `scheduleDaily()` por `runOnce()` en `MainApplication`. Log: `adb logcat -s UcbRetention`.
- Tests: `RetentionUseCasesTest`, `RetentionViewModelTest`.

## Bandeja de Alertas (N04)

Pestaña **Alertas** de la barra inferior (el PDF no tiene esta pantalla: se armó con el DS). Muestra las `AppNotification` que guarda el centro de notificaciones de N01.

- **Lista** de alertas del usuario con sesión: **Nuevas** (no leídas, con fondo y punto rojo) y **Anteriores** (leídas); filtro *Todas / No leídas* con contador; tipo (Coincidencias, Reclamos, Retención), título, texto y hace cuánto llegó.
- **Badge** rojo con las no leídas en la pestaña Alertas (`BottomNavItem.badgeCount`, nuevo en el Design System; más de 9 muestra "9+").
- **Marcar como leída** (una o todas, desde el header) y **Limpiar** leídas con confirmación; las no leídas nunca se borran sin verlas.
- **Tocar una alerta** la marca como leída y abre su deep link de F05 (`ucbencuentra://match/{id}` → Detalle de match), igual que la notificación del sistema. Si no tiene deep link, solo se marca como leída.
- Solo se tocan las alertas del usuario con sesión. Al cerrar sesión se borra el estado guardado de las pestañas, para que el siguiente usuario no vea las pantallas del anterior.
- Código: `feature/alerts` (`AlertsRepository`, use cases en `AlertsUseCases.kt`, `AlertsViewModel`, `AlertsScreen`). Tests: `AlertsTest`.

## Roles ESTUDIANTE / STAFF / ADMIN (S03)

El rol decide qué ve y qué puede hacer cada quien. **Nadie se asigna staff a sí mismo.**

- **Campo `role`** de la cuenta (`users` en Room; en Firebase `users/{uid}.role`). Solo un **ADMIN** lo cambia: lo valida `ChangeUserRoleUseCase` y, para cuando exista el proyecto de Firebase (S02), las reglas en `firebase/firestore.rules` (al crear la cuenta siempre es ESTUDIANTE; el dueño no puede tocar su rol; el admin solo cambia el de otras cuentas, entre ESTUDIANTE y STAFF).
- **Reglas del dominio** (`feature/profile/domain/usecase/RoleAdminUseCases.kt`): solo ADMIN; nadie cambia su propio rol; las cuentas ADMIN no se tocan desde la app y solo se asigna ESTUDIANTE o STAFF; cada cambio queda en la **auditoría** (`ROLE_CHANGED`, p. ej. "Estudiante → Staff") en la misma transacción.
- **UI y rutas por rol** (F05): nueva ruta `NavRoute.UserRoles` con nivel de acceso **ADMIN** en `RouteGuard` (el staff vuelve a su Panel; el estudiante, a su Inicio). El botón **Roles y permisos** solo aparece en el Perfil del admin.
- **Pantalla Roles y permisos**: asignar staff por correo institucional (la persona debe haber ingresado una vez), lista de cuentas con filtros por rol y contador, **Hacer staff** / **Quitar staff** (quitar pide confirmación).
- **Cuentas de prueba**: ver la tabla de arriba (estudiante, staff, admin). El rol nuevo se aplica la próxima vez que la persona ingresa.
- Tests: `RoleAdminUseCasesTest`, `UserRolesViewModelTest` y `RouteGuardTest` (solo admin entra al panel).

## Notificaciones internas (N01)

Avisos de **coincidencia nueva** (matching) y de **cambios del reclamo** (aprobado, rechazado, bloqueado, entrega programada, entregado), como notificación del sistema.

- **expect/actual**: interfaz `LocalNotifier` (core) que cada plataforma registra en su `platformModule()`: `AndroidLocalNotifier` (`NotificationCompat`) e `IosLocalNotifier` (pendiente, no se compila desde Windows). Igual el permiso: `rememberNotificationPermission` expect/actual.
- **Permiso POST_NOTIFICATIONS** (Android 13+, en el manifest): se pide cuando entra un usuario (`LocalNotificationsEffect` en `AppNavHost`). Sin permiso no se muestra nada en el sistema, pero el aviso queda guardado para la bandeja (N04).
- **Canales** (`NotificationChannels`, como en ucbp1): **Coincidencias**, **Reclamos**, **Retención** y General; el usuario puede silenciar cada uno en Ajustes.
- **Se guardan en Room** (`notifications`): todo pasa por `NotificationCenter` (core), que usan el matching (`RoomMatchingStore`) y los reclamos (`RoomClaimNotifier`).
- **A quién se le muestra:** en la demo todos usan el mismo teléfono, así que el aviso se muestra al momento **solo si el destinatario es quien tiene la sesión abierta**. Si el staff aprueba el reclamo de Ana, a Ana le llega cuando entra (`deliverPending`, máximo 5, una sola vez: se recuerda en la DataStore hasta cuándo ya se le mostró). Entre dispositivos lo resuelve el push de N02.
- **Tocar la notificación** abre su deep link de F05 (`ucbencuentra://match/{id}` → Detalle de match); si no tiene, abre la app.
- Tests: `NotificationCenterTest` (se guarda todo y se notifica solo al usuario actual, pendientes al entrar sin repetir, leídas excluidas y máximo 5, sin sesión).

## Captura de foto (H01)

El registro de un objeto encontrado empieza ahora por las fotos: **Inventario o Dashboard → "Registrar objeto encontrado" → Captura (paso 1) → Formulario (pasos 2 y 3)**. Al registrar se vuelve a la pantalla de origen.

- **Spike: expect/actual propio** en lugar de FileKit/Peekaboo: mismo patrón que el `PhotoPicker` de L03, sin dependencias nuevas (`libs.versions.toml` congelado). `core/presentation/CameraCapture.kt` (`rememberCamera`, `CameraLauncher`, `CameraPermissionResult`); en Android usa `TakePicture` del sistema con un temporal compartido por `FileProvider` (`res/xml/file_paths.xml`); en iOS queda `isAvailable = false` (no se compila desde Windows).
- **Permiso CAMERA** (manifest, con `uses-feature camera.any` opcional): si ya está, abre la cámara; la primera vez lo pide; si el usuario lo negó, muestra "Sin acceso a la cámara" con **Permitir** (vuelve a pedirlo) o la galería; si lo negó con "No volver a preguntar", ofrece **Abrir ajustes**.
- **Pantalla "Registrar – Captura de Foto"** (título corregido de "Reportar" a "Registrar"): stepper **1. Captura · 2. Detalles · 3. Ubicación** (`RegisterStepper`), Tomar foto / Subir galería, "Fotos capturadas (N)" con miniaturas y **X para eliminar**, "+ Agregar", **mínimo 1 foto** para Continuar (máximo 6).
- **Compresión antes de guardar** (`PhotoCompression` + `compressToAppStorage`): lado mayor 1600 px, JPEG 80, girada según el EXIF, en `filesDir/found_photos` (las de los reportes en `report_photos`, también comprimidas). En el emulador una foto de 63 KB quedó en 23 KB; una de cámara real de 3-8 MB queda en ~300 KB.
- Las fotos pasan al formulario por `CapturedPhotosStore` (core, en memoria; `NavRoute.FoundForm` no lleva parámetros). El formulario las muestra, exige al menos una (`PHOTO_REQUIRED`) y el objeto se guarda con `photoUrls`. Volver atrás desde el formulario no pierde las fotos; cancelar la captura las descarta.
- Tests: `PhotoCompressionTest`, `FoundCaptureViewModelTest` y los de H03 actualizados (foto requerida, fotos guardadas, borrador limpio al registrar).

## Inventario de objetos (H07)

Pantalla del Figma "Inventario" (pestaña **Inventario** del staff), en vivo desde Room:

- **Búsqueda por texto o código**: ignora mayúsculas y tildes y busca en nombre, código, marca, color, descripción, categoría y lugar ("casio", "#CALCULAD", "bloque c"). Con varias palabras tienen que estar todas.
- **Código del objeto** (`FoundItem.code`): `#` + los primeros 8 caracteres del id, para buscar y para la etiqueta física.
- **Chips Todos / Disponible / Reclamado / Vencido**. "Disponible" = espera a su dueño y no venció.
- **Por vencer y Vencido** (`RetentionState`, `FoundItem.retentionState(now)`): no se guardan, se calculan con la fecha de retención (`retention_days` de F08) y solo para objetos disponibles. Por vencer = dentro de 7 días (igual que el Dashboard). Se resaltan con un chip naranja/rojo en la tarjeta y una franja en el detalle; en la lista van primero.
- **Detalle** (en la misma pantalla, el atrás del teléfono vuelve a la lista): fotos, datos completos (incluida la descripción privada), quién lo registró, retención, **custodia actual** e **historial de custodia** (lugar, fecha, quién y nota).
- **Editar custodia**: Oficina / Locker / Bodega + detalle + nota. Usa `MoveCustodyUseCase` de H05: solo staff, solo objetos en custodia, audita (`CUSTODY_CHANGED`) y agrega el movimiento al historial.
- "Registrar objeto encontrado" abre H03 (hasta que H01 agregue la captura de foto).
- Tests: `InventoryUseCasesTest` (retención, chips, orden, búsqueda, detalle) y `InventoryViewModelTest` (filtros, detalle, editar custodia de punta a punta, mismo lugar, navegación).

## Remote Config: parámetros y flags (F08)

Parámetros que la oficina puede cambiar en la consola de Firebase **sin publicar una versión** (mismo patrón que la feature remoteconfig de ucbp1: valores por defecto + `fetchAndActivate` + `safeCall`):

| Parámetro | Tipo | Por defecto (offline) | Para qué |
|---|---|---|---|
| `retention_days` | número | 90 | Días de custodia de un objeto nuevo (H03 → "Por vencer" de D01, D04). Fuera de 7–365 se usa 90 |
| `match_threshold` | número | 30 | Score mínimo para proponer una coincidencia (M01/M02). Se limita a 0–100 |
| `ai_suggestions_enabled` | booleano | false | Sugerencias de atributos con IA al registrar (H02, cuando exista) |
| `support_contact` | texto | sistemas@ucb.edu.bo | Correo de "Contacta a Sistemas UCB" en el login |
| `maintenance_mode` | booleano | false | Muestra "Estamos en mantenimiento" (con el contacto y **Reintentar**) en lugar de la app |

- **Fetch al abrir la app** (`App.kt`, en paralelo al seed y la sesión: no retrasa el arranque). La configuración es un `StateFlow` (`AppConfigRepository`): las pantallas reaccionan cuando llega.
- **Valores por defecto offline**: sin internet, sin `google-services.json` o si el fetch falla, la app sigue con los últimos valores guardados o los por defecto; el error vuelve como `Result` (no rompe nada). Valores fuera de rango se corrigen (`AppConfig.sanitized()`).
- **Un solo `RemoteConfigDataSource`** (core) para toda la app: Firebase `setDefaults` reemplaza el mapa completo, así que los defaults de F08 y del matching (M02) se registran juntos (`RemoteConfigKeys.DEFAULTS`) y se descarga una vez por sesión. "Reintentar" del mantenimiento fuerza una descarga nueva. `minimumFetchInterval = 0` para que cada apertura traiga los cambios.
- Tests: `RemoteConfigTest` (defaults offline = defaults de la app y del matching, valores de la consola aplicados, fetch fallido, valores fuera de rango, reintento forzado), más retención configurable en H03 y contacto de soporte en el login.

## Confirmación de entrega (V04)

Pantalla del Figma "Confirmación de Entrega" (staff: Reclamos → reclamo aprobado → **Confirmar entrega**; la lista del staff ahora también muestra los aprobados, después de los que hay que decidir).

- **Listo para entrega**: objeto, "Ref: Reclamo #N", **Reclamado por** (estudiante) y **Aprobado por** (staff), y **Fecha y hora programada** ("4 nov 2026, 10:00 - 10:30") o "Sin programar".
- **Programar entrega** (`ScheduleDeliveryUseCase`): fecha (solo desde hoy) y hora → "Guardar fecha y avisar al estudiante". Solo reclamos aprobados, solo staff, nunca en el pasado; se puede reprogramar. Queda en la auditoría (`DELIVERY_SCHEDULED`) y el estudiante recibe la notificación "Entrega programada" (hook `ClaimNotifier.onDeliveryScheduled`). Programar es opcional: el estudiante también puede pasar sin cita.
- **Verificación física obligatoria** (`PhysicalChecks`): las dos casillas del mockup (identidad con carnet universitario físico y objeto recibido conforme). Sin las dos, "Confirmar entrega" queda deshabilitado y el dominio también lo rechaza.
- **Confirmar** (`ConfirmDeliveryUseCase` → DELIVER de V02): reclamo y objeto **ENTREGADO** (con quién y cuándo), reporte "Recuperado", los demás reclamos abiertos del objeto se rechazan, **auditoría** (S05) con la verificación y **notificación** "Objeto entregado" al estudiante (N01). La pantalla pasa a "Entregado".
- Tests: `DeliveryUseCasesTest` (programar con auditoría y aviso, permisos y fechas, checklist obligatorio, entrega completa) y `DeliveryViewModelTest`.

## Panel de Verificación de Reclamos (V03)

- **Lista** (pestaña Reclamos del staff, mockup "Verificación de Reclamos"): tarjetas con miniatura (foto o ícono de la categoría), "RECLAMO #1024", objeto, "Reclamado por" y chip **"Hace 2 horas"**. La flecha **expande** un resumen (estado, sugerencia de las respuestas, intentos fallidos, % de parecido) con **Revisar reclamo**. Primero los que ya respondieron las preguntas.
- **Detalle** (no estaba en el PDF): quién reclama, estado, tiempo y % de parecido (`ScoreBadge`); **fotos** del hallazgo y del reporte; **Reporte del estudiante vs Hallazgo** fila por fila con ✔ / ✘ (el staff ve también el lugar exacto y la descripción privada que el estudiante no ve en M05); **custodia** (privado); **preguntas de control** con respuesta, esperada y sugerencia (V01). El reporte solo se muestra si es de quien reclama.
- **Aprobar / Rechazar con motivo obligatorio**: el diálogo no deja confirmar sin motivo y el dominio también lo exige (`ClaimErrors.REASON_REQUIRED`).
- **Hooks**: la auditoría usa `AuditRecorder` (hook de S05, ya en H05): "Reclamo #1024 · En verificación → Aprobado · {motivo}". Las notificaciones usan el hook nuevo **`ClaimNotifier`** (core) para N01: `RoomClaimNotifier` guarda una notificación interna (tipo Reclamos) para quien reclamó cuando su reclamo se aprueba, rechaza, bloquea por intentos o entrega (con deep link al Detalle de match). N01/N02 pueden sumarle notificación del sistema o push sin tocar los casos de uso.
- Tests: `ClaimDecisionHooksTest` (motivo obligatorio, auditoría y notificación al aprobar/rechazar, entrega que avisa al dueño y rechaza a los demás, textos), `ClaimComparisonTest` (comparación reporte vs hallazgo) y los de los ViewModels.

## Preguntas de control (V01)

"No se entrega por hacer match": quien reclama responde las preguntas que definió el staff y el staff decide.

- **H03** pide ahora, junto a cada pregunta, la **respuesta esperada (privada)**, obligatoria. Se guarda en `FoundItem.expectedAnswers` (Room v2).
- **Pantalla del estudiante** (no estaba en el PDF), dentro del Detalle de match: después de "Esto es mío — verificar" aparece "Verifica que es tuyo" con un campo por pregunta y los intentos que quedan. Después muestra en qué quedó el reclamo (en verificación, aprobado, rechazado, bloqueado o entregado).
- **Comparación asistida** (`AnswerComparator`): sin mayúsculas, tildes, signos ni palabras de relleno. Coincide si la respuesta contiene la esperada, o al revés, o si comparte al menos la mitad de sus palabras clave ("uno de la UCB" ≈ "Escudo de la UCB"). Un objeto sin respuesta esperada (registrado antes de V01) va directo al staff.
- **Intentos y bloqueo**: si alguna respuesta no coincide, el reclamo sigue PENDIENTE y se descuenta un intento, **sin decir cuál falló ni cuál era la respuesta**. Al 3er intento fallido (`Claim.MAX_ANSWER_ATTEMPTS`) el reclamo queda **bloqueado** (RECHAZADO), la coincidencia se descarta, el objeto vuelve a DISPONIBLE si nadie más lo reclama y todo se audita.
- **Respuestas privadas**: solo `ObserveClaimReviewUseCase` / `ObserveOpenClaimsUseCase` las devuelven, y solo al staff. El estudiante nunca ve las respuestas esperadas, ni siquiera las suyas después de enviarlas.
- **Decisión humana**: el detalle del reclamo para el staff (pestaña Reclamos → reclamo) muestra cada pregunta con lo que respondió el estudiante, la esperada y la sugerencia "Coincide / No coincide", más los intentos usados. Aprobar o rechazar pide confirmación y un motivo (obligatorio desde V03) que queda en la auditoría. La lista y el detalle completos están en V03 (abajo).
- Para que `matching` no dependa de `claims`, el hook de core `ClaimRequester` ahora también tiene `answerQuestions` (lo implementa `ClaimRequesterImpl`).
- Tests: `AnswerComparatorTest` (3), `ControlQuestionsTest` (7: coincide, intento fallido, bloqueo al 3er intento, preguntas incompletas, sin respuesta esperada, revisión del staff, privacidad), `ClaimDetailViewModelTest` (5), más los de H03 y M05 actualizados.

## Reclamos: flujo y estados (V02)

Estados del reclamo con su máquina de estados (`ClaimStateMachine`, igual que H05 para el objeto):

```
PENDIENTE ──responder (quien reclama, V01)──▶ EN_VERIFICACION ──aprobar (staff)──▶ APROBADO ──entregar (staff)──▶ ENTREGADO
    │                                              │
    └──────────────rechazar (staff)────────────────┴──▶ RECHAZADO
```

- **Crear** (`CreateClaimUseCase`, desde "Esto es mío — verificar" de M05), en una transacción: valida que la coincidencia sea del reporte de quien reclama y siga propuesta, y que el objeto siga en custodia; **bloquea el doble reclamo** del mismo objeto por la misma persona (además del índice único `found_item_id + claimant_id` de Room); crea el reclamo PENDIENTE con número visible (#1027…); el objeto pasa a **RECLAMADO con la máquina de H05**; el reporte pasa a "En verificación"; queda en la auditoría.
- **Varias personas pueden reclamar el mismo objeto** (decisión): si alguien reclamó primero, el dueño real no queda bloqueado; el objeto ya está RECLAMADO y el staff decide. Solo un reclamo por objeto puede quedar aprobado.
- **Transiciones** (`ChangeClaimStatusUseCase` + `SubmitClaimAnswersUseCase`, `ApproveClaimUseCase`, `RejectClaimUseCase`, `DeliverClaimUseCase`), cada una auditada:

| Transición | Quién | Coincidencia | Reporte del dueño | Objeto (H05) |
|---|---|---|---|---|
| Responder preguntas | quien reclama | — | — | — |
| Aprobar | staff | CONFIRMADO | Match confirmado | sigue RECLAMADO |
| Rechazar | staff | DESCARTADO | vuelve a Buscando si no tiene otro reclamo abierto | vuelve a DISPONIBLE si nadie más lo reclama |
| Entregar | staff | — | Recuperado | ENTREGADO; los demás reclamos abiertos se rechazan |

- Un reclamo solo cambia la coincidencia y el reporte si el reporte es de quien reclama (protege ante datos mal cargados).
- Las pantallas que usan estas transiciones son de otras tarjetas: responder preguntas (V01), panel del staff (V03) y entrega (V04).
- Tests: `ClaimStateMachineTest` (4) y `ClaimUseCasesTest` (9, con el seed: crear, doble reclamo, objeto ya reclamado por otro, permisos, flujo completo hasta la entrega, rechazo, entrega con otros reclamos abiertos).

## Estados y custodia del objeto (H05)

Máquina de estados en `core/domain/model/ItemStateMachine.kt`:

```
DISPONIBLE ──reclamar──▶ RECLAMADO ──entregar──▶ ENTREGADO
    ▲                       │
    └────────liberar────────┘   (reclamo rechazado, V01)
DISPONIBLE ──descartar──▶ DESCARTADO   (retención vencida, D04)
DISPONIBLE ──donar──────▶ DONADO       (retención vencida, D04)
```

- ENTREGADO, DESCARTADO y DONADO son finales. Cualquier otra transición lanza `InvalidTransitionException` ("No se puede descartar un objeto en estado \"Reclamado\"").
- Un use case por transición en `core/domain/usecase/item`: `ClaimItemUseCase`, `ReleaseItemUseCase`, `DeliverItemUseCase`, `DiscardItemUseCase`, `DonateItemUseCase` (todos sobre `ChangeItemStatusUseCase`). Reclamar lo puede hacer el estudiante; el resto, solo staff.
- Custodia: `MoveCustodyUseCase` (oficina, locker, bodega + detalle) agrega un `CustodyEvent` al historial y actualiza el lugar actual; solo para objetos DISPONIBLE o RECLAMADO. `ObserveCustodyHistoryUseCase` devuelve el historial (más reciente primero).
- Hook de auditoría para S05: `AuditRecorder` (hoy `RoomAuditRecorder`, tabla append-only). Cada cambio de estado o custodia se guarda junto con su auditoría en una sola transacción (`TransactionRunner` → `withWriteTransaction` de Room).
- Tests: `ItemStateMachineTest` (todas las combinaciones estado × transición), `ItemLifecycleUseCasesTest`.

## Registrar objeto encontrado (H03)

- Pantalla del mockup "Registrar - Formulario de Objeto" para el staff (por ahora se abre desde **Inventario → Registrar objeto encontrado**; H01 la abrirá después de la foto).
- **Datos detectados** (categoría/subcategoría y color) editables tocando cada fila. En R3 se eligen a mano (chip "Ingreso manual"); con H02 la IA los precarga y el chip pasa a "Sugerido por IA".
- Nombre (obligatorio), marca (opcional), características, **ubicación del hallazgo**, **ubicación de custodia actual (obligatoria)** + detalle opcional, **fecha y hora** (arrancan en "ahora", no pueden ser futuras) y **1-3 preguntas de control** para el dueño (las usa V01).
- `RegisterFoundItemUseCase` valida (`ValidateFoundItemUseCase`) y guarda en Room con estado **DISPONIBLE**, retención de 90 días, sede y staff de la sesión. `FoundItemRepositoryImpl` escribe en una sola transacción el objeto, su primer evento de custodia y el registro de auditoría `ITEM_REGISTERED`.
- Los errores se muestran al intentar registrar (formulario largo: el botón siempre indica qué falta).
- Tests: `ValidateFoundItemUseCaseTest`, `RegisterFoundItemUseCaseTest`, `FoundFormViewModelTest` (reloj fijo inyectado: `Clock` y `TimeZone` vienen de `coreModule`).

## Wizard de reporte (L02-L04)

- Un solo `ReportWizardViewModel` para los 4 pasos con el borrador (`ReportDraftState` + `ReportDraft`); cancelar lo descarta (F05).
- **Paso 1 · Categoría** (Figma "Reportar - Categoría"): grilla de 6 categorías y, al elegir una, sus subcategorías en chips (obligatoria: la confirmación muestra "Electrónica / Laptops").
- **Paso 2 · Atributos** (Figma "Reportar - Atributos"): ¿qué es? (nombre, obligatorio), color principal (obligatorio; "+" muestra 13 colores), marca (opcional), características distintivas (opcional).
- Validación por paso en `ValidateReportStepUseCase`: **Siguiente** queda deshabilitado hasta que el paso es válido. La flecha atrás vuelve al paso anterior sin perder datos (en el paso 1 cancela).
- **Paso 3 · Dónde y cuándo** (Figma "Reportar - Ubicación y Foto", con las correcciones de L03):
  - Zona del campus (obligatoria) + detalle aula/piso (opcional).
  - **Rango** desde/hasta en **dd/mm/aaaa** (no una sola fecha mm/dd/yyyy) con calendario que no deja elegir días futuros; máximo 30 días. Si "Desde" pasa a "Hasta", "Hasta" se mueve con él.
  - **Franja horaria** obligatoria: Mañana, Tarde, Noche o No sé. `ValidateReportStepUseCase.lostRange()` convierte rango + franja en `lostFrom`/`lostTo` (lo usa L04).
  - **Foto de referencia opcional** desde la galería con el Photo Picker del sistema (`core/presentation/PhotoPicker`): **no pide permisos** de almacenamiento; la foto se copia a `filesDir/report_photos`. En iOS el botón se oculta (pendiente). La cámara llega con H01.
  - **Contacto**: correo prellenado desde el perfil (no editable) + teléfono/WhatsApp opcional (Bolivia, 8 dígitos, `+591` opcional).
- **Paso 4 · Confirmación** (Figma "Reportar - Confirmación"): resumen con **Editar** por sección (Detalles → paso 1, Atributos → paso 2, Cuándo y dónde / Contacto → paso 3). Editando desde el resumen, el botón dice "Volver al resumen" y regresa directo a la confirmación si todo sigue válido.
- **Enviar reporte**: `SubmitLostReportUseCase` revisa los pasos 1-3 (`upTo`), guarda el `LostReport` en Room con estado **BUSCANDO** (sede y dueño de la sesión, rango + franja → `lostFrom`/`lostTo`) y llama al hook `MatchingTrigger` (M01). Si el matching falla, el reporte igual queda guardado. Firestore llega con L06.
- **Pantalla de éxito** (no existe en el PDF; hecha con el DS): "¡Reporte enviado!", resumen, "te avisaremos si hay coincidencias", **Ver mis reportes** (reemplaza al wizard en el back stack) y **Volver al inicio**.
- `MatchingTrigger` (`core/domain/repository`) hoy es `PendingMatchingTrigger` (no hace nada) en `matchingModule`; M01 cambia solo esa implementación.
- Tests: `ValidateReportStepUseCaseTest` (9), `ReportWizardViewModelTest` (11), `SubmitLostReportUseCaseTest` (4). Reloj fijo inyectado (`Clock`/`TimeZone` de `coreModule`).

## Navegación (F05)

- Rutas `@Serializable` en `navigation/NavRoute.kt`; todas pasan por `RouteGuard`: sin sesión → Login, rol incorrecto → home de su rol.
  Si agregas una ruta, `RouteGuard` no compila hasta que digas qué rol puede entrar.
- Barra inferior por rol: pestañas en `navigation/RoleTabs.kt`, dibujadas con la `BottomNavBar` del Design System en `MainScaffold.kt` (estudiante con FAB central "+" para Reportar; staff con 5 pestañas).
- Wizard de reporte: el borrador vive en `ReportWizardViewModel`; *Cancelar* saca el wizard del back stack y lo descarta.
- Deep link para notificaciones: `DeepLinks.match(id)` → `ucbencuentra://match/{id}` abre `MatchDetail`. Probarlo:
  ```bash
  adb shell am start -a android.intent.action.VIEW -d "ucbencuentra://match/m42" bo.edu.ucb.encuentra.dev
  ```
  La sesión todavía vive en memoria: si la app estaba cerrada, el link lleva a Login (S01 la hará persistente).

## Base de datos (Room 3, F06)

`core/data/local/AppDatabase.kt` (versión **2**), dueño único: **Integrante A**. Se crea por plataforma (`Database.android.kt` / `Database.ios.kt`) y Koin la entrega con `platformModule()`.

| Tabla | Entidad | Modelo de dominio | Notas |
|---|---|---|---|
| `users` | `UserEntity` | `UserModel` (rol, sede, carrera) | email único |
| `lost_reports` | `LostReportEntity` | `LostReport` | estado `ReportStatus` |
| `found_items` | `FoundItemEntity` | `FoundItem` | estado `ItemStatus`, custodia, preguntas de control, `retention_until` |
| `custody_events` | `CustodyEventEntity` | `CustodyEvent` | historial, solo se agrega |
| `matches` | `MatchEntity` | `Match` | score 0–100, único por (reporte, objeto) |
| `claims` | `ClaimEntity` | `Claim` | número único (#1024); único por (objeto, reclamante) → bloquea doble reclamo |
| `audit_logs` | `AuditLogEntity` | `AuditLog` | **append-only**: el DAO no tiene update ni delete |
| `notifications` | `AppNotificationEntity` | `AppNotification` | deep link al tocarla |

- **Dominio** (`core/domain`): enums `Campus`, `CampusZone`, `Category`/`Subcategory`, `ItemStatus`, `ReportStatus`, `ClaimStatus`, `MatchStatus`, `CustodyPlace`, `AuditAction`, `NotificationType`; VOs `Email` (@ucb.edu.bo), `Password`, `ItemId`.
- **Convenciones**: ids de texto (los mismos en Firestore, L06) · fechas en epoch millis en Room y `kotlin.time.Instant` en dominio · enums guardados por nombre · listas como JSON (`ListConverters`, kotlinx.serialization) · sin foreign keys (con sincronización los datos pueden llegar en cualquier orden).
- **Mappers** entity ↔ dominio en `core/data/local/mapper/EntityMappers.kt`. Los repositorios de cada feature usan los DAOs y estos mappers; ningún ViewModel toca un DAO.
- **Seed**: `SeedData` (datos 2026 del mockup) se carga una vez al abrir la app si la base está vacía. Para recargarlo: desinstalar la app o *Ajustes → Apps → UCB Encuentra (dev) → Borrar datos*.
- **room3** cambió nombres: los conversores son `@ColumnTypeConverter` / `@ColumnTypeConverters` (no `@TypeConverter`).

### Agregar consultas o tablas

- **Nueva consulta**: agrégala al DAO existente en tu PR (no cambia el esquema).
- **Nueva tabla o columna**: avisa al Integrante A; cambia el esquema y necesita migración.

### Estrategia de migraciones

Room exporta el esquema de cada versión en `shared/schemas/bo.edu.ucb.encuentra.core.data.local.AppDatabase/<versión>.json` al compilar. **Esos JSON se commitean**: sirven para las migraciones automáticas y para revisar el cambio en el PR.

1. Cambia la entidad y sube `version` en `@Database` (1 → 2).
2. **Cambio simple** (tabla nueva, columna nueva con valor por defecto): agrega `autoMigrations = [AutoMigration(from = 1, to = 2)]` en `@Database`.
3. **Cambio complejo** (renombrar o borrar columna, cambiar tipo): `AutoMigration` con una spec (`@RenameColumn`, `@DeleteColumn`…) o una `Migration(1, 2)` con SQL, registrada en `getRoomDatabase()` con `.addMigrations(...)`.
4. Compila: se genera `2.json`. Commitea el JSON junto con el cambio.
5. **Nunca** `fallbackToDestructiveMigration()` en `prod`: borraría los reportes del usuario. En desarrollo, si la base local quedó inconsistente, desinstala la app.

| Versión | Cambio | Migración |
|---|---|---|
| 1 | Esquema inicial (F06) | — |
| 2 | `found_items.expected_answers` (respuestas esperadas, `'[]'` por defecto) y `claims.failed_attempts` (`0`) para V01 | `AutoMigration(1, 2)`, probada en el emulador sobre una base v1 con datos |

## Integración continua (F10)

`.github/workflows/ci.yml` corre en cada PR hacia `develop`/`main`/`qa` y en cada push a `develop`/`main`:

| Job | Qué hace |
|---|---|
| Build + tests + detekt | Compila `devDebug` y `prodDebug`, corre `:shared:testAndroidHostTest` y detekt (solo reporta, no bloquea). Sube los reportes como artefacto. |
| Reglas de Firestore | Levanta el emulador de Firestore y corre `firebase/rules-test`. |

No necesita secretos: sin `google-services.json` ni `local.properties` la app compila igual (Firebase, Maps y Sentry quedan apagados).

## Pruebas de UI (Compose, Q01)

Tests de interfaz con `createComposeRule` que corren en el emulador o en un teléfono. Cada pantalla recibe su ViewModel armado con los mismos fakes de los tests de unidad (`commonTest`), así no dependen de Firebase ni de la red.

```bash
# con el emulador encendido
./gradlew :shared:connectedAndroidDeviceTest
```

| Test (`shared/src/androidDeviceTest/.../ui`) | Qué prueba |
|---|---|
| `LoginScreenUiTest` (4) | pantalla de ingreso; correo que no es @ucb.edu.bo muestra el error; cuenta demo + contraseña entra al inicio y guarda la sesión; textos en inglés |
| `HomeScreenUiTest` (4) | saludo y actividad del estudiante; la actividad se actualiza en vivo; "Reportar objeto" abre el wizard; textos del dominio traducidos al inglés |
| `ReportWizardUiTest` (2) | empieza en "Paso 1 de 4" con Siguiente deshabilitado; Cancelar sale del wizard |
| `HolidaysUiTest` (3) | tarjeta de feriados (Ktor REST): lista, nombre en inglés, error sin conexión con Reintentar |
| `BottomNavBarUiTest` (1) | barra del Design System: pestañas, badge y navegación |
| `MatchDetailUiTest` (1) | detalle de coincidencia: puntaje y botones "Esto es mío — verificar" / "No es lo mío" |
| `StaffScreensUiTest` (4) | **staff**: Panel (contadores, últimos reclamos, registrar objeto); Verificación de reclamos (lista y resumen); Entrega (no se confirma sin la verificación física; aviso de feriado de la API REST) |

El mismo comando también corre en el dispositivo todos los tests de `commonTest`: **401 tests (19 de UI), 0 fallas**. Los tests de unidad en la JVM siguen siendo `./gradlew :shared:testAndroidHostTest`.

## Conectividad REST con Ktor: feriados (Nager.Date)

Objetos Perdidos no atiende en los feriados nacionales. La app los consulta en la API REST pública **Nager.Date** (sin clave):

```
GET https://date.nager.at/api/v3/PublicHolidays/2026/BO
```

| Capa | Clase | Qué hace |
|---|---|---|
| data · dto | `HolidayDto` (`@Serializable`) | JSON de la API (`date`, `localName`, `name`, `global`) |
| data · mapper | `HolidayDto.toDomain()` | DTO → `Holiday` |
| data · datasource | `HolidayRemoteDataSource` | interfaz del origen remoto |
| data · service | `NagerDateApiService` | `HttpClient` de Ktor + `ContentNegotiation` (JSON), `expectSuccess` |
| data · repository | `HolidayRepositoryImpl` | solo feriados nacionales, caché por año, `Result` |
| domain | `Holiday`, `HolidayRepository`, `GetUpcomingHolidaysUseCase`, `FindHolidayUseCase` | próximos feriados (cruza al año siguiente) y "¿ese día es feriado?" |
| presentation | `HolidaysViewModel` + `UpcomingHolidaysCard` | tarjeta "Días sin atención" en *Cómo funciona*; aviso en la entrega |
| di | `holidaysModule` (Koin) | `single<HolidayRemoteDataSource> { NagerDateApiService() }` … |

- **Dónde se ve:** *Cómo funciona* (estudiante) muestra los próximos feriados; en *Confirmación de entrega* (staff), si se elige un feriado aparece "El 25 de diciembre de 2026 es feriado (Navidad): Objetos Perdidos está cerrado".
- El nombre sale en el idioma de la app (la API trae español e inglés).
- Sin conexión: la tarjeta muestra el error con *Reintentar* y la entrega no se bloquea.
- Tests: `HolidaysTest` (con `MockEngine` de Ktor: URL llamada, JSON con campos extra, filtro de nacionales, caché, sin conexión, cruce de año, ViewModel) y el aviso en `DeliveryViewModelTest`.
- Ktor también se usa en el matching semántico opcional (`KtorSemanticSimilarity`, M03) cuando Remote Config trae la URL del proxy.

## Reglas de arquitectura (Clean Architecture)

Cada feature (`shared/.../feature/<x>/`) tiene sus **3 capas** más su módulo de Koin:

```
presentation  ──▶  domain  ◀──  data          di/ y App.kt arman todo (pueden ver todas las capas)
(screen, ViewModel)   (modelos, casos de uso,     (Room, Firestore, DataStore,
                       interfaces de repositorio)   implementaciones de repositorio)
```

| Regla | Qué se revisa |
|---|---|
| Toda feature tiene `data/`, `domain/` y `presentation/` con código | ninguna capa vacía |
| `domain` no depende de nada más | sin imports de `data`, `presentation`, `di`, Android, Compose, Koin, Ktor ni Firebase |
| `data` no conoce la UI | sin imports de `presentation` ni Compose |
| `presentation` no conoce los datos | habla con casos de uso del dominio, nunca con `data` |
| Los ViewModels están en `presentation` | — |

`LayeredArchitectureTest` (androidHostTest) revisa estas reglas en cada build: si alguien rompe una, el test dice el archivo y el import. Las piezas compartidas (sesión, Room, sincronización) viven en `core/` con las mismas capas.

## Tests y calidad

```bash
./gradlew :shared:testAndroidHostTest   # tests de commonTest + androidHostTest
./gradlew :shared:detekt                # análisis estático (reporte en shared/build/reports/detekt)
```

## Design System

Es un proyecto aparte: [UcbEncuentraDesignSystem](https://github.com/MaiteAraucoPorrez/UcbEncuentraDesignSystem) (clónalo al lado de esta carpeta como `design-system`). Se publica en `ds-repo/` de este repo y la app lo usa como `edu.ucb.ds:shared:1.0.0-SNAPSHOT`, así nadie necesita `publishToMavenLocal`.

Valores tomados del [Figma](https://www.figma.com/design/A9UfzePVdhqPurX4X7luU7/Sin-t%C3%ADtulo) (fuente: **Open Sans**):

```kotlin
UcbEncuentraTheme.colors.primary          // primary, secondary, tertiary, background, surface, surfaceContainer,
                                          // surfaceVariant, onSurface, onSurfaceVariant, outline, outlineVariant, error…
UcbEncuentraTheme.colors.scoreColor(92)   // success >= 80, warning 50-79, neutral < 50
UcbEncuentraTheme.typography.heading      // heading, title, bodyLarge, body, label, overline
UcbEncuentraTheme.spacing.screenPadding   // small 4 · medium 8 · itemGap 12 · large 16 · screenPadding 20
UcbEncuentraTheme.shapes.extraLarge       // small 8 · medium 12 · large 16 · extraLarge 24 · pill
UcbEncuentraTheme(darkTheme = isDark) { … }
```

Demo: Perfil → Menú de desarrollo → *Design System* (tokens, componentes F03 y componentes de dominio F04: CurvedHeader, BottomNavBar, ScoreBadge, StatusChip, CategoryTile, StatCard, ItemCard y estados). Para cambiar el DS ver `ds-repo/README.md`.
En Windows las rutas de `ds-repo/` son largas: `git config --global core.longpaths true`.

## Estructura

```
shared/src/commonMain/kotlin/bo/edu/ucb/encuentra/
├── App.kt
├── core/            # código común (config, data, presentation)
├── di/              # KoinInit + SharedModules (registra el módulo de cada feature)
├── navigation/      # NavRoute (@Serializable) + AppNavHost
├── core/data/local/ # AppDatabase, entidades, DAOs, mappers y seed (F06)
└── feature/<x>/     # data / domain / presentation/{screen,viewmodel} / di
ds-repo/             # Design System publicado (no editar a mano)
shared/schemas/      # esquemas de Room por versión (generados, se commitean)
```

Dependencias disponibles (todas en `gradle/libs.versions.toml`): Navigation Compose, kotlinx.serialization, Ktor, Coil 3, Room 3 + KSP, Firebase GitLive (Auth, Firestore, Storage, Messaging, Remote Config), WorkManager (Android), Wire/gRPC (los `.proto` van en `shared/src/commonMain/proto`) y detekt.

## Cómo contribuir

Ramas, commits, dueños por carpeta y Definition of Done: ver [CONTRIBUTING.md](CONTRIBUTING.md).

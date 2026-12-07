# Verificacion final de pruebas - UCB Encuentra

## Alcance

No se modifica el codigo de produccion ni las versiones de Gradle, Kotlin o AGP.
`testAndroidHostTest` ejecuta commonTest y androidHostTest. `connectedAndroidDeviceTest`
corre pruebas instrumentadas y tambien commonTest. No sumar ambos resultados como si
fueran pruebas distintas. El target iOS requiere su propio entorno compatible.

## Ejecucion local (PowerShell, desde la raiz del repositorio)

Requisitos: JDK y SDK configurados para el proyecto, Python 3.10 o superior para el
resumen (no para Gradle), y emulador o dispositivo para las pruebas instrumentadas.

```powershell
py -3 --version
py -3 -B -m unittest discover -s tools -p test_test_report.py
```

Si no esta disponible el lanzador `py`, usar `python` con Python 3.10 o superior.
Antes de la corrida completa, eliminar exclusivamente los resultados XML anteriores
para no presentar evidencias antiguas si Gradle falla antes de ejecutar los tests:

```powershell
$results = @(
    'shared/build/test-results/testAndroidHostTest',
    'shared/build/outputs/androidTest-results/connected',
    'shared/build/reports/test-evidence'
)
foreach ($path in $results) {
    if (Test-Path $path) { Remove-Item -LiteralPath $path -Recurse -Force }
}
.\gradlew.bat :shared:testAndroidHostTest --rerun-tasks
```

Revisar `BUILD SUCCESSFUL` y el codigo de salida de Gradle. Incluso si falla, se puede
resumir el XML disponible para diagnosticar, pero no declarar una corrida exitosa.

```powershell
py -3 -B tools/test_report.py --suite unit
```

Para UI, iniciar un emulador o conectar un dispositivo y ejecutar sin filtro de clase:

```powershell
adb devices
.\gradlew.bat :shared:connectedAndroidDeviceTest --rerun-tasks
py -3 -B tools/test_report.py --suite all
```

`--suite all` requiere XML de las dos ejecuciones. Si solo se ejecuto Android Device,
utilizar `--suite device`. Si Gradle usa otra ruta de resultados, localizarla con:

```powershell
Get-ChildItem shared/build -Recurse -Filter 'TEST-*.xml' | Select-Object FullName
```

Usar `--unit-dir` o `--device-dir` con la carpeta correspondiente a la corrida nueva,
sin incluir otras ejecuciones. No se debe interpretar un resumen filtrado como una
corrida completa. Una corrida con varios dispositivos contabiliza cada ejecucion.

## Resultados y otras verificaciones

```powershell
Get-Content shared/build/reports/test-evidence/summary.md
.\gradlew.bat :shared:detekt
.\gradlew.bat :androidApp:assembleDevDebug :androidApp:assembleProdDebug
```

- El resumen distingue aprobadas, fallos de asercion, errores y omisiones.
- El generador devuelve 1 ante fallos, errores, XML faltantes/invalidos, cero casos o
  todos omitidos. Las omisiones parciales se muestran y deben justificarse.
- Gradle sigue siendo la fuente del estado de compilacion y de la ejecucion completa.
- El resumen no mide cobertura de lineas ni ramas; no equivale a JaCoCo/Kover.
- Los archivos se generan dentro de `shared/build/`, ignorado por Git.
- Para ver reportes HTML: `Get-ChildItem shared/build/reports -Recurse -Filter index.html`.
  Abrir el reporte de la tarea correspondiente; no usar reportes de corridas antiguas.

## Integracion continua

El workflow existente compila dev/prod, corre pruebas unitarias y analiza con Detekt
(este ultimo solo informa). Tambien conserva el job de reglas de Firestore.
Se agregan las pruebas del generador, el resumen de Android Host en GitHub Actions y
los XML unitarios al artefacto `reportes`. No se incorpora un emulador Android al CI;
las pruebas instrumentadas se ejecutan localmente. La etapa de resumen no sustituye
el resultado de Gradle ni convierte un fallo de compilacion en exito.

Para la defensa: guardar el resumen, los reportes HTML/XML de la corrida completa,
el estado de Gradle y el commit probado (`git rev-parse --short HEAD`). Revisar que los
reportes no expongan datos sensibles antes de compartirlos. No afirmar un porcentaje
de cobertura ni un numero de pruebas aprobadas sin evidencia de la corrida.

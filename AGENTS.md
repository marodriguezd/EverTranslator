# AGENTS.md — EverTranslator

Traductor de pantalla Android (Kotlin): burbuja overlay + MediaProjection + OCR on-device (ML Kit / Tesseract) + traducción. Fork GPL-3.0 de FireMaples/EverTranslator; la atribución vive en `NOTICE.md` y en la pantalla «Acerca de · Licencias» de la propia app (`floatings/licenses/`), que lee sus textos de `assets/licenses/`.

Toda regla mecanizable vive como mecanismo y este manual solo la referencia. Lo no mecanizable va marcado «solo disciplina». Si el manual y el código discrepan, manda el código y el manual se corrige en la misma tarea.

## El Gauntlet — tras cada tarea, en este orden

```bash
./gauntlet.sh
```

1. **Formato** — `:main:ktlintCheck` (ktlint CLI 1.8.0 como tarea JavaExec en `main/build.gradle`; estilo en `main/.editorconfig`). Lo preexistente vive en `main/ktlint-baseline.xml`; toda violación nueva falla. Regenerar la baseline (borrar el fichero y correr `:main:ktlintGenerateBaseline`) solo al adoptar una versión nueva, nunca para tapar una violación propia.
2. **Análisis** — `:main:lintDevDebug` con `warningsAsErrors`: lo preexistente vive en `main/lint-baseline.xml`; todo aviso nuevo falla.
3. **Tests unitarios** — `:main:testDevDebugUnitTest`, suite al 100% en verde.
4. **Guardarraíles** — `GuardrailsTest` (también corre dentro de la suite; el paso 4 lo aísla para que el fallo se vea).

CI (`.github/workflows/ci.yml`) ejecuta el mismo `./gauntlet.sh` en cada PR y push a `master`; si una puerta falla, no hay build.

El guantelete deja un `gauntlet.log` con marcas de tiempo por fase (inicio y fin de cada puerta) en el worktree, y CI lo sube como artefacto en cada corrida, pase o falle: un proceso largo nunca es una caja negra — vivo si el log se mueve, colgado si su última marca se para (estándar de flota, 24 dic 2026). El comando único, el orden y el veredicto no cambian: es solo visibilidad.

## Reglas con mecanismo (guardarraíles en `main/src/test/java/com/marodriguezd/evertranslator/guardrails/GuardrailsTest.kt`)

- **Identidad estándar:** `applicationId` y namespace `com.marodriguezd.evertranslator` (dev: `…_debug`); paquetes Kotlin bajo ese prefijo. → guardarraíl «identity is the maintainer standard» y «no source file uses the upstream package».
- **Sin anuncios ni telemetría:** nada de AdMob, Firebase (Analytics, Crashlytics, Performance, Remote Config) ni SDKs equivalentes; eventos y trazas solo locales (`log/EventLog.kt`, `log/PerformanceTracer.kt`), configuración empaquetada (`config/AppConfig.kt`). → guardarraíl «no ads or firebase anywhere in the build».
- **Releases siempre en pre-release:** `release.yml` publica con `prerelease: true`; ninguna pasa a Latest sin la prueba y el visto bueno de Miguel. → guardarraíl «releases are always pre-release».
- **La CI corre el Gauntlet** y el Gauntlet conserva su orden. → guardarraíles «ci runs the gauntlet» y «gauntlet steps stay in order».
- **Versión documentada:** `NOTICE.md` nombra la `versionName` vigente de `main/build.gradle`. → guardarraíl «notice documents the current version».
- **Idiomas de la UI, conjunto cerrado:** exactamente ES, EN (por defecto), DE, FR, IT y ZH simplificado (`values-zh-rCN`), con paridad total de claves y de especificadores de formato en `strings.xml` + `strings_guide.xml`; ninguna locale fuera del conjunto. Las listas `lang_*_name.xml` son nombres de idiomas destino de OCR/traducción, no UI: quedan en inglés por defecto. Los arrays `lang_*` de código y nombre se recorren por índice: sus tamaños deben coincidir en la locale por defecto y en toda locale que redefina el array de nombres (los ítems desactivados en upstream van comentados en el XML y no cuentan). → guardarraíles «ui locales are exactly the closed standard set», «every ui locale has full key parity with the default» y «lang code and name arrays stay aligned in every locale».
- Si un cambio altera un hecho fijado por un guardarraíl, el guardarraíl se actualiza en la misma tarea y el motivo va en el commit. → solo disciplina.

## Set de skills del proyecto

El set vendored en `skills/` es parte del proyecto, no un extra externo (procedencia y revisiones fijadas: `skills/PROVENANCE.md`). Se aplica como práctica permanente:

- **Kotlin, diseño de APIs:** `kotlin-api-design` al diseñar o revisar funciones, tipos de dominio, clases de valor y fronteras con la plataforma (proveedores de traducción, registro de traductores, repositorios).
- **Kotlin, concurrencia:** `kotlin-concurrency-and-flow` al tocar corrutinas, ámbitos y su propiedad, `StateFlow`/`SharedFlow`, canales y eventos de un solo uso (pipeline de captura, `FloatingStateManager`, view models).
- **Kotlin, flujo de control:** `kotlin-control-flow` al escribir o revisar ramificaciones, `when`, tipos sellados, nulos y salidas tempranas.
- **Cada cambio:** `simplify-changes`, el playbook de la regla de la casa — las menos líneas, sin comentarios innecesarios, sin relleno.

Ninguna skill vendored se edita en su sitio: se actualiza re-vendorizando desde upstream y subiendo la revisión en `skills/PROVENANCE.md`; las adaptaciones locales viven en este AGENTS.md o en una skill propia con otro nombre. Una revisión de aplicación del set sobre el proyecto completo es una etapa permanente del proceso: corre sobre el resultado combinado de una pasada y sus hallazgos se convierten en piezas nuevas con su rama y su PR, nunca en parches en caliente.

## Previews: renders dorados de todas las pantallas

El estándar de la casa (prototipos = renders reales del código, nunca imágenes generadas) se cumple en este proyecto Views/XML con **Roborazzi 1.84.0 + Robolectric 4.18.1** (solo test; nada entra en el APK): `main/src/test/java/com/marodriguezd/evertranslator/previews/AppScreensScreenshotTest.kt` renderiza **las 20 pantallas** (los 20 layouts de `res/layout`; la de ajustes ejecuta la `SettingActivity` real, cuyo fragmento aloja la pantalla de preferencias) en modo noche, locale por defecto y tamaño/densidad Pixel 5, y las imágenes doradas viven en `main/src/test/snapshots`. La puerta 3 del Gauntlet las **verifica** en cada corrida (propiedades `roborazzi.test.verify`/`roborazzi.output.dir` fijadas en `main/build.gradle`); tras un cambio visual intencionado se re-graban con `./gradlew :main:recordRoborazziDevDebug` y el diff se revisa como cualquier cambio. Toda pantalla nueva entra en el catálogo en el mismo cambio que la crea. → solo disciplina.

Decisiones fijadas de la pieza (21 dic 2026):

- **Roborazzi y no Paparazzi**: el plugin de Paparazzi 1.3.5 exige AGP 8.4.2/Gradle 8.6 contra el toolchain fijado del proyecto al adoptarlo (AGP 8.1.3/Gradle 8.3); el de Roborazzi es agnóstico de AGP. El plugin oficial de screenshot tests de AGP exige AGP 8.2+.
- **SDK de render 35** (distinto del compileSdk 37.2): el android-all de la API 34 de Robolectric es internamente inconsistente (su `VirtualDeviceManager` referencia una clase que el propio build no trae y toda Activity muere al crearse); 35 es además el framework del dispositivo del mantenedor.
- **Dos sustituciones de hoja al inflar**, solo en el test y documentadas en su KDoc: `GifImageView` → `ImageView` (su librería nativa no carga en JVM; se pierde la animación, no el resto de la pantalla) y `WebView` → `View` (Robolectric no tiene superficie de render para él).
- **Jetifier desactivado** en `gradle.properties`: la app es AndroidX completa y el Jetifier no parsea los class files actuales de las dependencias de test (BouncyCastle de Robolectric).
- En local, Robolectric necesita sus android-all sembrados en `~/.m2` (su descargador no atraviesa el proxy de esta máquina); en CI descarga normal. → entorno, no proyecto.

## Sistema visual de la casa (finura visual, 23 dic 2026)

La app no usa Compose: el sistema visual vive en recursos y temas, y es el de la flota (Verdigrís de Mountain) sobre Material Components 1.14 (la retención en 1.11 de la decisión D1 de finura quedó levantada por la decisión 2 de la oleada 4, que lo subió en su paso 5f con los dorados verificados sin cambios).

- **Color:** los roles M3 de los `colors.xml` (claro y noche) de la pasada Verdigrís; los alias legados (`background`, `foreground`, `foregroundSecond`) apuntan a roles, nunca a hex nuevos sueltos. El neón de upstream está retirado: la selección de pantalla y las cajas de OCR pintan con los roles (primario/secundario/terciario con los alphas de siempre).
- **Forma:** tokens `ShapeAppearance.EverTranslator.*` (Card 20dp, Button 16dp, Tile 10dp) sobre los componentes nativos. Regla de la cápsula: un clicable no lleva radio ≥ mitad de su altura salvo elemento visual único. Los `<shape>` con esquinas dibujados a mano están prohibidos para clicables → guardarraíl «clickable corners come from shape appearances, not hand-drawn shapes»; la única excepción viva es `bg_web_view.xml`, marco de contenedor (no clicable) con el radio Tile y el rol outline.
- **Componentes:** todo botón es un MaterialButton nativo (variantes de la casa en `styles.xml`: `Widget.EverTranslator.Button.*`); indicadores `CircularProgressIndicator`/`LinearProgressIndicator`; interruptores `SwitchPreferenceCompat`; el selector de idioma/proveedor es un botón con caret, no un spinner fingido.
- **Cristal:** `FloatingView.applyGlass()` — blur real de ventana (API 31+) + tinte `glass_panel` en la barra flotante y el panel de resultado; por debajo de 31, opaco. Tinte sin blur = defecto. → solo disciplina (la verificación es en dispositivo).
- **Tipografía:** Inter (cuerpo; familia base del tema) y Syne (titulares reales: `TextAppearance.EverTranslator.Headline`), TTF completos empaquetados (instancias estáticas de las fuentes variables de google/fonts), licencias OFL 1.1 en `assets/licenses/`.

## Flujo y releases

- Todo cambio entra por rama y PR; subir la rama y abrir la PR no requiere permiso. **Fusionar y borrar la rama se acuerda con Miguel en cada caso**, aunque la CI esté en verde. → solo disciplina.
- Builds y releases solo por GitHub Actions: `ci.yml` compila; `release.yml` (tags `v*` o `workflow_dispatch`, con `tag_name: ${{ inputs.tag_name || github.ref_name }}`) firma y adjunta los APK. La firma persistente sale de los secretos `KEYSTORE_*`; nunca se publica una release firmada con la clave debug como si fuera la buena. → solo disciplina.
- Dependencias y toolchain en la última versión completamente estable (hoy: AGP 9.5.3, Kotlin 2.5.0, Gradle 9.9.4, JDK 21). → solo disciplina.
- En esta máquina no se compila a pelo con `./gradlew`: se usa el wrapper local documentado en las notas del mantenedor; en CI manda `./gauntlet.sh` tal cual. → solo disciplina.

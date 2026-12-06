# Auditoría estructural — Artemis TV

**Proyecto:** `artemis_android_tv`  
**Fecha:** 2026-11-29  
**Alcance:** estructura, build, calidad, ciclo de vida, seguridad, rendimiento, UX de TV, pruebas y release.  
**Método:** lectura del árbol completo, build real, ejecución de tests, lint, inspección del APK y del historial Git.  
**Cambios realizados:** ninguno en código durante la auditoría inicial; solo este informe.  
**Actualización posterior (2026-11-29):** se aplicó una primera fase de correcciones (P0/P1 y varios P2). El estado de esa auditoría está resumido en la sección 0.
**Nota (2026-12-06):** documento histórico de la auditoría de **1.0.3-TV**. La
release actual es **v1.0.7-TV** (versionCode 8), con el rediseño de la interfaz
de PC. Ver [`README.md`](README.md) y
[`MEMORIA_ARTEMIS_TV.md`](MEMORIA_ARTEMIS_TV.md) para el estado vigente.

---

## 0. Estado de las correcciones aplicadas

| Área | Estado |
|---|---|
| Tests | ✅ Compilan y pasan: **56 tests, 0 fallos** |
| Lint | ✅ **0 errores**, 389 warnings |
| Build debug/release | ✅ Ambos compilan; release firmado y `apksigner` verificado |
| Cancelación de conexión | ✅ `connecting` + `NvConnection.stop` con semáforo seguro |
| Frame pacing | ✅ Respeta la preferencia del usuario |
| Ajustes muertos | ✅ `forceTightThresholds` y JoyCon leen claves correctas |
| Backup | ✅ `allowBackup=false`; sin clave privada en backups |
| Permisos | ✅ `CAPTURE_KEYBOARD` y `POST_NOTIFICATIONS` declarados y protegidos |
| Ciclo de vida | ✅ `PcView`/`AppView` con `bound`, timeout, poller idempotente |
| Vídeo | ✅ Mapa de latencias concurrente/acotado, watchdog C2, display de la Activity |
| Perfiles | ✅ Guardado atómico y floats tolerantes a Gson |
| 3D | ✅ Fallback GPU/NNAPI/CPU sin NPE |
| TV | ✅ Acciones enfocables en perfiles y AppView; PiP oculto en TV |
| Release/CI | ✅ Firma obligatoria en release y workflow de CI |
| Diálogos y menú | ✅ `Dialog.closeDialogs(Activity)` aislado por Activity; `GameMenu` con timeout de foco |
| Pantalla secundaria | ✅ Sin reintentos tras `finish`; handler y notificación limpiados en `onDestroy` |
| Servicios | ✅ `bindService` con estado `serviceBound` en `ShortcutTrampoline` y `AddComputerManually` |
| Sondeo de PCs | ✅ Backoff exponencial (1,5 s → 30 s) para equipos offline |
| Locale/RTL/textos | ✅ `Locale.ROOT` en comparaciones y formato; RTL, tamaños mínimos y typos corregidos |

Esta fase se publicó como **1.0.3-TV** (`versionCode 4`). Los APKs de
`Release/` se regeneraron y firmaron con la keystore de Artemis 2026. La
validación de vídeo heredada corresponde a **1.0.2-TV**; **1.0.3-TV se instaló
y funcionó con normalidad en el Xiaomi TV Box S 2.ª gen (primera
comprobación)**. Queda cerrar la checklist de entrada y la confirmación
específica de HEVC, touchpad, mando, 4K y audio.

### Verificación final de esta fase

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testNonRoot_gameDebugUnitTest :app:lintNonRoot_gameDebug `
  :app:assembleNonRoot_gameDebug :app:assembleNonRoot_gameRelease `
  --console=plain --no-daemon
```

- `BUILD SUCCESSFUL` (última ejecución: 1m 43s).
- Tests: **56 ejecutados, 0 fallos, 0 errores**.
- Lint: **0 errores, 389 warnings** (antes: 434).
- Release: cuatro APKs por ABI generados y firmados con
  `CN=Artemis 2026` (verificado con `apksigner` de build-tools 36.0.0).
- `Release/*.apk` regenerados para 1.0.3-TV y `SHA256SUMS.txt` actualizado.
- El stack trace de `lint` sobre SARIF/quickfix sigue apareciendo por un typo
  en `values-tr/strings.xml`; no impide que la tarea termine correctamente.

---

## 1. Resumen ejecutivo

Artemis TV **funciona y está validado en hardware** (Xiaomi TV Box S 2.ª gen, HEVC fluido), y tiene un trabajo de adaptación a TV por mando a distancia que es claramente superior al de un fork improvisado: foco D-pad, diálogos de acciones, long-press de OK, remapeo de CEC, overscan, banner y perfiles TV-first. La base nativa de Moonlight y el pipeline de vídeo se mantienen, y el APK release está firmado y con hashes correctos.

Sin embargo, **la estructura ha sufrido una erosión importante por parches acumulados**. El proyecto ya no está en un estado que se pueda mantener con seguridad sin una fase de consolidación:

- El **test suite no compila** y el **lint falla** (2 errores, 434 warnings). Los dos gates de calidad del repositorio están en rojo.
- Hay **fugas y carreras de ciclo de vida** en la conexión, en los servicios y en los ejecutores de fondo.
- Varias **opciones visibles de Ajustes no hacen nada** (`forceTightThresholds`, `joyconfix`) y el **frame pacing elegido por el usuario se sobrescribe**.
- La **copia de seguridad** puede incluir la clave privada de emparejamiento y la base de datos de PCs.
- `Game`, `ControllerHandler` y `MediaCodecDecoderRenderer` concentran miles de líneas y mezclan responsabilidades; hay código muerto, ramas inalcanzables y `catch (Throwable ignored)` que ocultan fallos.
- El repositorio pesa **630,8 MB** por APKs versionados; no hay CI, ni SBOM, ni verificación automática de firma.

**Valoración global: 5,3 / 10.** Es una app funcional con buena intención de producto, pero con deuda estructural alta. Con las correcciones P0/P1 de este informe se puede subir a un 7,5 sin reescribir nada; con la fase de refactor de `Game`/`ControllerHandler`/decoder, a un 8,5.

### Valoración por dimensión

| Dimensión | Nota | Comentario |
|---|---:|---|
| Build y release | 6,5 | Compila, firma y exporta; gates de test/lint en rojo; release puede quedar sin firmar silenciosamente. |
| Arquitectura | 4,0 | God classes, estado en Activities, settings stringly-typed, capas mezcladas. |
| Fiabilidad y ciclo de vida | 4,5 | Carreras de conexión, fugas de servicios, callbacks tras `finish()`, ejecutores sin cerrar. |
| Seguridad y privacidad | 5,0 | TLS con pinning correcto; backup incluye clave privada; cleartext global; componentes exportados. |
| Rendimiento | 6,0 | Pipeline nativo bueno; hacks y logs en rutas calientes; stats con carrera. |
| UX Android TV | 7,0 | Muy buen trabajo D-pad; quedan acciones solo en toolbar y textos sin traducir. |
| Pruebas | 2,0 | 51 métodos, pero no compilan; smoke tests; sin tests de input/vídeo/red. |
| Mantenibilidad | 4,5 | Código muerto, duplicación, comentarios en 4 idiomas, sin análisis estático. |
| Documentación | 7,0 | README/MEMORIA/INVESTIGACIÓN muy completos; alguna deriva y artefactos históricos. |

---

## 2. Contexto técnico y arquitectura

### 2.1 Stack real

- **Android:** `minSdk 21`, `targetSdk 36`, `compileSdk 37`.
- **Build:** AGP `9.4.0`, Gradle Wrapper `9.7.1`, JDK 17, NDK `29.0.14206865`.
- **Lenguaje:** Java (155 archivos, ~38.6 k líneas) + C nativo vendorizado (7 archivos propios, ~1.9 k líneas) + `moonlight-common-c`, OpenSSL 4.0.2 y Opus precompilados.
- **UI:** AppCompat + Material Components + XML; sin Kotlin, sin Compose, sin ViewModel/Lifecycle.
- **Paquete release:** `com.leonidas10009.artemis2026.tv`; debug `.debug`.
- **Artefactos:** `Release/artemis-tv.apk` (38,7 MB), universal (99,5 MB), armeabi-v7a (36 MB), debug (41,6 MB). SHA-256 de `SHA256SUMS.txt` verificado y correcto.

### 2.2 Mapa de módulos

| Capa | Paquetes / clases | Responsabilidad |
|---|---|---|
| Entrada Android | `Game`, `PcView`, `AppView`, `ProfilesActivity`, `EditProfileActivity`, `StreamSettings`, `HelpActivity`, `ExternalDisplayControlActivity` | Activities, lifecycle, navegación TV, diálogos. |
| Dominio de streaming | `nvstream.*`, `NvConnection`, `NvHTTP`, `StreamConfiguration`, `PairingManager`, `MoonBridge` | Protocolo GameStream, pairing, HTTP/TLS, conexión nativa. |
| Binding | `binding.video.*`, `binding.audio.*`, `binding.input.*`, `binding.crypto.*` | MediaCodec, audio, mandos, teclado, USB, criptografía. |
| UI | `ui.*`, `grid.*`, `utils.Tv*`, `utils.UiHelper`, `GameMenu` | Vistas, grid, foco D-pad, diálogos TV, overlays. |
| Persistencia | `profiles.*`, `ComputerDatabaseManager`, `SharedPreferences` | Perfiles, PCs emparejados, settings. |
| Nativo | `app/src/main/jni` | `moonlight-core`, `moonlight-common-c`, OpenSSL, Opus, `evdev_reader` (solo root). |

### 2.3 Flujo de una sesión

1. `PcView` se bindea a `ComputerManagerService`; el servicio descubre PCs por mDNS/NSD y polling HTTP.
2. Al abrir una app, `AppView` crea `ApplistPoller`, cachea `/applist` y lanza `ServerHelper.createStartIntent`.
3. `Game.onCreate` lee prefs, crea `MediaCodecDecoderRenderer`, `NvConnection`, `ControllerHandler`, `KeyboardTranslator` y `StreamContainer`.
4. Cuando `SurfaceView` está listo, `NvConnection.start()` lanza un hilo que hace pairing/HTTP y luego `MoonBridge.startConnection`.
5. El decoder corre en hilos propios (input, renderer, Choreographer) y el audio en `AndroidAudioRenderer`.
6. Al salir, `Game.onStop()` llama `stopConnection()`, `NvConnection.stop()` y `MoonBridge.stopConnection/cleanupBridge`.
7. `UiHelper` actualiza `GameManager`, notificaciones de TV, canales y shortcuts.

**Observación estructural:** el flujo es correcto, pero el estado de la sesión (`connecting`, `connected`, `attemptedConnection`, `surfaceCreated`, `stopped`, `quitting`, etc.) está repartido entre Activities, `NvConnection`, `MediaCodecDecoderRenderer` y `ControllerHandler`, sin una máquina de estados única. Eso explica la mayoría de las carreras de la sección 4.

### 2.4 Métricas objetivas

| Métrica | Valor |
|---|---:|
| Archivos Java | 155 |
| Líneas Java | 38.584 |
| Líneas Java no vacías/no comentario | 34.911 |
| Clases > 1.000 líneas | 6 |
| `Game.java` | 3.871 líneas |
| `ControllerHandler.java` | 3.063 líneas |
| `MediaCodecDecoderRenderer.java` | 2.069 líneas |
| `PcView.java` | 1.095 líneas |
| `MediaCodecHelper.java` | 1.035 líneas |
| Tests existentes | 51 métodos en 10 clases |
| Lint debug | 2 errores / 434 warnings |
| Repositorio `.git` | 630,8 MB |
| APKs versionados | ~216 MB |

---

## 3. Estado inicial verificado (antes de las correcciones)

> Los apartados 3.1–3.5 documentan la foto tomada al inicio de la auditoría.
> El estado actual, ya corregido, está en la sección 0.

### 3.1 Build release: OK

Comando ejecutado:

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleNonRoot_gameRelease --console=plain --no-daemon
```

Resultado: `BUILD SUCCESSFUL in 1m 28s`; 26 tareas ejecutadas. R8, `lintVital` y `packageNonRoot_gameRelease` terminan correctamente. El APK se exporta a `Release/artemis-tv.apk` y los hashes coinciden con `Release/SHA256SUMS.txt`.

### 3.2 Tests: FALLAN EN COMPILACIÓN

Comando:

```powershell
.\gradlew.bat :app:testNonRoot_gameDebugUnitTest --console=plain --no-daemon
```

Resultado: `compileNonRoot_gameDebugUnitTestJavaWithJavac FAILED`, 3 errores:

- `ProfilesActivityUiTest.java:58`: `R.id.addProfileFab` no existe.
- `ProfilesNavigationTest.java:77`: `R.id.profilesButton` no existe en `PcView`.
- `ProfilesNavigationTest.java:97`: `R.id.profilesButton` no existe en `AppView`.

La UI TV sustituyó el FAB por `addProfileButton` (`activity_profiles.xml:28`) y el botón de perfiles por `tvProfilesButton` (`activity_pc_view.xml:62`). Los tests se quedaron en el diseño anterior. **El task raíz `test` no puede ejecutarse y no hay red de seguridad automatizada.**

### 3.3 Lint: FALLA

Comando:

```powershell
.\gradlew.bat :app:lintNonRoot_gameDebug --console=plain --no-daemon
```

Resultado: `Lint found 2 errors, 434 warnings`, build abortado. Errores:

1. `Game.java:1353` — `LayoutParams.setKeyboardCaptureEnabled()` exige `android.permission.CAPTURE_KEYBOARD` y no está declarado. Es un permiso de protección `normal`; basta declararlo en el manifest. Sin él, la captura de teclado de Android 16.1+ puede lanzar `SecurityException` o no activarse.
2. `ExternalDisplayControlActivity.java:547` — `NotificationManager.notify()` exige `POST_NOTIFICATIONS` con `targetSdk 36`. El código pide el permiso en runtime (`:516-521`), pero **el manifest no lo declara**, así que la petición se deniega y la notificación de pantalla secundaria nunca aparece en Android 13+.

Distribución de warnings más relevante:

| Categoría | Nº | Lectura |
|---|---:|---|
| `UnusedResources` | 94 | Recursos muertos; ruido y APK más grande. |
| `HardcodedText` | 77 | Casi todos en `layout_axixi_keyboard.xml`; aceptable en un teclado, pero no para el resto. |
| `UnusedAttribute` | 34 | Atributos ignorados por minSdk 21 (esperado en parte). |
| `UseRequiresApi` | 24 | Uso de `@TargetApi` en vez de `@RequiresApi`; no son fallos, pero impiden propagar contratos. |
| `ObsoleteSdkInt` | 20 | Comprobaciones `SDK_INT` imposibles por minSdk; varias en el decoder. |
| `TypographyEllipsis` | 18 | Textos con `...` en vez de `…`. |
| `ViewConstructor` | 17 | Vistas custom sin constructores completos. |
| `DefaultLocale` | 14 | `toLowerCase()`/`String.format()` sin locale. |
| `RtlHardcoded` | 8 | `left/right` en layouts. |
| `NewerVersionAvailable` | 8 | Dependencias actualizables. |
| `VectorRaster` | 8 | Iconos rasterizados donde habría vector. |
| `SmallSp` | 6 | Texto menor de 12sp; malo para 10 pies. |
| `NestedWeights` | 6 | `layout_axixi_keyboard.xml`; coste de medida. |
| `TrustAllX509TrustManager` | 1 | **Falso positivo**: viene del jar de BouncyCastle, no del código de la app. El `NvHTTP` propio sí hace pinning. |

### 3.4 Release e integridad

- `Release/artemis-tv.apk`: 38,7 MB, arm64-v8a, Leanback obligatorio.
- `Release/artemis-tv-universal.apk`: 99,5 MB, todas las ABIs.
- `Release/artemis-tv-armeabi-v7a.apk`: 36 MB.
- `Release/artemis-tv-debug.apk`: 41,6 MB.
- Hashes SHA-256 correctos.
- El build release **no falla si `keystore.properties` no existe**: `app/build.gradle:120` solo aplica la firma si el archivo existe; el APK se genera sin firmar y la tarea `exportArtemisReleaseApks` lo copia igualmente. Es un riesgo de publicar un artefacto no instalable.

### 3.5 Conclusión de gates (estado inicial)

| Gate | Estado | Evidencia |
|---|---|---|
| `assembleRelease` | ✅ | Build real 1m 28s. |
| `test` | ❌ | 3 errores de compilación en tests. |
| `lint` | ❌ | 2 errores, 434 warnings. |
| CI | ❌ | No hay `.github/workflows`. |
| Firma release | ⚠️ | Condicional; no se verifica. |
| Integridad SHA | ✅ | Coincide. |

---

## 4. Hallazgos

Severidades: **P0** bloqueante de calidad, **P1** alto, **P2** medio, **P3** bajo/higiene.

### 4.1 P0 — Bloqueantes

#### P0-01 · El test suite no compila

**Evidencia:** `app/src/test/java/com/limelight/profiles/ProfilesActivityUiTest.java:58`, `ProfilesNavigationTest.java:77,97`; layouts actuales `activity_profiles.xml:28`, `activity_pc_view.xml:62`.

**Impacto:** no se puede ejecutar `gradlew test`; cualquier regresión de lógica, perfiles o arranque pasa desapercibida. El repositorio no tiene un gate de pruebas.

**Recomendación:** actualizar los tests a los IDs y al modelo TV actuales (botón `addProfileButton`, `tvProfilesButton` o acción de toolbar), añadir un test de arranque de `EditProfileActivity` y ejecutar `test` en CI. Esfuerzo: 0,5–1 día.

#### P0-02 · El lint está en rojo y faltan dos permisos

**Evidencia:** `Game.java:1351-1354`; `ExternalDisplayControlActivity.java:516-547`; `AndroidManifest.xml` no contiene `CAPTURE_KEYBOARD` ni `POST_NOTIFICATIONS`.

**Impacto:**
- En Android 16.1+ la captura de teclado puede fallar con `SecurityException` al conectar.
- En Android 13+ la notificación de pantalla secundaria no se muestra; el usuario no tiene el control persistente.
- El pipeline de calidad no puede usar lint como gate.

**Recomendación:** añadir al manifest:

```xml
<uses-permission android:name="android.permission.CAPTURE_KEYBOARD" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

y envolver `setKeyboardCaptureEnabled` en `try/catch (SecurityException)` como defensa. Corregir el resto de warnings por categorías, no con un baseline global. Esfuerzo: 1–2 horas para los errores; 1–2 días para bajar los warnings.

#### P0-03 · Cancelar durante la conexión deja una sesión zombie

**Evidencia:** `Game.java:190` declara `connecting = false`; las únicas asignaciones son `:3543` y `:3774`; **nunca se pone a `true`**. `stopConnection()` (`:3541-3570`) solo actúa si `connecting || connected`. `onStop()` (`:1791-1795`) llama a `stopConnection()` al salir.

**Impacto:** si el usuario sale de la Activity (Home, *Quit Session* o cierre del sistema) mientras aparece el spinner, `stopConnection()` no hace nada. El hilo de `NvConnection.start()` sigue con el HTTP/pairing, puede **lanzar la app en el host** y luego intentar `MoonBridge.startConnection` contra una surface destruida. `onDestroy()` tampoco llama a `conn.stop()`. Resultado: sesión/zombie, app lanzada en el PC, tráfico y hilos hasta que el host o el timeout la maten.

**Recomendación:** introducir una máquina de estados explícita (`IDLE → STARTING → CONNECTED → STOPPING`) y poner `connecting = true` antes de `conn.start(...)`; en `onDestroy` llamar siempre a `conn.stop()` si existe; en `connectionStarted`/`connectionTerminated` comprobar `isFinishing()/isDestroyed()` antes de tocar UI. Esfuerzo: 1 día + pruebas.

### 4.2 P1 — Altos

#### P1-01 · El frame pacing elegido por el usuario se ignora

**Evidencia:** `Game.java:691-706`:

```java
if (prefConfig != null && prefConfig.preferLowerDelays) {
    ...
    prefConfig.framePacing = PreferenceConfiguration.FRAME_PACING_BALANCED;
} else {
    ...
    prefConfig.framePacing = PreferenceConfiguration.FRAME_PACING_BALANCED;
}
```

Ambas ramas fuerzan `BALANCED`. El valor por defecto del ajuste es `latency` (`PreferenceConfiguration.java:183`, `preferences.xml:54`), y el usuario puede elegir `smoothness`, `cap-fps`, `warp`, etc. (`arrays.xml:128-143`).

**Impacto:** la preferencia **Frame pacing** no tiene efecto; se altera el comportamiento de latencia/smoothness sin avisar. Además, el decoder arranca siempre el hilo de Choreographer (`startChoreographerThread` solo lo hace en `BALANCED`) y cambia la ruta de render.

**Recomendación:** eliminar la sobrescritura y respetar `prefConfig.framePacing`; si se quiere un default TV, ponerlo en el valor por defecto de la preferencia, no en `Game`. Añadir un test que compare el valor leído con el aplicado. Esfuerzo: 1 hora.

#### P1-02 · Opciones visibles que no hacen nada

**Evidencia:**
- `checkbox_forceTightThresholds` existe en `preferences.xml:76`, pero `PreferenceConfiguration` no lo lee. `Game.java:674-689` obtiene el campo por reflexión, pero el campo nunca se asigna desde prefs. `MediaCodecDecoderRenderer.forceTightThresholds` (`:53-55`) solo se escribe; **nunca se lee**. La opción está muerta.
- `checkbox_enable_joyconfix` existe en `preferences.xml:322`, pero `PreferenceConfiguration.java:954` lee `"checkbox_joycon_fix"` (otra clave). `ControllerHandler` usa `prefConfig.enableJoyConFix`, que siempre queda `false`.

**Impacto:** el usuario activa dos opciones y no pasa nada; erosiona la confianza y complica el soporte. Además, el uso de reflexión para un campo público es innecesario.

**Recomendación:** unificar las claves (`checkbox_forceTightThresholds` / `checkbox_enable_joyconfix`) y leerlas en `PreferenceConfiguration`; hacer que el decoder consuma `forceTightThresholds` o eliminar la opción; añadir un test de que cada preferencia de `preferences.xml` tiene un lector o es puramente de UI. Esfuerzo: 2–3 horas.

#### P1-03 · La copia de seguridad puede incluir la clave privada de emparejamiento

**Evidencia:** `AndroidManifest.xml:58` `android:allowBackup="true"`; `res/xml/backup_rules.xml` solo excluye `sharedpref`; `res/xml/backup_rules_s.xml` igual; `AndroidCryptoProvider.java:61-62` guarda `client.crt`/`client.key` en `getFilesDir()`; `ComputerDatabaseManager.java:26` guarda `computers4.db`; `IdentityManager.java:15` guarda `uniqueid`.

**Impacto:** Auto Backup / transferencia entre dispositivos incluye la clave privada RSA del cliente (identidad de pairing), la base de PCs con certificados pinneados y el UID. Si el backup se ve comprometido, la identidad de emparejamiento se puede reutilizar; en el mejor caso, se restaura una identidad que el usuario no espera.

**Recomendación:** `android:allowBackup="false"` o excluir explícitamente `file`, `database` y `cache` (y valorar Keystore para la clave). Documentar la decisión. Esfuerzo: 1 hora.

#### P1-04 · Fugas de ciclo de vida en `PcView` y `AppView`

**Evidencia:** `PcView.java:490-496` y `AppView.java:577-592` hacen `unbindService` **solo si `managerBinder != null`**. `bindService` se llama en `PcView.java:400-401` y `AppView.java:371-372`; `managerBinder` se asigna de forma asíncrona en el hilo de `onServiceConnected` (`PcView.java:108-123`, `AppView.java:118-122`) tras `waitForReady()` (`ComputerManagerService.java:227-243`), que **no tiene timeout**.

**Impacto:** si el usuario sale antes de que el binder esté listo, `onDestroy` no desbinde a; el `ServiceConnection` mantiene la Activity, el servicio queda bound y el hilo de espera puede quedar vivo. También pueden llegar callbacks a una Activity destruida.

**Recomendación:** un flag `bound` independiente de `managerBinder`; `unbindService` si `bound`; timeout/cancelación de `waitForReady`; comprobar `isFinishing()/isDestroyed()` tras esperar. Mejor aún, mover el binding a un Repository con `Lifecycle`. Esfuerzo: 1–2 días.

#### P1-05 · `AppView` puede lanzar varios pollers de applist en paralelo

**Evidencia:** `AppView.startComputerUpdates()` (`:222-308`) se llama desde `onResume()` (`:602`) y desde el hilo de `onServiceConnected` (`:169`). Siempre ejecuta `poller.start()` (`:307`). `ApplistPoller.start()` (`ComputerManagerService.java:847-933`) crea y arranca un `Thread` nuevo **sin comprobar si ya hay uno**. `stopComputerUpdates()` solo interrumpe el último (`poller.thread`).

**Impacto:** al volver de Ajustes/Perfiles, pueden coexistir dos o más hilos haciendo `/applist` cada 30 s, con callbacks duplicados y carga innecesaria en el host.

**Recomendación:** un flag `runningPolling` como en `PcView` (`:420`), o hacer `ApplistPoller.start()` idempotente; `stop()` con `join`/timeout. Esfuerzo: 2–3 horas.

#### P1-06 · `PcView.completeOnCreate()` no es idempotente

**Evidencia:** `PcView.java:392-415`; se invoca desde `onSurfaceCreated` del `GLSurfaceView` (`:344-360`); `completeOnCreateCalled` se pone a `true` pero nunca se comprueba al inicio.

**Impacto:** si el contexto GL se recrea (p. ej., pérdida de superficie al volver del background), se vuelve a llamar `bindService`, se crea otro `PcGridAdapter`, se reemplaza el content view y se duplican listeners. Fuga y comportamiento errático.

**Recomendación:** `if (completeOnCreateCalled) return;` al inicio; mover la detección del renderer a un componente retenido o a `Application`; garantizar un único bind. Esfuerzo: 2 horas.

#### P1-07 · Carrera de datos en el mapa de latencia del decoder

**Evidencia:** `MediaCodecDecoderRenderer.java:58` usa `LongSparseArray<Long> enqueueNsByPtsUs`; se escribe desde el hilo de input (`:1650`) y se lee/borra desde renderer/Choreographer (`:86-89`). `LongSparseArray` **no es thread-safe** y no está sincronizado. Tampoco se limpia en reset/stop, y puede crecer sin límite si no se consumen PTS.

**Impacto:** corrupción de arrays, `ArrayIndexOutOfBoundsException` o valores erróneos en sesiones largas; fugas de memoria pequeñas por frame no consumido. Es un crash potencial en el pipeline de vídeo.

**Recomendación:** eliminarlo (las stats no son críticas), usar `ConcurrentHashMap`, o un ring buffer por hilo; limpiar en `configureAndStartDecoder`/`prepareForStop`. Esfuerzo: 2–3 horas.

#### P1-08 · Los floats de perfiles se degradan tras guardar/cargar JSON

**Evidencia:** `ProfilesManager.java:77-87` deserializa con Gson a `Map<String,Object>`; los números JSON se convierten en `Double`. `EditProfileActivity.InMemorySharedPreferences.getFloat()` (`:383-387`) solo acepta `Float`; `InMemoryEditor.putFloat()` (`:441-444`) guarda `Float`. `OverlaySharedPreferences.getFloat()` sí usa `Number`, pero el editor de perfiles no.

**Impacto:** al reabrir un perfil guardado, las preferencias float (zoom/pan, etc.) vuelven al valor por defecto y pueden perderse al guardar. Es pérdida de datos silenciosa en una función de usuario.

**Recomendación:** `getFloat` con `Number`; normalizar tipos al cargar; añadir un test de round-trip de `SettingsProfile` con float, int, boolean y string. Esfuerzo: 2 horas.

#### P1-09 · NPE en el fallback 3D (GPU/NNAPI)

**Evidencia:** `Stereo3DRenderer.java:692-721`: si `new GpuDelegate(gpuOptions)` o una opción lanza, `gpuDelegate` sigue null; el `catch` llama `gpuDelegate.close()` (`:704`), lo que produce NPE dentro del propio catch. Igual con `nnApiDelegate` (`:713`).

**Impacto:** el modo 3D puede crashear justo cuando intenta degradar a CPU, en lugar de funcionar. Es un fallback que no fallback.

**Recomendación:** null-check/close en `finally`; capturar `Throwable` con log; probar en dispositivo sin GPU delegate. Esfuerzo: 1–2 horas.

#### P1-10 · Acciones de TV solo en la toolbar (riesgo de no ser alcanzables)

**Evidencia:** `EditProfileActivity` solo ofrece **Guardar** y **Renombrar** en `menu/edit_profile_menu.xml` (toolbar, `activity_edit_profile.xml`); no hay botón enfocable en el contenido. `AppView` solo tiene Perfiles/Ajustes/Búsqueda en la toolbar (`menu/app_view_menu.xml`), sin fila de acciones como `PcView` (`activity_pc_view.xml:43-85`).

**Impacto:** en mandos TV, la navegación D-pad hacia action items de `Toolbar` es dependiente del OEM y a menudo no fiable. El resto del rediseño TV movió acciones a botones/diálogos enfocables precisamente por eso; estas dos pantallas son la excepción. Si la toolbar no recibe foco, **no se puede guardar un perfil ni abrir Perfiles/Ajustes desde la lista de apps**.

**Recomendación:** verificar en Mi Box/emulador; si falla, añadir una fila de acciones enfocable (como `PcView`) o botones inferiores "Guardar/Cancelar" en `EditProfileActivity`. Añadir un test de foco D-pad. Esfuerzo: 4–6 horas.

### 4.3 P2 — Medios

#### P2-01 · Concurrencia y visibilidad en `ComputerManagerService`

**Evidencia:** `listener` (`:62`) y `pollingActive` (`:64`) no son `volatile`; se leen desde hilos de polling y se escriben desde el binder/UI. `getLocalDatabaseReference()` (`:529-536`) hace check-then-act sobre `dbRefCount`; dos hilos pueden pasar y usar `dbManager` después de `close()`. `startPolling()` (`:205`) usa `discoveryBinder` sin null-check. `onUnbind` es global y afecta a todos los clientes.

**Impacto:** updates perdidos, uso de SQLite cerrado, NPE si el discovery no está listo, y un cliente puede detener el polling de otro.

**Recomendación:** `AtomicReference`/campos volátiles, un `Mutex` para el ciclo de vida del DB, timeout en `waitForReady`, y un modelo de suscripción por cliente. Esfuerzo: 2–3 días.

#### P2-02 · Guardado de perfiles no atómico y en el hilo llamante

**Evidencia:** `ProfilesManager.save()` (`:102-131`) escribe directamente `profiles.json` con `FileWriter`; `add/update/delete` llaman `saveIfPossible()` en el hilo que invoca (normalmente UI). `ProfilesAdapter` vuelve a llamar `save()` (`:63,78`) después de que el manager ya guardó.

**Impacto:** un kill/crash a mitad de escritura puede corromper el archivo y perder todos los perfiles; jank en UI; doble escritura.

**Recomendación:** escribir a `profiles.json.tmp` y `renameTo` atómico; guardar en un executor; una sola ruta de guardado; backup del archivo anterior. Esfuerzo: 3–4 horas.

#### P2-03 · `PosterContentProvider` exportado sin validación estricta

**Evidencia:** `AndroidManifest.xml:64-69` `exported="true"`; `PosterContentProvider.openBoxArtFile()` (`:45-60`) hace `Integer.parseInt(appId)` sin `try/catch` y pasa `uuid` y `appId` a `DiskAssetLoader.getFile()` (`CacheHelper.openPath`), que construye rutas con `new File(...)`.

**Impacto:** una URI malformada puede lanzar `NumberFormatException` en el provider; un `uuid` con separadores codificados podría intentar escapar del directorio de cache. El provider solo entrega `.png`, pero es superficie innecesaria.

**Recomendación:** validar `uuid` contra regex UUID, `appId` numérico con `try/catch`, canonicalizar y comprobar que el `File` está dentro de `cacheDir/boxart`; valorar `exported=false` si el launcher no lo necesita. Esfuerzo: 2 horas.

#### P2-04 · Cleartext global y downgrade TLS→HTTP

**Evidencia:** `res/xml/network_security_config.xml` base `cleartextTrafficPermitted="true"`; `NvHTTP.getServerInfo()` (`:362-397`) hace fallback a HTTP si el certificado pinneado no coincide o hay 401.

**Impacto:** el HTTP es necesario para GameStream/Apollo, pero permitirlo globalmente amplía la superficie. El fallback a HTTP tras un mismatch de certificado puede facilitar un downgrade/MITM en la fase de re-pairing.

**Recomendación:** documentar que el cleartext es requisito del protocolo; si es posible, limitar `domain-config` a los hosts de GameStream; no hacer downgrade automático tras un pin fallido, sino ofrecer un flujo explícito de re-pairing. Esfuerzo: 1–2 días (diseño).

#### P2-05 · NPE potencial si no hay `WifiManager`

**Evidencia:** `Game.java:548-552` obtiene `WifiManager` y llama `createWifiLock` sin null-check; el manifest declara `android.hardware.wifi` como `required=false` (líneas 37-40).

**Impacto:** en un box/TV solo Ethernet sin servicio Wi-Fi, `getSystemService(WIFI_SERVICE)` puede devolver null y `onCreate` crashea antes de conectar.

**Recomendación:** null-check + `try/catch (RuntimeException)`; los locks son una optimización, no un requisito. Esfuerzo: 30 minutos.

#### P2-06 · NPE en `onDestroy` si la Activity sale antes de inicializar el input

**Evidencia:** `Game.onCreate` adquiere `inputCaptureProvider` en `:527`; si `appId == INVALID_APP_ID` hace `finish(); return;` en `:592-595`; `onDestroy` llama `inputCaptureProvider.destroy()` en `:1754` sin null-check.

**Impacto:** un intent malformado (por ejemplo, shortcut con appId 0 o una app externa que consiga lanzar `Game`) puede provocar un crash al destruir la Activity.

**Recomendación:** null-check/teardown order; validar el intent al principio y no crear vistas si falta lo esencial. Esfuerzo: 1 hora.

#### P2-07 · `Server commands` puede ser null y el menú hace `isEmpty()`

**Evidencia:** `ServerHelper.createStartIntent()` (`:115`) pone `(ArrayList<String>) computer.serverCommands`; `ComputerDetails.serverCommands` no se persiste en la DB (`ComputerDatabaseManager` solo guarda UUID/nombre/addresses/MAC/cert) y un `ComputerDetails` recién cargado lo tiene null. `GameMenu.showMenu()` (`:338-339`) hace `serverCmds.isEmpty()` sin null-check.

**Impacto:** NPE al abrir el menú de juego si el host no devolvió comandos o si el shortcut se lanzó antes del primer poll.

**Recomendación:** `List<String> cmds = ...; if (cmds == null || cmds.isEmpty()) ...`; normalizar a lista vacía en `ServerHelper`. Esfuerzo: 30 minutos.

#### P2-08 · Escrituras de estadísticas: un executor por sesión y prefs sin límite

**Evidencia:** `Game.java:1849` crea `new PerformanceDataTracker()` en cada `onStop`; `PerformanceDataTracker` (`:32`) crea un `Executors.newSingleThreadExecutor()` por instancia y nunca lo apaga. Además guarda un JSON creciente en `SharedPreferences` (`:72-119`).

**Impacto:** un hilo vivo por sesión (el executor no tiene timeout), y un `SharedPreferences` que crece sin límite con cada stream si `enablePerfLogging` está activo.

**Recomendación:** executor estático compartido con `shutdown`, o escribir directamente en un archivo; limitar entradas (p. ej., 50) y ofrecer exportación/limpieza. Esfuerzo: 2–3 horas.

#### P2-09 · El `view` del decoder asume la pantalla por defecto

**Evidencia:** `MediaCodecDecoderRenderer.startRendererThread()` (`:1137-1140`) usa `getDefaultDisplay()` para calcular `displayHz`/vsync; `Game` puede estar en una pantalla secundaria (`EXTRA_DISPLAY_ID`, DeX, external display). `startChoreographerThread()` usa `Choreographer` del hilo, atado a la pantalla por defecto.

**Impacto:** en modo pantalla secundaria, el pacing se calcula con la refresh de la pantalla principal, no la del display de juego; puede producir microstutter o thresholds incorrectos.

**Recomendación:** usar `activity.getDisplay()`/`WindowManager` del display de la Activity, o pasar la refresh negociada; para Choreographer, considerar `Display.getRefreshRate` del display de la surface. Esfuerzo: 1 día.

#### P2-10 · Watchdog C2 se ejecuta en todos los dispositivos

**Evidencia:** `MediaCodecDecoderRenderer.startRendererThread()` (`:1449-1464`): si no hay output en ~1,2 s, hace `videoDecoder.flush()` y `setParameters` sin comprobar que el decoder sea C2 ni que el dispositivo lo necesite.

**Impacto:** en una pausa legítima del host, un decoder lento o un stream con GOP largo, el flush puede provocar stutter/artefactos. Es un workaround global con efectos secundarios.

**Recomendación:** limitarlo a decoders C2/`c2.*` o a una lista de dispositivos; añadir un flag de diagnóstico; documentar. Esfuerzo: 2–3 horas.

#### P2-11 · `System.exit(0)` al cambiar idioma

**Evidencia:** `StreamSettings.java:169-172`: si el idioma vuelve a `default` en Android 13+, muestra un Toast y llama `System.exit(0)`.

**Impacto:** mata el proceso de forma abrupta, sin lifecycle, puede parecer un crash y perder estado. En TV, el usuario ve desaparecer la app.

**Recomendación:** recrear la task (`recreate()`/`startActivity` con `CLEAR_TASK`) o usar `LocaleManager.setApplicationLocales`; nunca `System.exit`. Esfuerzo: 1–2 horas.

#### P2-12 · `ProfilesManager` y `PreferenceConfiguration` no toleran prefs corruptas

**Evidencia:** `PreferenceConfiguration.java:802` `Float.parseFloat(...)`; `:893-899` `Integer.parseInt(...)` para `render_mode_list` y `mouse_mode_list`; sin `try/catch`. `StartupCrashTest.testSharedPreferencesCorruption()` escribe en un SharedPreferences llamado `"test"`, no en los prefs reales, así que no cubre el caso.

**Impacto:** un valor corrupto/restaurado de una versión anterior puede impedir arrancar la app en bucle.

**Recomendación:** parser seguro con defaults, migración versionada y test con las claves reales. Esfuerzo: 3–4 horas.

#### P2-13 · Ejecutores de carga de carátulas sin cierre

**Evidencia:** `CachedAppAssetLoader` (`:34-50`) crea tres `ThreadPoolExecutor` por instancia; `cancelBackgroundLoads`/`cancelForegroundLoads` (`:72-89`) solo vacían colas; no hay `shutdown()`. `AppGridAdapter` crea un loader nuevo (`:94-97`) y no lo cierra.

**Impacto:** cada visita a la lista de apps puede dejar hasta 7 hilos vivos y tareas en curso; en un TV box con RAM limitada, se acumulan.

**Recomendación:** executor compartido a nivel de app o `shutdownNow` en `onDestroy`; usar `LiveData`/corrutinas con scope. Esfuerzo: 4–6 horas.

#### P2-14 · PiP está desactivado en el manifest pero la preferencia y el código siguen activos

**Evidencia:** `AndroidManifest.xml:206-216` declara `android:supportsPictureInPicture="false"` en `Game`; `preferences.xml:647-651` expone `checkbox_enable_pip`; `Game.java:1288-1412` implementa PiP y `updatePipAutoEnter` llama `setPictureInPictureParams` en Android S+.

**Impacto:** el usuario activa una opción que no puede funcionar; según OEM, `setPictureInPictureParams` puede ser no-op o lanzar. Es código muerto y una promesa incumplida.

**Recomendación:** ocultar la preferencia en TV (o eliminarla) y borrar el código PiP si no se va a soportar; si se quiere soportar, poner `supportsPictureInPicture="true"` y probar. Esfuerzo: 2 horas.

#### P2-15 · `ComputerManagerService` y `ApplistPoller` no tienen backoff

**Evidencia:** `SERVERINFO_POLLING_PERIOD_MS = 1500` (`:46`), cuatro hilos de poll por PC (`parallelPollPc`, `:627-699`), `mDNS` cada 1 s (`:49`), `ApplistPoller` cada 30 s.

**Impacto:** con varias PCs, el TV genera decenas de peticiones cada 1,5 s; batería, red y host. En Wi-Fi de TV barata, puede contribuir a latencia.

**Recomendación:** backoff exponencial cuando offline, agrupar PCs, reducir frecuencia en background, y usar `WorkManager`/un solo scheduler. Esfuerzo: 3–5 días.

### 4.4 P3 — Bajos / higiene

| ID | Hallazgo | Evidencia | Recomendación |
|---|---|---|---|
| P3-01 | Código muerto y ramas inalcanzables en el decoder | `MediaCodecDecoderRenderer.java:1062-1080, 1308-1316, 1382-1389`; `if (SDK >= 21)` dentro del `else` de `SDK >= 21` | Eliminar; lint ya lo marca como `ObsoleteSdkInt`. |
| P3-02 | `forceTightThresholds` por reflexión sobre un campo público, nunca leído | `Game.java:674-689`; `MediaCodecDecoderRenderer.java:53-55` | Quitar reflexión y campo, o implementarlo de verdad. |
| P3-03 | `applyExtraVendorOptions()` no se usa | `MediaCodecHelper.java:1181-1213` | Borrar o integrar en `setDecoderLowLatencyOptions`. |
| P3-04 | `onCreateContextMenu()` de `PcView` es código muerto y hace cast sin comprobar | `PcView.java:527-588`; no hay `registerForContextMenu` | Eliminar; la UI TV usa `TvActionDialog`. |
| P3-05 | `ProfileTestHelper.java` está vacío (1 byte) | `app/src/test/java/com/limelight/ProfileTestHelper.java` | Borrar. |
| P3-06 | `LuaScripts/` no participa en el build | `LuaScripts/*.lua` | Mover a `docs/` o borrar. |
| P3-07 | `System.exit(0)` | `StreamSettings.java:171` | Ver P2-11. |
| P3-08 | 62 `printStackTrace()` y 12 `catch (Throwable)` | distribución global | Usar `LimeLog` con contexto; no silenciar `Throwable` salvo en reflexión. |
| P3-09 | Dependencias no usadas | `MPAndroidChart` (`build.gradle:160`) y `SearchPreference` (`:159`) no tienen referencias | Eliminar; reducen APK y superficie. |
| P3-10 | BouncyCastle con versiones mixtas | `bcprov 1.85.2` + `bcpkix 1.85` (`build.gradle:146-147`); resuelve `bcutil 1.85` con `bcprov 1.85.2` | Alinear todo a 1.85.2 o 1.85; verificar con `dependencies`. |
| P3-11 | `debug` con R8 activado | `build.gradle:111` `minifyEnabled true` en debug | Desactivar en debug para iterar/depurar. |
| P3-12 | Firma release condicional | `build.gradle:120`; `exportArtemisReleaseApks` copia igual | Fallar el build si `release` no tiene keystore; verificar `apksigner`. |
| P3-13 | Repositorio de 630,8 MB con APKs versionados | `Release/*.apk` (~216 MB), `.git` 630,8 MB; `.gitignore` lo permite a propósito | GitHub Releases o Git LFS; limpiar historia con `filter-repo` (coordinado). |
| P3-14 | Sin CI | `.github/` solo tiene plantillas de issues | GitHub Actions: build debug/release, test, lint, firma, SHA, artefacto. |
| P3-15 | Sin SBOM ni avisos de terceros | OpenSSL/Opus prebuilt, OpenCV, LiteRT, MiDaS sin `NOTICE` | Añadir `THIRD_PARTY_NOTICES.md` y SBOM (CycloneDX). |
| P3-16 | Localización incompleta | `values-es` 305/718 strings; `values-ckb` 0; `MissingTranslation` desactivado | Traducir cadenas TV/nuevas; activar lint por baseline. |
| P3-17 | Textos hardcodeados en Java | `Game.java:625,629,711,715,720`; `StreamSettings.java:170` | Mover a `strings.xml`. |
| P3-18 | Iconos/typography/RTL | lint: 8 `RtlHardcoded`, 6 `SmallSp`, 18 `TypographyEllipsis`, 13 `UseCompatLoadingForDrawables` | Auditar layouts TV y accesibilidad. |
| P3-19 | `Game` hace `LimeLog.info` por cada evento de rumble | `Game.java:3850-3862` | Throttle o `BuildConfig.DEBUG`. |
| P3-20 | `UiHelper.setLocale` usa `updateConfiguration` deprecado | `UiHelper.java:86-115` | Migrar a `LocaleManager.setApplicationLocales` en API 33+. |
| P3-21 | `IdentityManager` usa `new Random()` | `IdentityManager.java:58` | `SecureRandom` (aunque el UID no sea secreto). |
| P3-22 | `PairingManager` usa charset por defecto para el passphrase | `PairingManager.java:216` | `StandardCharsets.UTF_8`. |
| P3-23 | `MediaCodecDecoderRenderer.cleanup()` sin null-check | `:1607-1609` | Comprobar `videoDecoder != null`; `stop()` con timeout en `join`. |
| P3-24 | `ExternalDisplayControlActivity` deja callbacks y notificación | `:214-218`, `:150-157` | `handler.removeCallbacks`, cancelar notificación, evitar retry tras `finish`. |
| P3-25 | `Dialog` es estático y global | `Dialog.java:20-40` | Filtrar por Activity o usar `DialogFragment`; `closeDialogs` no debe cerrar diálogos de otra Activity. |

---

## 5. Análisis por área

### 5.1 Arquitectura y modularidad

El diseño original de Moonlight ya era monolítico; Artemis TV añade capas TV, perfiles, 3D, pantalla externa, teclado virtual y USB. El resultado es un **monolito de UI + dominio + protocolo** con tres god classes:

- `Game` (3.871 líneas) hace de Activity, orquestador de sesión, router de input, gestor de portapapeles, control de PiP, mouse modes, menús, TV key mapping, decoder config y lifecycle.
- `ControllerHandler` (3.063 líneas) contiene el mapeo de decenas de mandos, touchpad, sensores, LEDs, batería, rumble y USB.
- `MediaCodecDecoderRenderer` (2.069 líneas) mezcla negociación de decoder, vendor quirks, recuperación, pacing, stats y render.

**Consecuencia:** cualquier cambio de TV o de mando toca un archivo de miles de líneas; los tests no pueden aislar comportamiento; las carreras son difíciles de razonar.

**Refactor recomendado (sin reescribir):**
1. `StreamSessionController`: estado `IDLE/STARTING/CONNECTED/STOPPING`, start/stop, callbacks, lifecycle.
2. `GameInputRouter`: teclado, ratón, touch, gamepad, TV remote, clipboard; `Game` solo delega.
3. `DecoderConfig`/`DecoderFactory`: selección, vendor options, recovery; `MediaCodecDecoderRenderer` solo render.
4. `DisplayController`: modos, refresh, external display, PiP.
5. `TvActivity` base: `dispatchKeyEvent`, A/B, back, focus, toolbar/action row.
6. `SettingsRepository`: typed settings + migrations; `PreferenceConfiguration` deja de ser un DTO de 60 campos.

### 5.2 Ciclo de vida y concurrencia

Patrones problemáticos repetidos:

- **Estado de sesión disperso** (`connecting` muerto, `connected`, `attemptedConnection`, `surfaceCreated`, `stopped`, `quitting`).
- **Hilos crudos** (`new Thread`) para conexión, stop, clipboard, pairing, stats; sin executor, sin nombre, sin join.
- **Callbacks a Activities destruidas**: `runOnUiThread` sin `isFinishing()/isDestroyed()`.
- **Ejecutores sin cerrar**: `PerformanceDataTracker`, `CachedAppAssetLoader`.
- **Variables compartidas sin sincronización**: `listener`, `pollingActive`, `enqueueNsByPtsUs`, `clipboardSyncRunning`, `freezeUpdates`.

**Prioridad:** P0-03, P1-04, P1-05, P1-07, P2-01, P2-13.

### 5.3 Red y seguridad

**Positivo:** el `X509TrustManager` de `NvHTTP` (`:134-161`) no es trust-all: intenta el trust manager del sistema y, si falla, acepta **solo** el certificado pinneado; el `HostnameVerifier` permite cualquier hostname solo para ese certificado. El warning `TrustAllX509TrustManager` viene de `bcpkix` y es un falso positivo.

**Riesgos:**
- Backup de clave privada (P1-03).
- Cleartext global + downgrade (P2-04).
- Componentes exportados: `PosterContentProvider` (P2-03), `ShortcutTrampoline`, `AddComputerManually`, `PcView`. `ShortcutTrampoline` valida UUID/nombre, pero cualquier app puede lanzar una sesión guardada si conoce el UUID; valorar permiso propio.
- `allowBackup` y DB con certificados.
- `IdentityManager` con `Random`, no `SecureRandom` (P3-21).
- Logs con UID/host/direcciones; no hay datos sensibles de usuario, pero conviene `BuildConfig.DEBUG`.

### 5.4 Vídeo y audio

**Positivo:** selección de decoder, RFI, HDR, recuperación de CodecException, workaround Amlogic documentado y validado, `APP_SUPPORT_FLEXIBLE_PAGE_SIZES` para 16 KB.

**Riesgos:**
- Carrera en stats (P1-07).
- Watchdog C2 global (P2-10).
- Pacing asume pantalla por defecto (P2-09).
- Código duplicado/inalcanzable (P3-01).
- `stop()`/`cleanup()` sin timeout/null-check (P3-23).
- El `framePacing` forzado cambia la ruta de render (P1-01).
- El 3D AI añade 22,4 MB de OpenCV + 16,9 MB de modelo + ~6,5 MB de LiteRT; es un producto dentro del producto y no está separado por flavor.

### 5.5 Entrada, mandos y TV

**Positivo:** `ControllerHandler` cubre una matriz enorme de mandos; el trabajo TV de `TvUiHelper`, `TvActionDialog`, `TvGridView`, `GameMenu` y `PcView` es sólido; CEC OK→Enter está resuelto; long-press OK se dispara al soltar.

**Riesgos:**
- PS5/DualSense y touchpad: sigue siendo el gap funcional conocido. El código tiene dos rutas (`tryHandleTouchpadEvent`, `gamepadTouchpadAsMouse`) y heurísticas de dispositivo asociado por ID ±1; sin hardware y tests, es frágil. Recomendación: matriz de dispositivos + logs de `InputDevice` (sources, vendor/product, ranges, associated device) y tests unitarios de mapeo.
- Acciones solo en toolbar en `EditProfileActivity`/`AppView` (P1-10).
- `GameMenu.runWithGameFocus()` reintenta cada 10 ms sin timeout (`GameMenu.java:84-96`); si el juego no recupera el foco, puede girar indefinidamente.
- `TvUiHelper.installDialogKeyHandling` B hace `dismiss()` sin `cancel()`; los `OnCancelListener` no se ejecutan (menor).
- Textos hardcodeados y localización incompleta.

### 5.6 Persistencia y perfiles

- `ProfilesManager` es un singleton con JSON; no hay versión de esquema.
- `OverlaySharedPreferences` funciona para lectura, pero `edit()` escribe en el base, no en el perfil; es sutil y puede confundir a la UI de Ajustes.
- Floats de perfil (P1-08).
- Guardado no atómico (P2-02).
- `AppView` hidden apps usa `getStringSet` con UUID keys; correcto.
- DB de PCs no guarda `serverCommands` ni estado; se recalcula; eso provoca P2-07 en shortcuts tempranos.

### 5.7 UI, accesibilidad y localización

- El diseño TV es consistente: fondo oscuro, tarjetas, foco visible, tipografía grande, overscan.
- Puntos débiles: `SmallSp` (6), `RtlHardcoded` (8), `TypographyEllipsis` (18), iconos raster, `ViewConstructor` (17).
- `values-es` solo 305 de 718 strings; muchas cadenas nuevas de TV/perfiles no están traducidas. `MissingTranslation` está desactivado, así que no se detecta.
- `values-ckb` está vacío.
- `System.exit(0)` y textos hardcodeados en Java.

### 5.8 Build, dependencias y release

- Un solo módulo, sin version catalog; dependencias directas con versiones literales.
- `MPAndroidChart` y `SearchPreference` no se usan; `bcprov`/`bcpkix` desalineados.
- `debug` con R8; release con `-dontobfuscate` (bueno para crash logs) pero `debugSymbolLevel FULL` (peso).
- `compileSdk 37`/`targetSdk 36`: correcto para 2026; hay 7 warnings de orientación fija que Android 16 puede ignorar en pantallas grandes.
- `exportArtemisReleaseApks` solo copia arm64; universal/32-bit se generan a mano y pueden quedar obsoletos.
- No hay CI ni verificación de firma/hash en el build.

### 5.9 Pruebas

- 51 métodos, pero **no compilan**.
- Predominan smoke tests de arranque con Robolectric SDK 33; no cubren API 21/24/28/30/34/36.
- No hay tests de `ControllerHandler`, `Game` input, `NvHTTP`, `PairingManager`, decoder, perfiles round-trip, migraciones ni `PosterContentProvider`.
- Varios tests son tautológicos (`assertTrue(true)`, `assertNotNull` de una Activity que puede estar finishing) y el test de prefs corruptas usa otro archivo.
- No hay `androidTest` ni tests de foco D-pad/TV.

### 5.10 Documentación

Muy buena cobertura (README, INVESTIGACION, MEMORIA, CHANGELOG, LEEME, SHA256). Puntos a corregir:

- `README_ARTEMIS_BASE.md` y `CHANGELOG_ARTEMIS_BASE.md` son snapshots históricos; conviene marcarlos como obsoletos en el nombre o moverlos a `docs/archive/`.
- La tabla de variantes de `Release` se genera a mano; el build solo exporta arm64.
- La preferencia PiP sigue documentada como existente aunque README dice que está desactivada.
- Los logs `build-final*.log` no están versionados (bien), pero ocupan la raíz.
- Falta un `CONTRIBUTING` técnico con gates (test/lint/build) y convención de ramas/release.

---

## 6. Plan de remediación priorizado

### Fase 0 — Estabilizar gates (1–2 días)

1. Arreglar los 3 errores de compilación de tests (P0-01).
2. Añadir `CAPTURE_KEYBOARD` y `POST_NOTIFICATIONS`; probar notificación en Android 13+ (P0-02).
3. Poner `connecting = true` antes de `conn.start` y parar siempre en `onDestroy` (P0-03).
4. Corregir frame pacing (P1-01) y las dos preferencias muertas (P1-02).
5. `allowBackup=false` o exclusiones de `file/database` (P1-03).
6. Verificar que `Release/artemis-tv.apk` sigue firmado y con hash.

### Fase 1 — Fiabilidad y datos (1–2 semanas)

7. Estado de sesión único + guards de lifecycle en `Game` (P0-03, P2-06, P2-07).
8. `bound` flag y timeout de `waitForReady` en `PcView`/`AppView` (P1-04).
9. Idempotencia de `completeOnCreate` y `ApplistPoller` (P1-05, P1-06).
10. `LongSparseArray` thread-safe o eliminado (P1-07).
11. Perfiles: float + guardado atómico + round-trip test (P1-08, P2-02).
12. `PosterContentProvider` y backup hardening (P1-03, P2-03).
13. Tests de preferencias corruptas, perfiles, shortcuts y provider.

### Fase 2 — Refactor estructural (3–6 semanas)

14. Extraer `StreamSessionController`, `GameInputRouter`, `DisplayController`, `DecoderConfig`.
15. Crear `TvActivity` base y mover acciones de `EditProfileActivity`/`AppView` a UI enfocable (P1-10).
16. `SettingsRepository` tipado con migraciones; eliminar duplicación de `mouse_mode`/`render_mode`.
17. Executor compartido para assets/stats; apagar en lifecycle (P2-08, P2-13).
18. Reducir `ControllerHandler` a un registry de perfiles de dispositivo; tests de mapeo.
19. Separar el modo 3D AI en un flavor/módulo opcional y bajar el APK base.
20. Añadir `MissingTranslation`, `RtlHardcoded`, `SmallSp` y `ContentDescription` al lint por baseline.

### Fase 3 — Release engineering (continuo)

21. CI con matriz (Ubuntu/Windows) para `assembleDebug`, `assembleRelease`, `test`, `lint`, `apksigner verify`, SHA.
22. Version catalog + Renovate/Dependabot + dependency verification.
23. SBOM y `THIRD_PARTY_NOTICES.md`.
24. Release assets fuera de Git (o LFS); tag + changelog automático.
25. Matriz de dispositivos TV: API 21/24/28/30/34/36, Amlogic, MediaTek, Shield, Fire TV, Mi Box, emulador `tv_1080p`.
26. Presupuesto de rendimiento: startup, latencia, memoria, tamaño APK.

---

## 7. Checklist de calidad propuesto

### Build

- [ ] `assembleDebug` y `assembleRelease` en CI.
- [ ] `test` y `lint` obligatorios; sin baseline global.
- [ ] `apksigner verify` y comprobación de SHA en release.
- [ ] Falla si `keystore.properties` no existe en release.
- [ ] `versionCode`/`versionName` coherentes con tag y `BuildConfig`.

### Código

- [ ] Ningún `catch (Throwable ignored)` nuevo sin justificación.
- [ ] Sin `System.exit`.
- [ ] Sin `printStackTrace` en release (usar `LimeLog`).
- [ ] Campos compartidos entre hilos `volatile`/atomics o inmutables.
- [ ] Ejecutores con `shutdown`/scope.
- [ ] `onDestroy` idempotente y null-safe.
- [ ] Tests de round-trip de perfiles y migraciones.

### Seguridad

- [ ] `allowBackup=false` o exclusiones revisadas.
- [ ] Componentes exportados con permiso o validación estricta.
- [ ] Cleartext documentado y limitado.
- [ ] Sin claves privadas en backups/logs.
- [ ] Dependencias alineadas y sin CVEs conocidas.
- [ ] SBOM y avisos de terceros.

### TV/UX

- [ ] Toda acción alcanzable con D-pad en Mi Box/emulador.
- [ ] Guardar perfil alcanzable sin toolbar.
- [ ] Diálogos con A/B y foco inicial.
- [ ] Textos a 10 pies; sin `SmallSp` en UI principal.
- [ ] `values-es` completa para cadenas TV.
- [ ] Overscan y safe area en 1080p/4K.

### Release

- [ ] APK arm64, universal y 32-bit generados desde el mismo commit.
- [ ] SHA256SUMS actualizado y verificado.
- [ ] Notas de release con limitaciones conocidas.
- [ ] Prueba de instalación limpia y actualización sobre versión anterior.
- [ ] Prueba de sesión HEVC/H.264, audio, mando, touchpad y salida.

---

## 8. Anexos

### A. Comandos ejecutados

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"

# Build release
.\gradlew.bat :app:assembleNonRoot_gameRelease --console=plain --no-daemon
# => BUILD SUCCESSFUL in 1m 28s

# Tests
.\gradlew.bat :app:testNonRoot_gameDebugUnitTest --console=plain --no-daemon
# => compileNonRoot_gameDebugUnitTestJavaWithJavac FAILED (3 errors)

# Lint
.\gradlew.bat :app:lintNonRoot_gameDebug --console=plain --no-daemon
# => Lint found 2 errors, 434 warnings

# Dependencias
.\gradlew.bat :app:dependencies --configuration nonRoot_gameReleaseRuntimeClasspath
```

### B. Evidencia de lint

- Informe: `app/build/intermediates/lint_intermediate_text_report/nonRoot_gameDebug/lintReportNonRoot_gameDebug/lint-results-nonRoot_gameDebug.txt`.
- Errores: `Game.java:1353`, `ExternalDisplayControlActivity.java:547`.
- Categorías principales: `UnusedResources` 94, `HardcodedText` 77, `UnusedAttribute` 34, `UseRequiresApi` 24, `ObsoleteSdkInt` 20, `DefaultLocale` 14.

### C. Evidencia de tests

- `ProfilesActivityUiTest.java:58` → `R.id.addProfileFab`.
- `ProfilesNavigationTest.java:77,97` → `R.id.profilesButton`.
- Layouts actuales: `activity_profiles.xml:28` (`addProfileButton`), `activity_pc_view.xml:62` (`tvProfilesButton`).

### D. Inventario de release

| Archivo | Tamaño | Firma | SHA-256 |
|---|---:|---|---|
| `artemis-tv.apk` | 38,7 MB | Artemis 2026 | `F2D95F...81C8D` |
| `artemis-tv-universal.apk` | 99,5 MB | Artemis 2026 | `5D806B...183C4` |
| `artemis-tv-armeabi-v7a.apk` | 36 MB | Artemis 2026 | `498D0B...84FC9` |
| `artemis-tv-debug.apk` | 41,6 MB | Android Debug | `536C2E...0F648` |

### E. Referencias internas

- `README.md`
- `MEMORIA_ARTEMIS_TV.md`
- `INVESTIGACION_ANDROID_TV.md`
- `MEMORIA_ARTEMIS.md`
- `decoder-errata.txt`
- `Release/LEEME_APK_TV.txt`

---

**Conclusión:** Artemis TV es un fork funcional y bien documentado, con un trabajo de UX TV notable y una base de vídeo validada. No está listo para crecer ni para un mantenimiento despreocupado: primero hay que cerrar los gates (tests/lint), corregir la máquina de estados de sesión y las fugas de lifecycle, y ordenar la configuración. La buena noticia es que **no hace falta reescribir**: con las fases 0 y 1 se elimina la mayor parte del riesgo; la fase 2 convierte el proyecto en algo mantenible a largo plazo.

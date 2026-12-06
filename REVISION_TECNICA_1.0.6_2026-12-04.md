# Revisión técnica completa — Artemis TV 1.0.6-TV

> **Documento histórico de 1.0.6-TV.** La release actual es **v1.0.7-TV**
> (`versionCode 8`, release ID `471201259`). El rediseño de la interfaz de PC y
> el submenú de energía llegaron en 1.0.7. Los hallazgos de esta revisión sobre
> las variantes universal/armeabi obsoletas quedaron resueltos: las cuatro
> variantes de 1.0.7 están en `versionCode 8`. Estado vigente en
> [`README.md`](README.md), [`MEMORIA_ARTEMIS_TV.md`](MEMORIA_ARTEMIS_TV.md) y
> [`CHANGELOG.md`](CHANGELOG.md).

**Proyecto:** `E:\ProyectoProgramacion\apolo_V2026\artemis_android_tv`  
**Árbol revisado:** `main`, HEAD `9a71324` (`Docs: record 1.0.5-TV release`) + cambios locales sin commit de **1.0.6-TV**  
**Fecha:** 2026-12-04  
**Alcance:** build, tests, lint, APK/signing, arquitectura, ciclo de vida, concurrencia, seguridad, vídeo/MediaCodec, entrada/DualSense, TV/UX, localización, release y documentación.  
**Método:** lectura del árbol completo, ejecución real de los gates, inspección del manifiesto fusionado y de los APK con `aapt2`/`apksigner`, revisión del código nuevo de 1.0.6 y contraste del protocolo DualSense con `hid-playstation`/`dualsensectl`.  
**Cambios realizados:** ninguno en el código de la aplicación **durante la revisión original**.  
> **Actualización post-remediación (2026-12-04):** se corrigieron P0-01, P0-02, P1-01, P1-02, P1-03 y los P2 de concurrencia, permisos, AppView/AddComputer, watchdog C2, TvChannelHelper, FileProvider, WebView, perfiles y localización del aviso DualSense. Gates finales: **69 tests, 0 fallos; lint 0 errores (388 warnings)**, cuatro APK `versionCode 7` firmadas y verificadas. El detalle de la verificación final está al final de este documento y en `CHANGELOG.md`.

---

## 1. Resumen ejecutivo

La base sigue siendo sólida y las correcciones de 1.0.5 (foco D-pad, área segura, overscan, perfiles y localización) están presentes. En la revisión inicial, los **67 tests pasaban**, el build release terminaba correctamente y las APK arm64/debug estaban firmadas con v1/v2; sin embargo, **el gate de lint estaba en rojo** y la matriz de artefactos de `Release/` estaba mezclada: **arm64 y debug eran 1.0.6, mientras universal y armeabi-v7a seguían siendo 1.0.5**. La actualización post-remediación corrigió ambos puntos.

En la revisión inicial, los cambios de 1.0.6 introducían dos regresiones de alto impacto potencial:

1. El permiso `BLUETOOTH_CONNECT` hace que Android trate `android.hardware.bluetooth` como **feature obligatoria**. Una TV/box sin Bluetooth puede rechazar la instalación, incluidas las variantes de compatibilidad.
2. El “fix Amlogic” omite **todas** las extensiones low-latency en HEVC para cualquier decoder `omx.amlogic`/`c2.amlogic`. El propio código documenta que el **Fire TV 3 necesita `vdec-lowlatency`** para producir imagen; el cambio puede devolver la pantalla negra a esos dispositivos.

### Veredicto

| Dimensión | Valoración inicial → tras la remediación |
|---|---|
| Funcionalidad principal / base Moonlight | Buena → sin cambios en el pipeline |
| Tests unitarios | 67 pasan, cobertura concentrada → **69 pasan**; falta cobertura instrumentada de streaming |
| Lint / CI | **No apto**: 4 errores → **0 errores** (388 warnings) |
| Build release / firma | arm64/debug correctos, matriz incompleta → **4/4 APK 1.0.6**, firmadas y verificadas |
| Código nuevo DualSense | Protocolo correcto; permisos/fallback mejorables → **corregido y traducido** |
| Vídeo Amlogic | Riesgo de regresión en Fire TV 3 → **acotado a `c2.amlogic`**; pendiente validación física |
| Seguridad | Base razonable; downgrade HTTP, componentes exportados y WebView → **FileProvider/WebView/backup endurecidos**; TLS pendiente |
| Documentación/release | Artefactos y afirmaciones desalineados → **documentación y hashes alineados** |

En la revisión inicial la recomendación era **no publicar 1.0.6** hasta corregir P0-01, P0-02, P1-01 y validar P1-02. Tras la remediación esos cuatro gates están cerrados; queda la validación física en TV.

---

## 2. Gates ejecutados

### 2.1 Tests

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:testNonRoot_gameDebugUnitTest --no-daemon
```

Resultado de la revisión inicial: **67 tests, 0 fallos, 0 errores, 0 omitidos** en 14 suites. Tras añadir dos casos de secuencia/flags, el estado final es **69 tests**.

| Suite | Tests |
|---|---:|
| `StartupCrashTest` | 14 |
| `StartupTest` | 11 |
| `SimpleStartupTest` | 7 |
| `TvSafeAreaTest` | 7 |
| `ProfilesManagerTest` | 5 |
| `DualSenseBluetoothTriggerSenderTest` | 4 |
| `ProfilesActivityUiTest` | 3 |
| `ProfilesNavigationTest` | 3 |
| `ProfilesOverlayTest` | 2 |
| `OverlayPreferencesTest` | 3 |
| `PreferenceConfigurationRobustnessTest` | 3 |
| `PosterContentProviderTest` | 2 |
| `StreamViewCommitTextTest` | 2 |
| `LayoutInflationTest` | 1 |

### 2.2 Lint: fallaba en la revisión inicial — ✅ corregido

```powershell
.\gradlew.bat :app:lintNonRoot_gameDebug --no-daemon
```

Resultado en la revisión inicial: **4 errores, 390 warnings**. La tarea terminaba en `BUILD FAILED`. El informe completo está en `app/build/reports/lint-results-nonRoot_gameDebug.html` y en `app/build/intermediates/lint_intermediate_text_report/nonRoot_gameDebug/lintReportNonRoot_gameDebug/lint-results-nonRoot_gameDebug.txt`.

Errores:

| Fichero:línea | Issue | Código |
|---|---|---|
| `DualSenseBluetoothTriggerSender.java:267` | `MissingPermission` | `device.getName()` |
| `DualSenseBluetoothTriggerSender.java:272` | `MissingPermission` | `device.getBluetoothClass()` |
| `DualSenseBluetoothTriggerSender.java:273` | `MissingPermission` | `device.getBluetoothClass().getDeviceClass()` |
| `DualSenseBluetoothTriggerSender.java:343` | `NewApi` | `HiddenApiBypass.getDeclaredMethods(type)` (API 28; minSdk 21) |

Los tres `MissingPermission` son **falsos positivos parciales** porque `send()` comprueba `needsPermission()` antes de llegar a `connectedDualSenses()`, pero lint no puede inferirlo. El `NewApi` es un falso positivo de ejecución porque `send()` retorna antes de API 28, pero lint exige un guard explícito o anotación. Aun siendo falsos positivos, **el gate está roto**.

> `assembleNonRoot_gameRelease` sí termina correctamente porque `lintVital` solo ejecuta los issues fatales y no incluye estos dos checks. Eso no equivale a “lint 0 errores”.

### 2.3 Build release, firma e integridad

```powershell
.\gradlew.bat :app:assembleNonRoot_gameRelease --no-daemon
```

Resultado: **BUILD SUCCESSFUL**; R8, `lintVital`, empaquetado y `exportArtemisReleaseApks` correctos. La tarea se reutilizó de una compilación previa (`UP-TO-DATE`), por lo que no se regeneraron artefactos que ya existían.

Firma verificada con `apksigner`:

| APK | Firma v1 | Firma v2 | Certificado |
|---|---|---|---|
| `artemis-tv.apk` | ✅ | ✅ | `CN=Artemis 2026` |
| `artemis-tv-universal.apk` | ✅ | ✅ | `CN=Artemis 2026` |
| `artemis-tv-armeabi-v7a.apk` | ✅ | ✅ | `CN=Artemis 2026` |
| `artemis-tv-debug.apk` | ✅ | ✅ | `CN=Android Debug` |

`SHA256SUMS.txt` coincide con los cuatro ficheros actuales. **El problema no son los hashes: es que dos APK son de una versión anterior.**

### 2.4 Inventario de `Release/` en la revisión inicial (corregido después)

| APK | versionName | versionCode | ABI | Leanback | Tamaño | Estado |
|---|---:|---:|---|---|---:|---|
| `artemis-tv.apk` | **1.0.6-TV** | **7** | arm64-v8a | Obligatorio | 40.469.490 B | Correcto |
| `artemis-tv-debug.apk` | **1.0.6-TV** | **7** | arm64-v8a | — | 51.324.752 B | Correcto |
| `artemis-tv-universal.apk` | **1.0.5-TV** | **6** | todas | No obligatorio | 104.275.884 B | **Obsoleto** |
| `artemis-tv-armeabi-v7a.apk` | **1.0.5-TV** | **6** | armeabi-v7a | No obligatorio | 37.665.895 B | **Obsoleto** |

`Release/LEEME_APK_TV.txt` declara `versionCode 7` y “1.0.6-TV” para el conjunto, pero universal y armeabi-v7a siguen siendo 1.0.5. Un usuario que necesite la variante universal por incompatibilidad de instalación recibirá **la versión anterior, sin los cambios de 1.0.6**.

---

## 3. Arquitectura y métricas

| Métrica | Valor |
|---|---:|
| Ficheros Java | 156 |
| Líneas Java | ~39.881 |
| Clases más grandes | `Game` 4.006; `ControllerHandler` 3.169; `MediaCodecDecoderRenderer` 2.120; `PcView` 1.050; `MediaCodecHelper` 1.035; `KeyMapper` 1.021; `Stereo3DRenderer` 1.010; `StreamSettings` 991 |
| Tests JVM | 67 |
| Tests instrumentados | **0** (no existe `app/src/androidTest`) |
| Gradle / AGP | Gradle 9.7.1 / AGP 9.4.0 |
| JDK usado | Android Studio JBR 25.0.4 (source/target 17) |
| SDK | compileSdk 37, targetSdk 36, minSdk 21 |
| Dependencias principales | OkHttp 5.5.0, BouncyCastle 1.85.x, Gson 2.13.1, jMDNS 3.6.3, LiteRT 1.4.0, OpenCV 4.12.0, HiddenApiBypass 6.2 |

La arquitectura sigue siendo la de Moonlight/Artemis con una capa TV encima. `Game`, `ControllerHandler` y `MediaCodecDecoderRenderer` concentran demasiadas responsabilidades y son los puntos donde se acumulan los riesgos de concurrencia y ciclo de vida. No es un problema nuevo, pero explica por qué los hallazgos P2 se repiten en esas clases.

---

## 4. Hallazgos priorizados

Severidades: **P0** bloquea gate/release; **P1** alto, puede romper instalación o streaming; **P2** medio, corrección/rendimiento/seguridad o deuda relevante; **P3** bajo/higiene.

### P0-01 — El gate de lint está en rojo — ✅ Corregido

**Evidencia inicial:** 4 errores en `DualSenseBluetoothTriggerSender.java` (ver §2.2); `lintNonRoot_gameDebug` terminaba en `BUILD FAILED`. Corregido con `@SuppressLint("MissingPermission")` y el guard de API 28 para `HiddenApiBypass`.

**Impacto:** el CI de `.github/workflows/android.yml` ejecuta lint después de tests y antes del APK debug; el pipeline queda rojo. Además, `Release/LEEME_APK_TV.txt` afirma “lint sin errores”, lo que no es cierto.

**Recomendación:**
- Añadir `@SuppressLint("MissingPermission")` a `connectedDualSenses()` con un comentario que documente el gate de `send()`, o envolver cada llamada sensible en `try/catch (SecurityException)`.
- Anotar/guardar `HiddenApiBypass.getDeclaredMethods` con `@RequiresApi(28)` o moverlo dentro de un `if (Build.VERSION.SDK_INT >= P)`.
- Repetir `lintNonRoot_gameDebug` y no publicar hasta 0 errores.

**Esfuerzo:** 1–2 horas.

### P0-02 — Matriz de APK 1.0.6 incompleta y silenciosamente mezclada — ✅ Corregido

**Evidencia:** tabla §2.4; `artemis-tv-universal.apk` y `artemis-tv-armeabi-v7a.apk` son `versionCode 6 / 1.0.5-TV`. `app/build.gradle:195-217` solo exporta `*-arm64-v8a-*.apk`; las variantes universal/32 bits se copian a mano. `Release/SHA256SUMS.txt` y `Release/LEEME_APK_TV.txt` se actualizaron como si todo fuera 1.0.6.

**Impacto:** el usuario que más necesita la variante universal (TV que rechaza el APK Leanback) recibe 1.0.5. Además, los hashes publicados son válidos para artefactos equivocados: se pierde la trazabilidad de release.

**Recomendación:**
- Recompilar universal con `-PuniversalApk -PcompatSideload` y armeabi con `-PcompatSideload`.
- Añadir tareas de exportación para las tres variantes o un script de release que valide `versionCode`, `versionName`, ABI y firma.
- Regenerar `SHA256SUMS.txt` y `LEEME_APK_TV.txt` solo después de esa validación.

**Esfuerzo:** 1–2 horas + validación.

### P1-01 — `BLUETOOTH_CONNECT` convierte Bluetooth en hardware obligatorio — ✅ Corregido

**Evidencia:** `AndroidManifest.xml:7-9` añade `BLUETOOTH`, `BLUETOOTH_ADMIN` y `BLUETOOTH_CONNECT`. El manifiesto fusionado de `artemis-tv.apk` contiene:

```text
uses-feature: name='android.hardware.bluetooth'
uses-implied-feature: name='android.hardware.bluetooth' reason='requested BLUETOOTH/BLUETOOTH_ADMIN and targetSdkVersion > 4'
```

Lint lo marca como `PermissionImpliesUnsupportedHardware` en `AndroidManifest.xml:7` y `:8`.

**Impacto:** Android puede filtrar o rechazar la instalación en TVs/boxes sin Bluetooth, que son un segmento real de Android TV (especialmente boxes Ethernet/IR). Es una regresión de compatibilidad introducida por una función **experimental** de gatillos DualSense. También contradice la estrategia de variantes `universal`/`armeabi-v7a`, pensadas precisamente para instalaciones problemáticas.

**Recomendación:**

```xml
<uses-feature
    android:name="android.hardware.bluetooth"
    android:required="false" />
```

Mantener las permissions; la app ya comprueba `BluetoothManager`/`adapter` y degrada a `UNSUPPORTED`. Verificar con `aapt2 dump badging` que la feature quede como `not-required`.

**Esfuerzo:** 15 minutos + verificación.

### P1-02 — El “fix Amlogic” puede devolver la pantalla negra al Fire TV 3 — ✅ Corregido

**Evidencia:** `MediaCodecHelper.java:543-555` hace un early-return para **cualquier** decoder HEVC `omx.amlogic`/`c2.amlogic`:

```java
if (isAmlogicHevcDecoder(videoFormat, decoderInfo)) {
    if (tryNumber == 0 && SDK >= M) {
        videoFormat.setInteger(MediaFormat.KEY_PRIORITY, 0);
        return true;
    }
    return false;
}
```

Eso ocurre **antes** de `vdec-lowlatency`. Sin embargo, el propio fichero documenta en `:355-358` que el Fire TV 3 **necesita** `vdec-lowlatency` o “never produces any output frames”, y en `:588-597` que esa opción está plumbed para Amazon Amlogic. La lista `whitelistedHevcDecoders.add("omx.amlogic")` de `:358` confirma que el Fire TV 3 está contemplado.

**Impacto:** regresión potencial de pantalla negra/slideshow en Fire TV 3 y otros Amlogic antiguos. El fix actual es correcto para Mi Box S 2.ª gen/Xiaomi TV Stick/Onn 4K/Chromecast 4K, pero demasiado amplio.

**Recomendación:**
- Limitar el skip a los dispositivos/decoders confirmados problemáticos (`c2.amlogic` y/o `Build.MODEL`/`Build.DEVICE` concretos), o
- conservar `vdec-lowlatency` para `omx.amlogic`/Fire OS y omitir solo `low-latency`/`vendor.low-latency.enable`, o
- exponer un ajuste “Amlogic HEVC safe mode” y documentarlo.
- Añadir una prueba manual obligatoria en Fire TV 3 antes de publicar.

**Esfuerzo:** 2–4 horas + prueba física.

### P1-03 — La protección de firma release no cubre `assemble`/`build` — ✅ Corregido

**Evidencia:** `app/build.gradle:13-20` solo falla si el nombre de alguna tarea solicitada contiene `"release"`. `gradlew assemble` o `gradlew build` no contienen ese texto, pero Gradle puede construir la variante release; sin `keystore.properties`, `signingConfig` no se aplica y se genera un APK sin firmar.

**Impacto:** un desarrollador/CI puede producir un release no firmado pensando que el guard lo impide. El `exportArtemisReleaseApks` solo se engancha a `assembleNonRoot_gameRelease`, pero el APK queda en `app/build/outputs` y puede publicarse por error.

**Recomendación:** mover la comprobación a `gradle.taskGraph.whenReady` y fallar si el grafo incluye cualquier tarea de la variante release y no hay keystore, salvo `-PallowUnsignedRelease`. Validar también que `signingConfig` no sea null antes de `packageRelease`.

**Esfuerzo:** 1–2 horas.

### P2-01 — Los contextos USB “consumen” el efecto adaptativo aunque el driver no lo implemente — ✅ Corregido

**Evidencia:** `ControllerHandler.java:2323-2332` recorre `usbDeviceContexts`, llama a `deviceContext.device.setAdaptiveTriggers(...)` y pone `applied = true` **sin importar** el resultado. `AbstractController.java:87-96` define el método como `void` y su implementación por defecto es un no-op. Ningún driver actual lo sobrescribe.

**Impacto:** si en el futuro se añade un DualSense por USB o un driver que no implemente la ruta, el efecto se da por aplicado y **nunca se intenta la ruta Bluetooth**. Hoy el impacto es limitado porque el `UsbDriverService` solo reclama Xbox/ProCon, pero el diseño es frágil y contradice el comentario del propio método.

**Recomendación:** cambiar la firma a `boolean setAdaptiveTriggers(...)`, devolver `true` solo cuando el driver lo haya enviado, y usar `applied` con ese resultado. Añadir un test de contrato para el driver.

**Esfuerzo:** 1–2 horas.

### P2-02 — Denegar `BLUETOOTH_CONNECT` deja los efectos adaptativos en silencio — ✅ Corregido

**Evidencia:** `ControllerHandler.java:2336-2339`:

```java
if (dualSenseTriggerSender.needsPermission()) {
    requestBluetoothPermission();
    return;
}
```

`requestBluetoothPermission()` (`:2386-2399`) solo lanza la petición una vez (`bluetoothPermissionRequested`). No hay `onRequestPermissionsResult` en `Game` ni un mensaje posterior si el usuario deniega. En la siguiente recepción se vuelve a hacer `return` sin llegar a `send()` ni al toast.

**Impacto:** en Android 12+, si el usuario deniega “Dispositivos cercanos”, la función experimental queda muda: no hay efectos, tampoco aviso, y el usuario no sabe que debe conceder el permiso. Es un fallo de UX/observabilidad, no de protocolo.

**Recomendación:** manejar el resultado del permiso en `Game`/`ControllerHandler`; si se deniega, mostrar el toast una vez y dejar de intentarlo, o mantener un estado `PERMISSION_DENIED` visible en logs. Documentar que la ruta requiere “Nearby devices”.

**Esfuerzo:** 2–3 horas.

### P2-03 — Concurrencia en `ControllerHandler` entre el hilo JNI y el hilo principal — ✅ Corregido

**Evidencia:** `stopped` es un `boolean` no volátil (`:136`) y se lee desde `handleRumble()`/`handleSetAdaptiveTriggers()` en el hilo de callbacks JNI. `inputDeviceContexts` y `usbDeviceContexts` son `SparseArray` no seguros para acceso concurrente; `onInputDeviceRemoved()` (`:249-256`) y `onInputDeviceChanged()` (`:261-280`) los modifican en el hilo de input/UI, mientras los callbacks los recorren. El nuevo `handleSetAdaptiveTriggers` añade otra ruta que hace lo mismo.

**Impacto:** carrera de datos real, con riesgo de `ArrayIndexOutOfBoundsException`, contextos destruidos usados después de `stop()` o envío de HID tras cerrar la sesión. La ventana es pequeña, pero crece con mandos Bluetooth/USB y cambios de dispositivo en caliente.

**Recomendación:** hacer `stopped` `volatile`; serializar los callbacks de rumble/trigger en un handler de fondo ya existente (`backgroundThreadHandler`) o tomar una instantánea de los contextos bajo lock; no iterar `SparseArray` desde el hilo JNI.

**Esfuerzo:** 4–8 horas + pruebas.

### P2-04 — `AppView` cierra diálogos/spinner desde el hilo del poller — ✅ Corregido

**Evidencia:** `AppView.notifyComputerUpdated()` se ejecuta en el hilo de `ApplistPoller`; al cargar la lista llama a `onAppListLoaded()` (`:304-307`). `onAppListLoaded()` (`:609-616`) hace `appListTimeoutDialog.dismiss()` y `appListTimeoutDialog = null`; `blockingLoadSpinner.dismiss()` se hace en `:309-311`. Ninguno de esos accesos está dentro de `runOnUiThread`. Además, `stopComputerUpdates()` puede dejar el hilo del poller terminando en segundo plano mientras la Activity se pausa/destruye.

**Impacto:** `CalledFromWrongThreadException`, carreras con `onDestroy()` o un diálogo que queda visible. Es un fallo intermitente típico de TV box con poca RAM.

**Recomendación:** agrupar todos los cambios de UI de `notifyComputerUpdated()` en un único `runOnUiThread`; comprobar `isFinishing()/isDestroyed()`; hacer `appListLoaded` volátil o moverlo al hilo UI; cancelar/ignorar callbacks tras `onPause`.

**Esfuerzo:** 3–5 horas.

### P2-05 — `AddComputerManually` puede bloquear el hilo principal al salir — ✅ Corregido

**Evidencia:** `AddComputerManually.java:244-261` llama a `addThread.join()` **sin timeout** desde `onDestroy()` y desde `onServiceDisconnected()`. `doAddPc()` ejecuta I/O HTTP (`managerBinder.addComputerBlocking`) con timeouts de varios segundos.

**Impacto:** ANR al cerrar la pantalla de añadir PC si el host no responde. `interrupt()` no cancela necesariamente una conexión OkHttp en curso.

**Recomendación:** `join(1000)` con fallback, no bloquear el hilo principal, o usar un `ExecutorService` con cancelación; comprobar `isFinishing()` antes de actualizar UI.

**Esfuerzo:** 2–3 horas.

### P2-06 — El watchdog C2 hace `flush()` sin cuarentena de hilos — ✅ Corregido

**Evidencia:** `MediaCodecDecoderRenderer.java:1478-1493` llama a `videoDecoder.flush()` y `setParameters()` desde el hilo renderer cuando no hay salida durante ~1,2 s, sin coordinarse con el hilo de entrada ni con `doCodecRecoveryIfRequired`. `doCodecRecoveryIfRequired` existe precisamente para hacer flush/reset con todos los hilos quiesced.

**Impacto:** en una pausa legítima del host, un decoder lento o un GOP largo, el flush concurrente puede provocar `IllegalStateException`, stutter, artefactos o un estado de decoder inconsistente. Afecta a todos los dispositivos C2, no solo Amlogic.

**Recomendación:** usar el mecanismo de recuperación existente (`CR_RECOVERY_TYPE_FLUSH/RESET`) con quiescencia, o limitar el watchdog a `c2.amlogic`/dispositivos conocidos y a un flag de diagnóstico. Añadir timeout/contador para no repetir flush indefinidamente.

**Esfuerzo:** 1–2 días.

### P2-07 — Downgrade silencioso de TLS a HTTP ante un mismatch de certificado — ⚠️ Pendiente (protocolo)

**Evidencia:** `NvHTTP.getServerInfo()` (`:362-397`) hace pinning y, si detecta `CertificateException`, lanza un 401 sintético y cae a `baseUrlHttp`. El mismo cliente usa HTTP para `pair` y `serverinfo` cuando no hay certificado.

**Impacto:** el protocolo GameStream/Apollo exige HTTP en la fase de descubrimiento/pairing, así que no es un fallo trivial; pero un atacante en la LAN puede forzar el fallback y observar tráfico de pairing. El pinning deja de proteger en ese camino.

**Recomendación:** documentar la limitación; no hacer downgrade automático tras un mismatch de un host ya emparejado, sino ofrecer un flujo explícito de “re-pair” con confirmación. Si se mantiene, registrar el host y el motivo del fallback.

**Esfuerzo:** 1–2 días de diseño.

### P2-08 — `TvChannelHelper` puede lanzar `SecurityException` en lanzadores no estándar — ✅ Corregido

**Evidencia:** `createTvChannel`/`addGameToChannel` capturan `IllegalArgumentException` en insert/update, pero `deleteChannel` (`:179-192`) y `deleteProgram` (`:194-212`) llaman directamente a `ContentResolver.delete`; `getChannelId`/`getProgramId` (`:215-264`) también consultan sin `try/catch`. El propio código documenta HarmonyOS y lanzadores que fingen Leanback.

**Impacto:** al borrar una PC o desinstalar un canal, una TV OEM puede lanzar `SecurityException` y cerrar la app. La función es secundaria, pero el crash es desproporcionado.

**Recomendación:** envolver todas las operaciones de `TvContract` en `try/catch (SecurityException | IllegalArgumentException | SQLiteException)` y devolver `false`/no-op; comprobar `isAndroidTV()` antes.

**Esfuerzo:** 2–3 horas.

### P2-09 — Cobertura de tests insuficiente en el núcleo de streaming — ⚠️ Pendiente

**Evidencia:** 69 tests JVM (67 en la revisión inicial), 0 instrumentados. La mayoría de `StartupTest`/`StartupCrashTest`/`SimpleStartupTest` son smoke tests con aserciones débiles (varios `assertNotNull`), y no hay tests de `Game`, `ControllerHandler`, `NvConnection`, `NvHTTP`, `MediaCodecDecoderRenderer`, `MediaCodecHelper`, `ComputerManagerService` ni del callback JNI de `0x5503`.

**Impacto:** los cambios de vídeo/input/concurrencia no tienen red de seguridad; los fallos aparecen en la TV física. El nuevo test de DualSense valida el layout/CRC, pero no la integración de permisos, fallback ni selección de mando.

**Recomendación:**
- Añadir tests instrumentados (Espresso/UiAutomator) para D-pad, foco, diálogos, perfiles y arranque de `Game`.
- Añadir tests JVM para `ControllerHandler.handleSetAdaptiveTriggers` con mocks, `AbstractController` contract y `NvHTTP` parsing.
- Añadir un golden vector del reporte DualSense generado con `dualsensectl`/`hid-playstation`.
- Ejecutar los tests en CI también para release (con `-PallowUnsignedRelease` si hace falta).

**Esfuerzo:** 3–5 días.

### P2-10 — Visibilidad de `managerBinder` y polling global entre Activities — ⚠️ Parcial

**Evidencia:** `PcView.managerBinder` y `AppView.managerBinder` se asignan en un hilo de `onServiceConnected` y se leen desde UI/binder; no son `volatile`. `ComputerManagerService.onUnbind()` es global y `stopPolling()` llama a `onUnbind(null)`, por lo que un cliente puede detener el polling de otro.

**Impacto:** carreras de visibilidad y callbacks a Activities destruidas en escenarios de ida/vuelta rápida; con una sola Activity suele funcionar, pero es frágil.

**Recomendación:** `volatile`/`AtomicReference` para el binder, modelo de suscripción por cliente en el servicio, y comprobar `isFinishing()/isDestroyed()` en cada callback.

**Esfuerzo:** 1–2 días.

### P2-11 — CI no valida release ni variantes de compatibilidad — ✅ Corregido (release unsigned)

**Evidencia:** `.github/workflows/android.yml` ejecuta tests, lint y `assembleNonRoot_gameDebug`. No ejecuta `assembleNonRoot_gameRelease`, no firma, no comprueba `aapt2 badging` y no valida universal/armeabi. El export automático solo copia arm64 (`app/build.gradle:195-217`).

**Impacto:** exactamente el fallo P0-02 puede pasar CI sin detectarse. La release depende de pasos manuales no verificados.

**Recomendación:** añadir un job de release con `-PallowUnsignedRelease` (o keystore en secrets), `apksigner verify`, `aapt2 dump badging` y comprobación de `versionCode`/ABI de las tres variantes; publicar artefactos solo si todo coincide.

**Esfuerzo:** 1–2 días.

### P2-12 — Documentación y artefactos desalineados — ✅ Corregido

**Evidencia:** `README.md` dice 1.0.6 local y 1.0.5 publicada; `Release/LEEME_APK_TV.txt` declara 1.0.6 y “lint sin errores”; `MEMORIA_ARTEMIS_TV.md` §4.6 conserva hashes de universal/armeabi distintos de los actuales (`5D80…`/`498D…` frente a `7351…`/`F61E…`). Los APK universal/armeabi son 1.0.5.

**Impacto:** el usuario y el mantenedor no pueden saber qué artefacto corresponde a qué fuente. Es un riesgo de soporte y de cadena de suministro.

**Recomendación:** una única tabla de release generada desde el build; no escribir hashes a mano; marcar claramente “1.0.6 local, sin tag” y no afirmar lint 0 hasta que sea cierto.

**Esfuerzo:** 2–3 horas.

### P2-13 — El nuevo texto de error DualSense solo existe en inglés — ✅ Corregido

**Evidencia:** `toast_adaptive_triggers_unsupported` aparece únicamente en `values/strings.xml`; ninguna carpeta `values-*` lo contiene (comprobado en las 30 locales). `TRANSLATIONS.md` y README promocionan 10 idiomas TV.

**Impacto:** el usuario de una TV en español/francés/alemán verá el aviso en inglés justo cuando la función experimental falla. Es menor, pero rompe la promesa de UI TV traducida.

**Recomendación:** añadir la cadena a es/fr/de/it/pt-rBR/ru/zh-rCN/ja/ko/zh-rTW y ejecutar el chequeo de cobertura; o usar un texto más corto y reutilizar una cadena existente.

**Esfuerzo:** 1–2 horas.

---

## 5. Revisión específica del código DualSense 1.0.6

### 5.1 Lo que está bien

El layout del reporte Bluetooth está correcto y coincide con las estructuras públicas de Linux `hid-playstation` y `dualsensectl`:

- Report ID `0x31`, tamaño 78 bytes.
- Byte 1: secuencia en el nibble alto (`seq << 4`), flags en el bajo.
- Byte 2: tag `0x10`.
- Bloque común en offset 3; `right_trigger` en offset 13 y `left_trigger` en offset 24 (offset 10/21 dentro del bloque común).
- CRC-32 con semilla `0xA2` sobre los primeros 74 bytes, little-endian al final.
- Modos documentados; modos desconocidos se convierten a `0x05` (off).

El test `DualSenseBluetoothTriggerSenderTest` cubre ambos bloques, CRC, bloque único y modos desconocidos. Es una base correcta para la parte más delicada.

### 5.2 Riesgos de integración

| Riesgo | Detalle | Mitigación |
|---|---|---|
| Identificación del mando | `connectedDualSenses()` usa nombre “dualsense”, dirección extraída de `InputDevice.toString()/getDescriptor()` o “un único HID”. Si Android lo llama “Wireless Controller” y hay más de un gamepad, no encuentra el mando. | Mapear por dirección Bluetooth real (API oculta/`BluetoothDevice`) o por `InputDevice` descriptor; permitir selección explícita; documentar la limitación de múltiples DualSense. |
| Múltiples DualSense | Si hay dos, devuelve `UNSUPPORTED` para ambos. | Asociar por número de controlador/orden de conexión; probar dos mandos. |
| Permiso denegado | No hay `onRequestPermissionsResult`; se pierde silenciosamente. | Ver P2-02. |
| Contexto USB | `applied=true` sin retorno del driver. | Ver P2-01. |
| Hilos | `send()` se llama desde JNI; `close()` y `stop()` desde UI. | Serializar en un handler; `stopped` volátil. |
| Logs | `handleSetAdaptiveTriggers` hace `LimeLog.info` por cada evento. | Loguear solo cambios/errores o en debug. |
| Validación física | No hay evidencia de prueba en TV real; `README` la declara pendiente. | Completar checklist §8 antes de publicar. |

### 5.3 Recomendación de diseño

Separar la ruta en dos responsabilidades:

1. **Resolución de mando**: identificar el `InputDevice`/`BluetoothDevice` correcto y mantener un mapa `controllerNumber -> HID device`.
2. **Transporte HID**: enviar el reporte, cachear el proxy y el último efecto, con un único hilo consumidor y reintento limitado.

Así se evita que la lógica de protocolo (CRC/layout) dependa de heurísticas de nombre y de la concurrencia de JNI.

---

## 6. Revisión específica de vídeo/Amlogic

### 6.1 Fix actual

`setDecoderLowLatencyOptions()` omite todas las opciones low-latency para HEVC en `omx.amlogic`/`c2.amlogic`, dejando solo `KEY_PRIORITY=0`. El objetivo es evitar el black screen/slideshow de Mi Box S 2.ª gen, Xiaomi TV Stick, Onn 4K y Chromecast 4K. Para esos dispositivos el enfoque es razonable.

### 6.2 Regresión

El mismo `setDecoderLowLatencyOptions()` contiene la evidencia de que el Fire TV 3 necesita `vdec-lowlatency` para producir frames. El early-return hace que ese dispositivo nunca reciba la opción. La combinación:

- `whitelistedHevcDecoders.add("omx.amlogic")` para Amazon (Fire TV 3 incluido).
- `refFrameInvalidationHevcPrefixes` para Amlogic en API >= O.
- early-return que elimina `vdec-lowlatency` para todo Amlogic HEVC.

es una receta para una regresión de pantalla negra en Fire TV 3/Cube 1.

### 6.3 Recomendación

No aplicar el skip por prefijo de decoder. Opciones, de menos a más invasiva:

1. Skip solo para `c2.amlogic` (coincide con el README actual).
2. Skip solo para una lista de `Build.MODEL`/`Build.DEVICE` confirmados (`Mi Box S 2nd gen`, `Xiaomi TV Stick`, `Onn 4K`, `Chromecast 4K`).
3. Mantener `vdec-lowlatency` para `omx.amlogic`/Amazon y omitir solo las extensiones `low-latency`/`vendor.low-latency.enable`.
4. Añadir un ajuste de usuario “Amlogic HEVC safe mode” para que el usuario pueda desactivar el workaround si su TV funciona.

Cualquiera de las cuatro requiere una prueba real en Fire TV 3 o, si no está disponible, una nota de regresión y un test manual documentado.

---

## 7. Seguridad

### 7.1 Controles positivos

- TLS con **pinning** del certificado del host en `NvHTTP` (`:141-177`), con validación de hostname.
- `android:allowBackup="false"` en el manifiesto.
- `PosterContentProvider` valida UUID y `appId`, canonicaliza y comprueba que el fichero esté dentro de `cacheDir/boxart` (`:59-85`).
- `FileProvider` no exportado y con `grantUriPermissions`.
- `PendingIntent` de la pantalla secundaria con `FLAG_IMMUTABLE` (`ExternalDisplayControlActivity:558`).
- `POST_NOTIFICATIONS` declarado y solicitado con `onRequestPermissionsResult`.
- Uso de `SecureRandom` para PIN, UID y claves.
- `android:gwpAsanMode` y `allowBackup` no introducen secretos; la clave privada está en `filesDir`, no en backup.

### 7.2 Riesgos y hardening

| Riesgo | Evidencia | Recomendación |
|---|---|---|
| Cleartext global | `network_security_config.xml:3` permite HTTP a cualquier host | Necesario para GameStream; documentarlo. Valorar `domain-config` para hosts conocidos o un flag de “modo compatible”. |
| Downgrade TLS→HTTP | `NvHTTP:362-397` | Ver P2-07. |
| WebView con JS | `HelpActivity:66` y `loadUrl(getIntent().getData())` | Desactivar JS si la página no lo necesita; validar que la URL sea `https` y de dominios propios; considerar Custom Tabs. |
| FileProvider demasiado amplio | `provider_file_paths.xml` expone `external-path`, `files-path`, `cache-path` completos | Reducir a las rutas que realmente se comparten (`cache/boxart`, export de `.art`). |
| Provider exportado | `AndroidManifest.xml:73-78` | Es solo lectura y valida rutas; si el launcher no lo necesita, `exported=false` o permiso de firma. |
| Deep links exportados | `ShortcutTrampoline`, `AddComputerManually`, `PcView` | Mantener, pero validar UUIDs (ya se hace) y evitar auto-pair sin confirmación; documentar el vector. |
| Hidden API | `DualSenseBluetoothTriggerSender` | Es experimental y depende de APIs ocultas; mantener el fallback y el aviso, y no prometer soporte universal. |

---

## 8. Ciclo de vida y concurrencia (resumen)

| Área | Riesgo | Evidencia |
|---|---|---|
| `ControllerHandler` | `stopped` no volátil; SparseArrays compartidos | `:136`, `:249-280`, `:2304-2330` |
| `AppView` | UI desde hilo de poller; diálogos/spinner | `:243-317`, `:609-616` |
| `AddComputerManually` | `join()` sin timeout en main | `:244-261` |
| `Game`/`NvConnection` | Parada asíncrona correcta, pero sin `join` final | `Game:3623-3668`, `NvConnection:95-113` |
| `MediaCodecDecoderRenderer` | Watchdog flush sin quiescencia | `:1478-1493` |
| `PcView`/`AppView` | `managerBinder` sin visibilidad; polling global | `PcView:93`, `AppView:113-115`, `ComputerManagerService:286-288` |
| `ProfilesManager` | Guardado atómico correcto; escritura en hilo llamante | `:107-154`, `:283-288` |

---

## 9. Build, dependencias y release

### 9.1 Puntos correctos

- Release con R8, `lintVital`, firma v1/v2 y `apksigner` correctos.
- `keystore.properties` y `local.properties` están en `.gitignore`.
- `SHA256SUMS.txt` coincide con los cuatro APK actuales.
- `hiddenapibypass` está incluido en `THIRD_PARTY_NOTICES.md`.
- No se han encontrado advisories OSV para las coordenadas Maven consultadas (consulta del 2026-12-04): OkHttp 5.5.0, BouncyCastle 1.85.x, Gson 2.13.1, jMDNS 3.6.3, OpenCV 4.12.0, LiteRT 1.4.0, JCodec 0.2.5, HiddenApiBypass 6.2, Material 1.13.0, AppCompat 1.7.1.

### 9.2 Deuda

- `bcprov-jdk18on:1.85.2` + `bcpkix-jdk18on:1.85`: alinear versiones.
- `jcodec:0.2.5` es antiguo; solo se usa para SPS/VUI, pero conviene revisar.
- `applyExtraVendorOptions()` no se usa (`MediaCodecHelper:1181-1213`).
- `Release/*.apk` versionados en Git: el repositorio crece y mezcla binarios con fuente. Ya estaba en la auditoría anterior; sigue vigente.
- `app/build.gradle` no fija un `baseline` de lint; los 388 warnings actuales no se están gestionando por categorías.

---

## 10. TV/UX y localización

### 10.1 Lo que está bien

- `TvGridView` corrige ARRIBA desde la primera fila del adapter, no desde la primera visible.
- `PcView`/`AppView` tienen fila de acciones enfocable; `AppView` ya no depende solo de la toolbar.
- `EditProfileActivity` tiene botones Guardar/Cancelar/Renombrar enfocables, además del menú.
- Overscan de UI al 5 % del panel con mínimo 24 dp; overscan de stream configurable 0–5 % con 2 % por defecto en TV.
- `UiHelper.notifyNewRootView` tolera raíz nula y cubre Leanback sin `UI_MODE_TYPE_TELEVISION`.
- Diálogos con A/B y lista con OK/Enter; no se abren menús en key-up del long press.
- `ProfilesAdapter` lee el perfil activo en el clic, no en el bind.

### 10.2 Pendientes

| Punto | Evidencia | Recomendación |
|---|---|---|
| Ajustes sin cabecera TV | `activity_stream_settings.xml` es un contenedor vacío; no hay título ni pista de Atrás | Añadir `MaterialToolbar` con título y flecha, o una barra de pista como en `PcView`/`AppView`. |
| Selector de preferencias | Lista AndroidX por defecto | Aplicar `tv_dialog_selector` al `ListView` del `PreferenceFragmentCompat` para mantener la identidad ámbar. |
| Texto DualSense sin traducir | Solo `values/strings.xml` | ✅ Corregido en 10 locales (ver P2-13). |
| Cobertura de locales | 30 carpetas, pero varias por debajo del 50 % (es 347/733; fr 603/733; ru 695/733; zh-rCN 696/733; zh-rTW 702/733) | Completar las cadenas de Ajustes avanzados; mantener `MissingTranslation` desactivado solo con un plan. |
| Textos hardcodeados | 78 `HardcodedText`, 9 `Typos` | Limpiar `layout_axixi_keyboard.xml` y cadenas de depuración. |
| Orientación fija | Lint `DiscouragedApi` en Android 16 | Aceptable para TV, pero documentar que Android 16 puede ignorar `screenOrientation`. |

---

## 11. Plan de remediación: aplicado y trabajo restante

> **Estado:** las fases 0 y 1 se completaron. De la fase 2 se aplicaron el watchdog C2, el endurecimiento de `TvChannelHelper`/WebView/FileProvider y el CI de release; los tests instrumentados siguen pendientes. La fase 3 es trabajo continuo.

### Fase 0 — Antes de publicar 1.0.6 (completada)

1. Corregir los 4 errores de lint y volver a ejecutar `lintNonRoot_gameDebug`.
2. Añadir `<uses-feature android:name="android.hardware.bluetooth" android:required="false" />`.
3. Recompilar universal y armeabi; regenerar hashes y `LEEME`; verificar `versionCode`/ABI con `aapt2`.
4. Validar el fix Amlogic en Fire TV 3 o limitarlo a los dispositivos confirmados.
5. Corregir la afirmación “lint sin errores” de la documentación.

### Fase 1 — 1–3 días (completada)

1. `AbstractController.setAdaptiveTriggers` → `boolean` y fallback correcto.
2. `onRequestPermissionsResult` + estado de permiso denegado.
3. `stopped` volátil y serialización de callbacks de input.
4. `AppView` UI al hilo principal; `AddComputerManually` join con timeout.
5. Guard de firma release en `taskGraph`.

### Fase 2 — 1–2 semanas (parcial)

1. Tests instrumentados de D-pad y `Game`.
2. Tests de contrato de `ControllerHandler`/`AbstractController`.
3. Golden vector DualSense y prueba de dos mandos.
4. Watchdog C2 con quiescencia.
5. Endurecer `TvChannelHelper`, WebView y FileProvider.
6. CI de release + validación de la matriz de APK.

### Fase 3 — continuo

1. Reducir warnings de lint por categorías (no baseline global).
2. Alinear BouncyCastle; revisar JCodec.
3. Extraer `Game` (conexión/ciclo de vida), `ControllerHandler` (mapeo) y `MediaCodecDecoderRenderer` (pacing) para reducir el tamaño de las clases.
4. Mantener un SBOM y revisar dependencias en cada release.

---

## 12. Checklist de validación física pendiente

- [ ] Instalar `artemis-tv.apk`, `artemis-tv-universal.apk` y `artemis-tv-armeabi-v7a.apk`; comprobar `versionName`/`versionCode` en Ajustes.
- [ ] TV sin Bluetooth: verificar que la instalación no se rechaza por `android.hardware.bluetooth`.
- [ ] HEVC en Mi Box S 2.ª gen, Xiaomi TV Stick, Onn 4K y Chromecast 4K.
- [ ] HEVC en Fire TV 3/Cube 1 (regresión P1-02).
- [ ] H.264 como fallback en Amlogic.
- [ ] DualSense por Bluetooth: permiso Nearby devices, log `DualSense: Bluetooth trigger path uses ...`, gatillos adaptativos, desconexión/reconexión.
- [ ] DualSense por USB y dos mandos a la vez.
- [ ] Touchpad PS5, botones, ejes y gatillos analógicos.
- [ ] D-pad: toolbar → parrilla → diálogo → Atrás; long press OK; Menú/Y.
- [ ] 4K real, HDR, audio y cambio de resolución/refresh.
- [ ] Overscan 0/2/5 % en la TV física.
- [x] Release: hashes, firma v1/v2 y `aapt2 badging` de las cuatro variantes (verificado en local).

---

## 13. Evidencia de comandos de la revisión inicial

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"

# Tests (revisión inicial: 67/67; final: 69/69)
.\gradlew.bat :app:testNonRoot_gameDebugUnitTest --no-daemon

# Lint (revisión inicial: 4 errores, 390 warnings -> BUILD FAILED; final: 0 errores, 388 warnings)
.\gradlew.bat :app:lintNonRoot_gameDebug --no-daemon

# Release (BUILD SUCCESSFUL)
.\gradlew.bat :app:assembleNonRoot_gameRelease --no-daemon

# Versiones/ABI
aapt2 dump badging Release\artemis-tv.apk
aapt2 dump badging Release\artemis-tv-universal.apk
aapt2 dump badging Release\artemis-tv-armeabi-v7a.apk
aapt2 dump badging Release\artemis-tv-debug.apk

# Firma
apksigner verify --verbose --print-certs Release\artemis-tv.apk
apksigner verify --verbose --print-certs Release\artemis-tv-universal.apk
apksigner verify --verbose --print-certs Release\artemis-tv-armeabi-v7a.apk
apksigner verify --verbose --print-certs Release\artemis-tv-debug.apk

# Integridad
Get-FileHash Release\*.apk -Algorithm SHA256
```

---

## 13.1 Verificación final post-remediación

| Gate | Resultado final |
|---|---|
| `testNonRoot_gameDebugUnitTest` | **69 tests, 0 fallos** |
| `lintNonRoot_gameDebug` | **0 errores**, 388 warnings |
| `assembleNonRoot_gameDebug` | **BUILD SUCCESSFUL** |
| `assembleNonRoot_gameRelease` | **BUILD SUCCESSFUL** (R8 + `lintVital`) |
| Matriz de APK | 4/4 `versionCode 7`, firmas v1/v2 verificadas |
| `android.hardware.bluetooth` | `required=false` en las cuatro variantes |
| Variantes | arm64 con Leanback; universal y armeabi-v7a sin Leanback |

Hashes finales (también en `Release/SHA256SUMS.txt`):

| APK | Tamaño | SHA-256 |
|---|---:|---|
| `artemis-tv.apk` | 40.474.678 B | `1BCE465780EB0DF9605FD238382BAEB2C719B81A417EAAA8DEC8C2BD464D195F` |
| `artemis-tv-universal.apk` | 104.287.853 B | `148274E4EED522658DC325A960708C07176D43B048073E2F6D07BD83F028E8FC` |
| `artemis-tv-armeabi-v7a.apk` | 37.677.007 B | `9E45863F9D3FA93EE3D07FAC10EFEBE9B7A6426ED3BB9B29D0391EF74679A5AB` |
| `artemis-tv-debug.apk` | 53.511.753 B | `4DD0AA9A8ED36D01537B19C38678B5E313CC7C3FF76DC48E56BD7218793C80FA` |

Pendiente después de esta remediación: validación física en TV (HEVC, Fire TV 3, DualSense, touchpad, 4K/audio), decisión de producto sobre el downgrade TLS→HTTP y ampliar la suite con tests instrumentados. El resto de hallazgos P0/P1 y los P2 de código están corregidos.

## 14. Conclusión

Artemis TV 1.0.6 tiene una base funcional buena y el trabajo de 1.0.5 está bien consolidado. Tras la remediación, los cuatro bloqueantes originales están resueltos:

1. **Lint en verde** (P0-01): 0 errores.
2. **Cuatro APK realmente 1.0.6** (P0-02): `versionCode 7`, firmadas y con hashes actualizados.
3. **Bluetooth no obligatorio para instalar** (P1-01): `android.hardware.bluetooth` es `required=false`.
4. **Amlogic sin romper Fire TV 3** (P1-02): el skip se limita a `c2.amlogic`; `omx.amlogic` conserva `vdec-lowlatency`.

También se corrigieron la concurrencia de `ControllerHandler`, el hilo de UI de `AppView`, el `join()` de `AddComputerManually`, el watchdog C2, la ruta de permisos Bluetooth, `TvChannelHelper`, `FileProvider`, `HelpActivity`, el overlay de perfiles y la traducción del aviso DualSense. Quedan como trabajo posterior la validación física, el diseño del downgrade TLS→HTTP y los tests instrumentados.

# Diagnóstico DualSense — gatillos adaptativos y Bluetooth

> **Documento histórico (diagnóstico con 1.0.6-TV).** La release actual es
> **1.0.7-TV**. Este registro se conserva como evidencia técnica de la sesión
> del 2026-12-04 y no describe el estado actual del cliente. Estado vigente en
> [`README.md`](README.md) y [`MEMORIA_ARTEMIS_TV.md`](MEMORIA_ARTEMIS_TV.md).
> Se han redactado identificadores locales (nombres de equipo, MAC Bluetooth y
> rutas de usuario) para su publicación.

**Fecha:** 2026-12-04  
**Equipo:** `DESKTOP-<redactado>` (Windows 11, build 26100)  
**Mando:** Sony DualSense `054C:0CE6` (USB y Bluetooth)  
**Cliente:** Artemis TV 1.0.6-TV en `MiTV-<redactado>`  
**Host:** Apollo 1.0.4 + Apollo HID 0.1.5.4  
**Documento:** registro de la sesión de diagnóstico; no sustituye al informe `REVISION_TECNICA_1.0.6_2026-12-04.md`.

---

## 1. Resumen

Se investigaron dos problemas distintos que se estaban mezclando:

1. **El arco no produce resistencia en el gatillo; produce vibración.**
2. **El DualSense dejó de conectar por Bluetooth al PC** (empareja, la luz parpadea un instante y se apaga; Windows muestra el HID con error).

Conclusión provisional:

- **Gatillo adaptativo:** el juego/emulador está enviando al DualSense el modo **`0x26` (vibración)** y solo un instante de **`0x21` (feedback/resistencia)**. No se ha visto un `0x22` (bow) sostenido. El cliente Artemis TV y el host Apollo están reenviando lo que reciben; el problema está en la lógica/perfil del juego o del emulador, no en el cliente Android.
- **Bluetooth:** el mando empareja a nivel Bluetooth, pero Windows no arranca el perfil HID (`HidBth`, Code 10). La batería está bien (5/10 cargando). Se descartó Apollo HID deshabilitándolo: el fallo continuó. Finalmente se **desinstalaron Apollo HID y libvirtualhid**, se deshabilitaron sus servicios y se eliminaron los HID Bluetooth atascados y los tres mandos viejos (Xbox/PS4/Switch). El sistema queda limpio, sin errores de HID, pendiente de reiniciar y probar el DualSense.

---

## 2. Cadena real del feedback

```text
Juego / emulador
  → DualSense virtual Apollo HID (VID_054C&PID_0CE6)
  → driver Apollo HID (VHF)
  → ApolloInput / host Apollo
  → paquete 0x5503
  → cliente Artemis TV
  → DualSense física (Bluetooth o USB)
```

Puntos importantes:

- El dispositivo virtual se anuncia como **DualSense `054C:0CE6`**, no como DualShock 4.
- El host Apollo recibió bloques adaptativos `0x5503` con `flags 4` y `flags 12`, lo que demuestra que el juego sí está hablando el protocolo DualSense.
- El cliente Artemis TV no descarta el paquete: el JNI lo entrega a Java y `DualSenseBluetoothTriggerSender` lo envía al mando.

---

## 3. Evidencia del gatillo adaptativo

### 3.1 Log del host con el build corregido

Se desplegó temporalmente el host `1.0.4-dirty` (`b0cc5b0b...`) con `min_log_level = verbose` y se capturó el log en vivo.

En el momento de tensar el arco (R2):

```text
19:01:55  Adaptive triggers: 0 :: flags 12 :: left 5 :: right 38
19:01:55  Rumble: 0 :: 0909 :: 0000
19:02:00  Adaptive triggers: 0 :: flags 4 :: left 0 :: right 33
19:02:01  Adaptive triggers: 0 :: flags 12 :: left 5 :: right 38
19:02:01  Rumble: 0 :: 1A1A :: 0000
...
19:02:07  Adaptive triggers: 0 :: flags 4 :: left 0 :: right 5
```

Lectura:

| Valor | Modo | Significado |
|---:|---|---|
| `5` | `0x05` | off |
| `38` decimal | `0x26` | vibración de gatillo |
| `33` decimal | `0x21` | feedback / resistencia continua |

También se verificó que R2 llega al host:

```text
rightTrigger [42] [6A] [B1] [D4] [F0]
```

Es decir, el juego recibe la pulsación y responde con efectos; el efecto dominante es vibración, no resistencia.

### 3.2 Prueba con el mando conectado directamente al PC

Se conectó el DualSense por USB al PC y se monitorizaron sus reportes HID de entrada:

```text
len=64 id=0x01 L2=126 R2=255 status0=0x15 battery=5/10 charge=1
```

- R2 pasa de 0 a 255.
- El byte de estado del gatillo cambia al pulsar (`09/10` en reposo → `19/16/11/10` con R2).
- La batería estaba a 5/10 y cargando; no era un problema de batería.

No se capturó el reporte USB de salida (`0x02`) con un analizador, así que no se puede afirmar al 100 % qué modo exacto manda el juego en PC directo. Para eso haría falta USBPcap/Wireshark o instrumentar el driver.

### 3.3 Conclusión del gatillo

- El juego/emulador está usando **vibración (`0x26`)** como efecto principal del arco.
- Solo manda **feedback (`0x21`)** de forma puntual; no hay un `0x22` (bow) sostenido.
- El cliente Artemis TV y Apollo están reenviando el efecto recibido; no se ha demostrado que lo estén corrompiendo.
- Si el mismo juego en PS5 da resistencia, la diferencia está en el **perfil DualSense del emulador/juego** o en su lógica PS4/PS5, no en el cliente Android.
- Un remapeo `0x26 → 0x21` en el cliente sería un parche de prueba, no una solución correcta para todos los juegos.

---

## 4. Evidencia del fallo Bluetooth

### 4.1 Síntoma

- El mando se empareja.
- La luz se enciende un instante y se apaga.
- Windows muestra `DualSense Wireless Controller` como emparejado, pero el HID no arranca.
- En el Administrador de dispositivos aparecen varios `Dispositivo HID de Bluetooth` con triángulo amarillo, incluido el DualSense.

### 4.2 Estado de Windows

```text
DualSense Wireless Controller  BTHENUM\DEV_<redactado>  OK
HID del DualSense              BTHENUM\...VID_054C&PID_0CE6  CM_PROB_FAILED_START
Problema                       Código 10
Servicio                       HidBth
ProblemStatus                  0xC0000018
```

También estaban en el mismo estado:

- Xbox `VID_045E&PID_02E0`
- PS4 `VID_054C&PID_05C4`
- Switch Pro `VID_057E&PID_2009`

Eso apunta a un problema general del perfil HID Bluetooth de Windows, no exclusivo del DualSense.

### 4.3 Pruebas realizadas

| Prueba | Resultado |
|---|---|
| Batería del mando | 5/10, cargando; descartada |
| Reiniciar `bthserv` / `BTAGService` | Sin cambio |
| Reiniciar los HID Bluetooth fallidos | El dispositivo se reinicia, pero vuelve a Code 10 |
| Eliminar los HID Bluetooth atascados | Se eliminan; al reconectar vuelven a fallar |
| Reemparejar el DualSense desde Windows | Empareja, pero el HID sigue fallando |
| Deshabilitar `Apollo HID Virtual Gamepad` + parar ApolloService | El Bluetooth sigue fallando; **Apollo HID descartado**. `libvirtualhid` no se pudo deshabilitar porque su broker lo impedía, pero su INF no instala un filtro global de HID |
| Desinstalar Apollo HID + libvirtualhid, deshabilitar servicios y borrar paquetes | Dispositivos virtuales eliminados; **0 HID Bluetooth con error**; pendiente reiniciar y probar el DualSense |
| Eliminar los tres mandos Bluetooth viejos (Xbox/PS4/Switch) | Errores de HID huérfanos eliminados; el árbol de dispositivos queda limpio |
| Reiniciar el adaptador Intel Bluetooth | Sin cambio |
| Driver Intel Bluetooth | `23.90.0.8`, del 18/10/2024 |
| Adaptador | Intel `USB\VID_8087&PID_0029` |

### 4.4 Conclusión del Bluetooth

- No es la batería.
- **Apollo HID queda descartado como causa única**: al deshabilitarlo, el fallo continuó. `libvirtualhid` no se pudo deshabilitar completamente porque su broker lo impedía, así que se desinstalaron ambos drivers y se deshabilitaron sus servicios.
- El mando empareja a nivel Bluetooth, pero Windows no completaba el perfil HID. Tras eliminar los HID huérfanos y los tres mandos viejos, el árbol queda **sin errores**.
- Estado pendiente de confirmar tras reiniciar:
  1. si el DualSense conecta y arranca el HID, el stack virtual era el desencadenante;
  2. si sigue fallando, el sospechoso es el driver/stack Intel Bluetooth (`23.90.0.8`) o el propio módulo Bluetooth del mando.
- Si el mando tampoco conecta a un móvil, el módulo Bluetooth del mando podría estar fallando.

---

## 5. Estado actual del sistema

Estado tras la última limpieza (20:20):

- `ApolloService`: **Detenido / Deshabilitado**.
- `libvirtualhid_broker`: **Detenido / Deshabilitado**.
- `Apollo HID Virtual Gamepad` (`ROOT\SYSTEM\0002`): **eliminado**.
- `libvirtualhid Virtual HID Control Device`: **eliminado**.
- Paquetes de driver `oem51.inf` (Apollo HID) y `oem18.inf` (libvirtualhid): **eliminados**.
- HID Bluetooth con error: **0**.
- Mandos Xbox/PS4/Switch viejos: **desemparejados**.
- DualSense: **emparejado y OK**, sin HID porque está apagado/desconectado.
- Streaming: **desactivado** hasta reinstalar los drivers y reactivar los servicios.

Backups y restauración:

- Drivers exportados:
  `%TEMP%\opencode\driver-backup-20261204\`
- Host original:
  `E:\ProyectoProgramacion\apolo_V2026\_update\Release\apollo.exe.bak-monitor-20261204-185048`
- Configuración original:
  `E:\ProyectoProgramacion\apolo_V2026\_update\Release\config\sunshine.conf.bak-monitor-20261204-185048`
- Script de restauración del host:
  `%TEMP%\opencode\restore_apollo_host.ps1`
  (ejecutar como administrador).

> Importante: el binario del host sigue siendo el build de prueba `1.0.4-dirty` con `min_log_level = verbose`, pero `ApolloService` está deshabilitado, así que no arrancará tras el reinicio. Para volver al streaming hay que restaurar host/config, reinstalar los drivers desde el backup y reactivar `ApolloService` y `libvirtualhid_broker`.

---

## 6. Evidencias guardadas

Carpeta: `%TEMP%\opencode\`

| Archivo | Contenido |
|---|---|
| `apollo-live.log` | Log verbose del host durante la prueba de streaming |
| `apollo-feedback-events.txt` | Eventos filtrados de adaptive triggers/rumble |
| `dualsense_direct.log` | Monitor HID del DualSense conectado por USB al PC |
| `dualsense_battery.log` | Batería/carga y reportes del mando por USB |
| `apollo-after-deploy.log` | Arranque del host con el build corregido |
| `bt-hid-repair-status.txt` | Limpieza/reinicio de HID Bluetooth |
| `virtual-hid-disable-status.txt` | Prueba deshabilitando Apollo HID |
| `intel-bt-reset-status.txt` | Reinicio del adaptador Intel |
| `apollo-host-test-status.txt` | Despliegue del host de prueba |
| `bt-hid-after.txt` | Estado de dispositivos tras la limpieza |
| `virtual-hid-after.txt` | Estado tras deshabilitar el stack virtual |
| `remove-virtual-hid-status.txt` | Desinstalación de Apollo HID/libvirtualhid y desemparejamiento de mandos viejos |
| `virtual-hid-removed-after.txt` | Estado tras eliminar los drivers virtuales |
| `bt-hid-removed-after.txt` | Estado tras eliminar los HID Bluetooth huérfanos |
| `driver-backup-20261204/` | Copia de los paquetes `oem51.inf` y `oem18.inf` para reinstalar |

---

## 7. Pendiente

1. **Reiniciar el PC** y probar el DualSense por Bluetooth antes de abrir Apollo.
2. Si conecta y el HID arranca:
   - el stack virtual era el desencadenante;
   - decidir si se reinstalan los drivers con una versión que no interfiera o se deja el streaming sin gamepad virtual.
3. Si sigue fallando:
   - actualizar/reinstalar el driver **Intel Bluetooth** (`23.90.0.8`);
   - probar el mando en un móvil/tablet para aislar el módulo Bluetooth;
   - si en el móvil tampoco conecta, el módulo Bluetooth del mando es el sospechoso.
4. Para volver a streaming:
   - restaurar `apollo.exe`/`sunshine.conf` con el script;
   - reinstalar los drivers exportados en `driver-backup-20261204`;
   - reactivar `ApolloService` y `libvirtualhid_broker`.
5. Para el arco:
   - revisar en RetroBat/emulador el perfil de mando **DualSense/PS5** y la opción de **adaptive triggers**;
   - si el emulador solo soporta PS4, seguirá mandando `0x26` (vibración), no `0x22` (bow).
6. Si se quiere confirmar el modo exacto del reporte USB de salida, instalar USBPcap/Wireshark y capturar el endpoint de salida del DualSense.

---

## 8. Nota para futuras sesiones

No mezclar los dos problemas:

- **Gatillo resistivo:** es un problema de **efecto enviado por el juego/emulador** (mayoritariamente `0x26`), no del transporte Artemis TV/Apollo.
- **Bluetooth:** el fallo de los HID huérfanos se ha limpiado; queda por confirmar tras el reinicio si el stack virtual era el desencadenante. No es el cliente Android. El siguiente sospechoso, si persiste, es el driver/stack Intel Bluetooth o el módulo del mando.

Si se vuelve a probar el gatillo, hacerlo primero con el mando por **USB** en el PC para ver si el juego manda `0x22`/`0x21` de forma sostenida. Si en USB directo tampoco hay resistencia, el cliente Android queda completamente fuera de la ecuación.

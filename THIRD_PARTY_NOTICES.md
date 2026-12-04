# Avisos de terceros — Artemis TV

Artemis TV es un fork GPLv3 de Artemis/Moonlight. Este archivo resume los
componentes de terceros incluidos o enlazados. Antes de distribuir un APK,
verifica las versiones y los textos de licencia exactos de cada artefacto.

## Componentes principales

| Componente | Uso | Licencia |
|---|---|---|
| Moonlight Android / Artemis | Base del cliente y de la capa de streaming | GPLv3 |
| moonlight-common-c | Protocolo GameStream, RTSP, audio/vídeo | GPLv3 |
| ENet | Transporte de red | MIT |
| nanors | Recuperación de paquetes | BSD-style (ver `moonlight-common-c/nanors/LICENSE`) |
| OpenSSL 4.0.2 | TLS/criptografía nativa | Apache License 2.0 |
| Opus | Códec de audio | BSD-3-Clause |
| OpenCV 4.12.0 | Procesado de imagen para el modo 3D | Apache License 2.0 |
| LiteRT / TensorFlow Lite | Inferencia del modelo de profundidad | Apache License 2.0 |
| MiDaS (`midas-midas-v2-w8a8.tflite`) | Modelo de profundidad para el modo 3D | MIT / Intel ISL (ver repositorio upstream de MiDaS) |
| BouncyCastle | Certificados, pairing y PEM | MIT-style BouncyCastle License |
| OkHttp | HTTP/HTTPS | Apache License 2.0 |
| Gson | Serialización de perfiles | Apache License 2.0 |
| jMDNS | Descubrimiento mDNS | Apache License 2.0 |
| HiddenApiBypass 6.2 (LSPosed) | Acceso a `BluetoothHidHost.sendData` para gatillos DualSense por Bluetooth | Apache License 2.0 |
| AndroidX / Material Components | UI | Apache License 2.0 |
| JCodec | Parseo SPS/VUI de H.264 | BSD-2-Clause |

## Notas

- Los binarios precompilados de OpenSSL y Opus están en
  `app/src/main/jni/moonlight-core/`; conserva sus avisos al redistribuir.
- El modelo `midas-midas-v2-w8a8.tflite` se distribuye como asset. Confirma la
  licencia y la atribución del checkpoint exacto antes de una release pública.
- `LICENSE.txt` contiene el texto GPLv3 del proyecto base.
- La ruta de gatillos DualSense por Bluetooth usa el layout público de Linux
  `hid-playstation`, SDL y las notas de Nielk1. HiddenApiBypass se usa solo para
  alcanzar la API oculta de Android; no se distribuye código de Starwire ni de
  Moonlight V+.
- Este archivo no sustituye a los textos completos de licencia; es un índice
  de cumplimiento para revisión legal.

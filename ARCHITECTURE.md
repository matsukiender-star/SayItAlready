# Arquitectura

Desde la 3.0.0, ¡Dilo Ya! es una app nativa de Android en Kotlin con Jetpack Compose, en una sola actividad. El código está en `kotlin-app/app/src/main/java/com/matsukiender/diloya/`.

## Paquetes

| Paquete | Qué hay |
| --- | --- |
| `MainActivity.kt` | La actividad y el cambio entre inicio, partida y resumen, con un solo fondo animado para que no haya destellos |
| `ui/home` | Inicio, hoja del mazo, Ajustes, Cómo jugar y el editor de mazos |
| `ui/game` | Cuenta 3-2-1, partida, pausa, «¡Tiempo!» y resumen con confeti |
| `ui/update` | Aviso de versión nueva y pantalla del actualizador |
| `ui` | Tema, colores, botones, diálogos, efectos y la pantalla de «en reparación» |
| `game` | Lógica pura: cola de palabras con dificultad adaptativa y puntuación |
| `sensor` | Inclinación con el vector de gravedad: calibración, sensibilidad y espera de 600 ms |
| `data` | Mazos desde `packs/`, categorías, y `Store` con ajustes, favoritos, historial y mazos propios en JSON |
| `audio` | Sonidos generados en el teléfono y vibración |
| `update` | Actualizador: releases de GitHub, descarga con sha256, revisión de paquete y firma, e instalador del sistema |

## Datos

Todo vive en dos archivos JSON dentro de la app: `ajustes.json` (ajustes, favoritos, historial y estado del actualizador) y `mazos.json` (mazos propios). Se escriben completos y con renombre atómico.

## Conexión

La app funciona sin internet. La única conexión es la del actualizador, que consulta los releases públicos de GitHub como máximo una vez al día desde el inicio, nunca durante una partida.

## Variantes

| Variante | Paquete | Firma | Uso |
| --- | --- | --- | --- |
| `debug` | `com.matsukiender.diloya.debug` | Llave de prueba del runner | Artefactos privados de CI |
| `beta` | `com.matsukiender.diloya.beta` | Llave privada | Versiones de prueba antes de la 3.0.0 (rc4) |
| `release` | `com.matsukiender.diloya` | Llave privada | Versiones finales y de prueba desde la 3.0.0 |

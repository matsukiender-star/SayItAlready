# Ajustes

Se abren con el engrane ⚙️ arriba a la derecha de la pantalla de inicio. Los cambios se guardan al instante en el dispositivo.

<p align="center">
  <img src="https://raw.githubusercontent.com/matsukiender-star/SayItAlready/main/.github/readme/captura-ajustes.png" alt="Pantalla de ajustes" width="300">
</p>

| Opción | Valores | Por defecto | Qué hace |
| --- | --- | --- | --- |
| Idioma | Español, English | Español | Idioma de toda la app. Los mazos incluidos también cambian; tus mazos propios se quedan como los escribiste. |
| Controles | Giroscopio, Deslizar, Botones | Giroscopio | Cómo respondes en la partida. Ver [Controles y giroscopio](Controles-y-giroscopio). |
| Sensibilidad del giroscopio | Baja, Media, Alta | Media | Cuánto hay que inclinar. Se atenúa si no usas el giroscopio. |
| Duración de la ronda | 30 s, 60 s, 90 s, 2 min | 60 s | Tiempo de cada ronda. |
| Efectos de sonido | Sí / No | Sí | Tonos de acierto, pase, cuenta regresiva y fin. |
| Vibración | Sí / No | Sí | Vibración en cada acierto, pase y aviso. |
| Modo depuración del giroscopio | Sí / No | No | Muestra los datos del sensor durante la partida. |

## Actualizaciones

| Opción | Valores | Por defecto | Qué hace |
| --- | --- | --- | --- |
| Buscar actualizaciones al abrir | Sí / No | Sí | Al abrir la app, como máximo una vez al día y solo con internet, revisa si hay versión nueva en GitHub. |
| Recibir versiones de prueba | Sí / No | No | También ofrece las versiones de prueba (por ejemplo `v3.1.0-rc1`). |

El botón **Buscar actualización** revisa en ese momento. Es la única conexión de la app: no usa cuentas ni manda datos tuyos.

## Estado de la app

Arriba del diálogo se ve la versión y un botón:

- **Actualizado ✅** en verde cuando tienes la versión más nueva.
- **Actualizable ⚠️** cuando hay una versión nueva. Al tocarlo se abre la pantalla para actualizar.

## Opciones no disponibles

**Giroscopio** aparece como *No disponible* si el teléfono no tiene sensor de gravedad ni acelerómetro. Si estaba elegido, la app cambia a **Botones**.

## Dónde se guardan

Los ajustes van en el archivo `ajustes.json` de la app, junto con los favoritos y el historial. El código está en `kotlin-app/.../data/Store.kt`.

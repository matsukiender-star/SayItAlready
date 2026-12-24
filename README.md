<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/readme/banner-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset=".github/readme/banner-light.svg">
    <img alt="¡Dilo Ya!, el juego de adivinar con el teléfono en la frente" src=".github/readme/banner-dark.svg" width="100%">
  </picture>
</p>

<p align="center">
  <a href="https://github.com/matsukiender-star/SayItAlready/releases/latest"><b>Descargar</b></a> &nbsp;·&nbsp;
  <a href="https://github.com/matsukiender-star/SayItAlready/wiki"><b>Wiki</b></a> &nbsp;·&nbsp;
  <a href="https://github.com/matsukiender-star/SayItAlready/wiki/Como-jugar"><b>Cómo jugar</b></a> &nbsp;·&nbsp;
  <a href="https://github.com/matsukiender-star/SayItAlready/issues/new/choose"><b>Pedir un cambio</b></a>
</p>

---

¡Dilo Ya! es un juego de fiesta para adivinar palabras. Elige un mazo y ponte el teléfono en la frente con la pantalla hacia tus amigos. Ellos te dan pistas sin decir la palabra: **inclinas hacia abajo si adivinaste y hacia arriba para pasar**. Gana quien acierte más antes de que se acabe el tiempo.

> [!NOTE]
> Funciona sin internet, sin cuentas, sin anuncios y sin rastreo. Todo se queda en tu teléfono. Es un fork en español de [Say It Already!](https://github.com/david-risney/SayItAlready) de David Risney.

<p align="center">
  <img src=".github/readme/captura-inicio.png" alt="Pantalla de inicio con los mazos" width="24%">
  <img src=".github/readme/captura-mazo.png" alt="Detalle de un mazo" width="24%">
  <img src=".github/readme/captura-ajustes.png" alt="Ajustes" width="24%">
  <img src=".github/readme/captura-resumen.png" alt="Resumen de la ronda" width="24%">
</p>
<p align="center">
  <img src=".github/readme/captura-cuenta.png" alt="Cuenta regresiva antes de la ronda" width="49%">
  <img src=".github/readme/captura-juego.png" alt="Partida en horizontal" width="49%">
</p>

## Funciones

- **28 mazos en español e inglés:** más de 1,700 palabras en tres dificultades, de películas y series a dichos de la abuela. La lista completa está en [Mazos](#mazos).
- **Español o inglés:** en Ajustes → Idioma cambias toda la app, mazos incluidos, al instante.
- **Cartas con imagen:** el mazo Banderas del mundo muestra la bandera junto al país, sin internet.
- **Giroscopio afinado:** se calibra solo con tu postura al terminar la cuenta 3-2-1, tiene sensibilidad baja, media o alta, y no cuenta dos veces el mismo gesto.
- **Otros controles:** deslizar en la pantalla, tocar botones o usar el teclado (Espacio, Enter y Esc). Si el teléfono no tiene giroscopio, cambia solo a botones.
- **Dificultad que se adapta:** si pasas una palabra, la siguiente es más fácil; si aciertas dos seguidas, sube el reto.
- **Animaciones:** tarjetas 3D, cuenta regresiva, destellos y partículas en cada acierto, y confeti en el resumen.
- **Modo personajes:** para dos. Cada quien tiene un personaje secreto y se hacen preguntas de sí o no hasta adivinar el del otro; los dos personajes tienen algo en común (anime, superhéroes, villanos, caricaturas, doctores o Sorpresa).
- **El impostor:** de 3 a 10 jugadores. Todos ven la misma palabra menos el impostor; dan pistas de una palabra, votan a quién expulsar y el impostor atrapado tiene un intento de adivinar la palabra.
- **Tus propios mazos:** créalos con ícono, colores y dificultad por palabra, y compártelos sin internet con un código QR que se escanea dentro de la app, un archivo `.diloya` o copiando el código.
- **Hecha para la frente:** pantalla completa, horizontal, siempre encendida y con vibración en cada acierto.

## Mazos

| Categoría | Mazos |
| --- | --- |
| 🧩 Clásicos | Animales · Objetos de la casa · Comida · Profesiones · Países y ciudades · Deportes · Instrumentos musicales · Transportes · Partes del cuerpo · Banderas del mundo |
| 🎬 Entretenimiento | Películas · Pelis animadas · Series y novelas · Superhéroes y villanos · Caricaturas · Anime · Sagas épicas · Videojuegos · Pokémon · Personajes Nintendo |
| 🔥 Cultura pop | Famosos · Música y cantantes · Comida rápida y marcas · Memes e internet · Dichos y refranes · Los años 2000 |
| 🎭 Mímica | Acciones para actuar sin hablar |

Cada mazo trae ejemplos en la wiki: [Mazos](https://github.com/matsukiender-star/SayItAlready/wiki/Mazos).

## Descargar

Para Android 7.0 o superior. Descarga el archivo `DiloYa-vX.Y.Z.apk` de la [última versión](https://github.com/matsukiender-star/SayItAlready/releases/latest). Cada versión trae también un archivo `.sha256` para comprobar que la descarga está completa.

Desde la 3.0.0, ¡Dilo Ya! es una app nativa en Kotlin y ya no hay versión web.

## Instalar

¡Dilo Ya! no se vende en tiendas de apps, por eso Android pide un permiso extra la primera vez.

### Android

1. Descarga el `.apk` en tu teléfono desde la [última versión](https://github.com/matsukiender-star/SayItAlready/releases/latest).
2. Ábrelo. Android pide permitir la instalación de apps desde tu navegador o tu administrador de archivos. Permítelo esta vez.
3. Pulsa **Instalar** y abre **¡Dilo Ya!**.

Si Play Protect avisa que la app es desconocida, pulsa **Más detalles** y luego **Instalar de todas formas**. El aviso aparece porque la app no viene de Google Play.

### Pasar de la 2.0.0 a la 3.0.0 (solo una vez)

La 3.0.0 se firma con una llave nueva, así que Android no deja instalarla encima de la 2.0.0. Si hiciste mazos propios, copia su JSON desde el editor antes de desinstalar la 2.0.0 y pégalo después en la pestaña JSON de la 3.0.0.

### Actualizar

¡Dilo Ya! se actualiza desde la app: cuando hay versión nueva aparece un aviso en el inicio y el botón **Actualizable ⚠️** en **⚙️ Ajustes**. La descarga se comprueba con su huella sha256 y se instala con el instalador de Android. Tus mazos, favoritos y ajustes se conservan. En Ajustes puedes apagar la búsqueda o recibir también las versiones de prueba.

Más detalles y solución de problemas en [Instalación](https://github.com/matsukiender-star/SayItAlready/wiki/Instalacion).

## Cómo jugar

1. Elige un mazo, o pulsa **¡Sorpréndeme!** para uno al azar.
2. Escoge la dificultad y pulsa **¡Jugar!**.
3. Ponte el teléfono en la frente, en horizontal, con la pantalla hacia tus amigos.
4. Ellos describen, actúan o cantan la palabra sin decirla.
5. **Inclina hacia abajo** ✅ si adivinaste o **hacia arriba** ⏭ para pasar.
6. Al acabarse el tiempo verás tus aciertos y la lista de palabras.

## Guías

| Guía | De qué trata |
| --- | --- |
| [Cómo jugar](https://github.com/matsukiender-star/SayItAlready/wiki/Como-jugar) | Reglas, variantes para grupos y dificultad adaptativa |
| [Controles y giroscopio](https://github.com/matsukiender-star/SayItAlready/wiki/Controles-y-giroscopio) | Calibración, sensibilidad, deslizar, botones y teclado |
| [Ajustes](https://github.com/matsukiender-star/SayItAlready/wiki/Ajustes) | Cada opción de ⚙️ Ajustes |
| [Crear y compartir mazos](https://github.com/matsukiender-star/SayItAlready/wiki/Crear-y-compartir-mazos) | Editor, compartir con QR, archivo o código, y formato JSON |
| [Preguntas frecuentes](https://github.com/matsukiender-star/SayItAlready/wiki/Preguntas-frecuentes) | Problemas comunes y cómo resolverlos |
| [Desarrollo](https://github.com/matsukiender-star/SayItAlready/wiki/Desarrollo) | Compilar, probar y agregar mazos al código |
| [Arquitectura](https://github.com/matsukiender-star/SayItAlready/wiki/Arquitectura) | Cómo está organizado el código |
| [Publicar versiones](https://github.com/matsukiender-star/SayItAlready/wiki/Publicar-versiones) | Release del APK y firma |

Las páginas de la wiki salen de la carpeta [`docs/wiki`](docs/wiki), así que también se pueden leer desde el código.

## Compilar

La app está en [`kotlin-app`](kotlin-app). Necesitas JDK 17 y el Android SDK, o puedes dejar que lo compile GitHub Actions.

```bash
cd kotlin-app
./gradlew testDebugUnitTest   # pruebas: giroscopio, cola de palabras, mazos y actualizador
./gradlew assembleDebug       # APK de depuración (paquete .debug)
```

Cada cambio en GitHub corre las pruebas y compila un APK de depuración privado. Los releases se publican a mano desde Actions con el workflow **Kotlin release**, firmados con la llave privada guardada en los secrets del repo.

Los mazos viven en [`packs`](packs) y se validan con `npm test` (Node.js 22).

## Contribuir

¿Encontraste un error o quieres un mazo nuevo? [Abre un issue](https://github.com/matsukiender-star/SayItAlready/issues/new/choose): hay plantillas para errores, ideas y mazos. Antes de mandar código, lee la [guía para contribuir](CONTRIBUTING.md). Para reportar un problema de seguridad, lee la [política de seguridad](SECURITY.md).

## Privacidad

Todo se queda en tu dispositivo. La app no tiene analíticas, rastreo ni publicidad. El giroscopio solo se lee durante la partida y sus datos no se guardan. Más detalles en [PRIVACY.md](PRIVACY.md).

## Licencia

¡Dilo Ya! es software libre con [licencia MIT](LICENSE), basado en [Say It Already!](https://github.com/david-risney/SayItAlready) de David Risney. Las tipografías Fredoka e Inter usan la licencia SIL Open Font License.

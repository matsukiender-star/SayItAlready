# Modo personajes

Un modo para dos, como Adivina Quién pero sin tablero: cada quien tiene un personaje secreto y se hacen preguntas hasta adivinar el del otro. Todo en un solo celular y sin internet.

## Cómo se juega

1. En el inicio, toca **🎭 Modo personajes**.
2. Elige un tema (o **🎲 Sorpresa**, que cambia de tema cada ronda), escribe los nombres de los dos jugadores y elige el tiempo por ronda: sin tiempo, 5, 10 o 20 minutos. Todo se guarda para la próxima.
3. Toca **¡Jugar!**. La app dice qué tienen en común los dos personajes de la ronda, por ejemplo «Salen en Naruto» o «Son de Marvel».
4. Toca **🎭 Repartir personajes**. La app pide pasarle el celular al primer jugador: mantiene presionada la tarjeta para ver su personaje y al soltar se oculta. Luego le toca al segundo.
5. Háganse preguntas de sí o no, por turnos o como salga. Si se atoran, **❔ Ideas de preguntas** trae ejemplos. Para volver a ver el tuyo, mantén presionada tu tarjeta.
6. Cuando creas saber, toca **💡 ¡Ya sé!** en tu tarjeta y di el nombre en voz alta. El otro confirma en el celular si le atinaste.
7. Si le atinas, ganas la ronda y se revelan los dos personajes. Si fallas, no se revela nada y pierdes uno de tus 2 intentos; si se te acaban, la ronda es para el otro. Si eligieron tiempo y se acaba, nadie gana la ronda.
8. Gana la partida quien gane 2 de 3 rondas. Al final sale el resumen con cada pareja y quién la ganó.

Se puede pausar con el botón de arriba o con Atrás. En este modo el celular va en vertical.

## Temas

| Tema | Personajes |
| --- | --- |
| 🍥 Personajes de anime | 33 |
| 🦸 Superhéroes | 32 |
| 😈 Villanos | 32 |
| 📺 Caricaturas | 35 |
| 🩺 Doctores | 32 |

Cada personaje tiene su nombre en español y en inglés, y cambia con el idioma de la app.

Los temas viven en `packs/personajes/`, un archivo JSON por tema con `id`, `name`, `name_en`, `description`, `description_en`, `icon`, `background`, `tags` y `characters`. Cada personaje trae `text`, `en` y `tags`; `tags` dice qué etiquetas tiene, y el `tags` del tema trae el texto de cada una en español (`es`) y en inglés (`en`). Las parejas siempre comparten al menos una etiqueta. `packs/personajes/index.json` dice el orden.

# Modo personajes

Un modo para tres: una persona da las pistas y dos adivinan a la vez. Todo en un solo celular y sin internet.

## Cómo se juega

1. En el inicio, toca **🎭 Modo personajes**.
2. Elige un tema y escribe los nombres de los dos que adivinan (izquierda y derecha). Los nombres se guardan para la próxima.
3. Toca **¡Jugar!**. Quien da las pistas sostiene el celular en horizontal, sin que los otros dos vean la pantalla.
4. En cada mitad sale un personaje del mismo tema: el de la izquierda es para el primer jugador y el de la derecha para el segundo. Da pistas de los dos al mismo tiempo.
5. Cuando alguien adivine su personaje, toca **¡Lo adivinó!** en su mitad: gana el punto y salen dos personajes nuevos.
6. Si nadie adivina, toca **⏭ Pasar pareja**: salen otros dos y nadie gana punto.
7. Al acabar el tiempo sale el resumen con quién ganó y cada pareja que salió.

La ronda dura lo mismo que en el modo clásico (Ajustes → Duración de la ronda). Se puede pausar con el botón de arriba o con Atrás.

## Temas

| Tema | Personajes |
| --- | --- |
| 🍥 Personajes de anime | 33 |
| 🦸 Superhéroes | 32 |
| 😈 Villanos | 32 |
| 📺 Caricaturas | 35 |
| 🩺 Doctores | 32 |

Cada personaje tiene su nombre en español y en inglés, y cambia con el idioma de la app.

Los temas viven en `packs/personajes/`, un archivo JSON por tema con `id`, `name`, `name_en`, `description`, `description_en`, `icon`, `background` y `characters` (cada uno con `text` y `en`). `packs/personajes/index.json` dice el orden.

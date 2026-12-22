# Crear y compartir mazos

Puedes hacer mazos con tus propias palabras: chistes del grupo, nombres de la familia, temas de clase…

## Crear un mazo

1. En la pantalla de inicio, baja hasta la tarjeta **＋ Crear mazo** (en la categoría *Todos* o *Mis mazos*).
2. Llena el formulario:
   - **Ícono:** un emoji (🎲, 🐶, 🎤…).
   - **Nombre:** obligatorio.
   - **Descripción:** opcional, aparece en el detalle del mazo.
   - **Colores:** los dos colores del degradado de la tarjeta.
3. Pulsa **＋ Agregar palabra** por cada palabra y elige su dificultad (*Fácil*, *Normal* o *Difícil*). Cada palabra nueva toma la dificultad de la anterior.
4. Pulsa **Guardar**.

Tu mazo aparece en la lista y en la categoría **🛠️ Mis mazos**.

## Editar o borrar

Los mazos propios tienen un botón ✏️ en su tarjeta. Ahí puedes cambiar todo o pulsar **Eliminar**. Los mazos incluidos no se pueden editar.

## Compartir

Todo funciona sin internet. Abre el mazo y toca **📤 Compartir mazo**, o en el editor elige la pestaña **Compartir**. Ahí puedes escribir **tu nombre** (opcional): a quien lo reciba le sale «Compartido por» y tu nombre.

### En persona, con código QR

1. En tu celular, abre la pestaña **Compartir** del mazo. Sale su código QR.
2. En el otro celular, en el inicio, toca la tarjeta **📥 Recibir mazo** y luego **Escanear QR**.
3. La primera vez Android pide permiso para usar la cámara. La cámara solo se usa en esa pantalla y se apaga al salir.

Si el mazo es muy grande para un QR, la app lo avisa: mándalo como archivo o con el código.

### A distancia, con archivo

1. En la pestaña **Compartir**, toca **📤 Enviar archivo** y elige WhatsApp, Telegram, Quick Share o la app que quieras.
2. Tu amigo descarga el archivo `.diloya`. Puede tocarlo para abrirlo con Dilo Ya, o abrir Dilo Ya, tocar **Recibir mazo** → **Abrir archivo** y elegirlo. Algunas apps, como WhatsApp, no siempre dejan abrirlo tocándolo; el botón siempre funciona.

### Con el código

1. En la pestaña **Compartir**, toca **📋 Copiar código** y pégalo en un mensaje.
2. Tu amigo copia el mensaje completo, abre **Recibir mazo** y toca **Pegar código**. No importa si el mensaje trae más texto alrededor.

### Al recibirlo

El mazo llega con una animación y te pregunta si lo agregas. Si ya tienes un mazo propio con el mismo nombre, puedes **reemplazarlo** o **guardar una copia** (por ejemplo, «Mi mazo (2)»). Si el código está incompleto o no es de Dilo Ya, te lo dice y no pasa nada más.

El QR, el archivo y el código también aceptan los mazos copiados en JSON desde la 3.0.0 o la 3.1.0.

### Con JSON

1. En el editor, elige la pestaña **JSON** y copia el texto.
2. Tu amigo crea un mazo nuevo, abre la pestaña **JSON**, pega el texto y pulsa **Guardar**.

## Formato JSON

```json
{
  "id": "mi-familia",
  "name": "Mi familia",
  "description": "Puros chismes familiares",
  "icon": "👨‍👩‍👧",
  "background": "linear-gradient(135deg, #7c5cff, #ff3d7f)",
  "words": [
    { "text": "La tía Lupe", "tags": ["difficulty:0"] },
    { "text": "El perro del vecino", "tags": ["difficulty:1"] },
    "Una palabra sin dificultad"
  ]
}
```

| Campo | Obligatorio | Notas |
| --- | --- | --- |
| `id` | Sí | Identificador único. Si ya existe uno igual, se reemplaza. |
| `name` | Sí | Nombre visible. |
| `words` | Sí | Al menos una. Texto o `{ "text", "tags" }`. |
| `tags` | No | `difficulty:0` fácil, `difficulty:1` normal, `difficulty:2` difícil. Sin tag cuenta como fácil. |
| `description`, `icon`, `background` | No | `background` es un degradado CSS. |

## Dónde se guardan

Los mazos propios se guardan en el teléfono, en el archivo `mazos.json` de la app. Si desinstalas la app o borras sus datos, se pierden, así que guarda una copia: con **Enviar archivo** puedes mandarte el mazo a ti mismo.

## Proponer un mazo para todos

¿Tu mazo podría servirle a más gente? Abre un [issue](https://github.com/matsukiender-star/SayItAlready/issues/new/choose) con la plantilla **Mazo nuevo o palabras** y pega el JSON.

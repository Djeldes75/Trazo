<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/banner-dark.png">
  <img src="docs/banner-light.png" alt="Trazo: escribe con el S Pen y léelo en la fuente que quieras" width="100%">
</picture>

<br>

[![Compilar la app](https://github.com/Djeldes75/Trazo/actions/workflows/apk.yml/badge.svg)](https://github.com/Djeldes75/Trazo/actions/workflows/apk.yml)
&nbsp;
![Android 8+](https://img.shields.io/badge/Android-8%2B-2F9A83?logo=android&logoColor=white)
&nbsp;
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
&nbsp;
![ML Kit](https://img.shields.io/badge/ML%20Kit-Digital%20Ink-4285F4?logo=google&logoColor=white)
&nbsp;
[![Licencia MIT](https://img.shields.io/badge/licencia-MIT-5b6b80)](LICENSE)

**Gratis** · **Funciona sin internet** · **Sin cuentas ni anuncios** · **Lee español, inglés y lituano**

</div>

<br>

## Por qué

Las apps de notas que convierten la letra a texto suelen ser de pago, y Samsung Notes no deja
elegir la fuente del texto convertido sin cambiar la de todo el sistema. **Trazo** hace solo eso,
y lo hace bien: escribes con el S Pen, se convierte a texto y lo ves con la fuente que tú elijas,
**incluso una fuente tuya** (`.ttf` u `.otf`).

## Qué hace

| | |
|---|---|
| ✍️ **Lee tu letra** | Español, inglés y lituano, con el reconocimiento de Google (ML Kit), el mismo que usa Gboard |
| 📴 **Sin internet** | Todo pasa en la tablet. Solo la primera vez descarga el idioma (unos 20 MB) |
| 🔤 **17 fuentes** | Las más usadas para apuntes, 6 de letra a mano, y además **la tuya** (`.ttf` / `.otf`) |
| 📓 **Como un cuaderno** | El texto va sobre renglones con margen, y la tinta se hace más gruesa cuanto más aprietas el S Pen |
| ⏱️ **Automático** | Convierte solo cuando dejas de escribir un momento (se puede apagar) |
| 🖐️ **Ignora la palma** | Cuando usas el S Pen, los dedos y la palma no escriben |
| 📝 **Editable** | Corrige con el teclado, copia o comparte el texto a cualquier app |
| 💾 **Recuerda** | Guarda tu texto, la fuente, el tamaño y el idioma |
| 🌙 **Claro y oscuro** | Sigue el tema de la tablet, con un diseño al estilo de One UI |

## Fuentes incluidas

Las fuentes famosas (Arial, Calibri, Times New Roman, Georgia, Comic Sans, Monotype Corsiva…) son de pago y
no se pueden meter en una app. Trazo trae **sus gemelas libres**: se ven casi igual y ocupan el mismo ancho.

<div align="center">
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/fonts-dark.png">
  <img src="docs/fonts-light.png" alt="Las 17 fuentes de Trazo: para leer, letra a mano y para títulos" width="100%">
</picture>
</div>

> [!NOTE]
> ¿Las fuentes difíciles de leer ayudan a memorizar? Se probó con *Sans Forgetica* y varios estudios
> no encontraron ninguna mejora. Para estudiar sirve más ponerte a prueba (taparte los apuntes y recordar).
> Elige la fuente que te guste leer.

## Instalar en la tablet

1. En la tablet, abre **[Releases](https://github.com/Djeldes75/Trazo/releases/latest)** y descarga **`Trazo.apk`**.
2. Ábrelo desde Descargas. La primera vez Android pide permiso para instalar apps desde el navegador: actívalo.
3. Abre Trazo con internet una vez para que descargue el idioma.

Las versiones nuevas se instalan encima de la anterior **sin perder lo que escribiste**.

## Cómo usarla

1. Elige el **idioma** en el que escribes.
2. Escribe una línea en el recuadro de abajo y espera un segundo, o toca **Convertir**.
3. El texto aparece arriba, donde está el cursor. Cámbiale la **fuente** y el **tamaño** arriba.
4. **Deshacer** quita el último trazo; **Borrar trazo** limpia el recuadro.

> [!TIP]
> Escribe **una línea a la vez**: el reconocimiento funciona mejor con frases cortas que con párrafos enteros.

## Cómo está hecha

```
app/src/main/
├── java/io/github/djeldes75/trazo/
│   ├── MainActivity.kt   pantalla, idioma, fuentes, convertir, copiar y compartir
│   ├── InkView.kt        el recuadro para escribir: tinta con presión y puntos para ML Kit
│   └── LinedEditText.kt  el texto sobre renglones, como una hoja de cuaderno
└── res/
    ├── font/             las 15 fuentes incluidas (todas libres)
    └── ...               diseño, colores (claro y oscuro), textos e ícono
```

- **Kotlin** con vistas clásicas de Android y **Material 3**.
- **ML Kit Digital Ink Recognition** de Google para leer la letra, en el propio dispositivo.
- **GitHub Actions** compila el APK en cada cambio a `main` y lo publica en Releases (`.github/workflows/apk.yml`).

## Privacidad

Trazo no tiene servidor, cuentas, anuncios ni estadísticas. Lo que escribes se queda en la tablet.
La app solo usa internet para descargar el modelo del idioma la primera vez.

## Licencia

Código: [MIT](LICENSE) © 2026 Domi.
Fuentes: licencias libres (SIL OFL, GUST y Bitstream Vera), ver [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
El reconocimiento de letra usa ML Kit de Google, sujeto a sus [términos](https://developers.google.com/ml-kit/terms).

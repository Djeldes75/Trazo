# Trazo

Escribe con el S Pen y pásalo a texto, con la fuente que tú quieras.

- **Reconoce tu letra** en español, inglés y lituano con ML Kit de Google: gratis y **sin internet** (solo la primera vez descarga el idioma, unos 20 MB).
- **Elige la fuente** del texto: 8 que ya trae Android, o **tu propia fuente** `.ttf` / `.otf`.
- **Ignora la palma**: cuando usas el S Pen, los dedos no escriben.
- Conversión automática al dejar de escribir (se puede apagar), deshacer, copiar y compartir.
- Guarda tu texto, fuente, tamaño e idioma.

## Instalar en la tablet

1. En la tablet, abre la página **Releases** de este repositorio y descarga `Trazo.apk` de la versión más nueva.
2. Ábrelo. La primera vez Android pide permiso para instalar apps de esta fuente: actívalo.
3. Las versiones nuevas se instalan encima, sin perder lo escrito.

## Cómo se compila

GitHub Actions compila el APK en cada cambio a `main` (`.github/workflows/apk.yml`).
El archivo `app/trazo.keystore` firma todas las versiones igual, para que se puedan actualizar.
Es una firma solo para uso personal; no sirve para publicar en Play Store.

## Licencia

MIT © 2026 Domi. El reconocimiento de letra usa ML Kit de Google (sujeto a sus [términos](https://developers.google.com/ml-kit/terms)).

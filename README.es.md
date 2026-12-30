# Shoebox AI

[English](README.md)

Un complemento opcional para [Shoebox](https://github.com/KbzonZito/screenshot_organizer), el organizador de capturas. Shoebox no tiene permiso de internet ni lo tendrá. Esta app aparte sí, y solo habla con la API de Anthropic, con tu propia clave.

Sin ella, Shoebox funciona igual. Con ella, además puede:

- Ponerles **título y resumen** a las capturas nuevas, para encontrarlas por su tema.
- **Clasificar** las que el teléfono no sabe, **leer recibos** y completar **eventos** (tú confirmas cada uno).
- **Responder una pregunta** con tus capturas y mostrar cuáles usó.
- **Describir imágenes** que casi no tienen texto.
- **Traducir** una captura, o convertir su texto en una **nota Markdown** limpia.
- **Proponer colecciones**: un viaje, una compra, un proyecto.
- Leer tus **capturas antiguas** todas juntas, a mitad de precio.

Todo está apagado hasta que lo actives, función por función, y cada una te dice antes qué sale del teléfono.

## Instalar

Android 12 o posterior, con Shoebox 0.7.0 o posterior.

1. Descarga el APK de [la última versión](https://github.com/KbzonZito/shoebox_ai/releases/latest) y ábrelo.
2. Crea una clave de API en la [consola de Claude](https://platform.claude.com/keys/api-keys), con el alcance de un espacio de trabajo. La API se paga aparte de una suscripción a Claude.
3. Pégala en Shoebox AI y activa lo que quieras.

Usa Claude Haiku 5.5. La app calcula lo que gastas y se detiene en el límite mensual que elijas (US$1 al empezar).

## Qué sale y qué no

- Manda **texto**, no imágenes. Solo «Describir imágenes» manda la imagen, más chica.
- **Nunca**: el cofre, las apps que excluyas (al empezar, bancos y gestores de contraseñas) y las capturas marcadas «No usar IA».
- Los números de tarjeta, cuentas, contraseñas y códigos se tapan en el teléfono antes de enviar. **Este filtro reconoce patrones y puede fallar.**
- **Lo que se envió** muestra los últimos 100 envíos, palabra por palabra.
- Las respuestas solo pueden llenar campos fijos. No pueden borrar, compartir ni abrir nada, y nunca cambian lo que tú corregiste.

Tu clave se cifra con el Keystore de Android, no entra en los respaldos y Shoebox nunca la ve. [Política de privacidad](PRIVACY.es.md)

## Compruébalo tú

Su único permiso es internet, y la compilación falla si aparece otro. Solo le responde a una app firmada con su misma clave. GitHub firma dónde se compiló cada APK:

```bash
gh attestation verify shoebox-ai-X.Y.Z.apk -R KbzonZito/shoebox_ai
```

SHA-256 del certificado de firma, el mismo de Shoebox:

```
D5:1E:79:75:E4:F6:4E:63:F9:59:25:EB:8D:1F:C2:D8:54:02:F0:DF:E0:17:E1:51:8F:03:40:07:94:91:CC:79
```

## Compilar

```bash
scripts/build-apk.sh
```

Necesita JDK 21 y el SDK de Android. `./gradlew assembleShrunk` compila una versión de prueba que acepta otro servidor (`--es server http://127.0.0.1:8787` al abrirla).

## Licencia

[GPL-3.0](LICENSE). En [LICENSES.md](LICENSES.md) está lo que incluye. No está hecha ni respaldada por Anthropic; Claude es su marca.

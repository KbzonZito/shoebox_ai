# Política de privacidad

[English](PRIVACY.md) · Última actualización: 2026-12-29

Shoebox AI manda a Anthropic lo que actives, con tu propia clave de API. El autor de la app no recibe nada: no hay un servidor en medio, ni cuenta, ni anuncios, ni analítica.

## Qué manda, por función

| Función | Qué sale del teléfono | Cuándo |
|---|---|---|
| Título y resumen, clasificar, recibos, eventos | El texto de la captura, la app de donde salió y cuándo se tomó. Para clasificar, también los nombres de tus categorías | Con cada captura nueva, y con las antiguas solo si lo pides |
| Preguntarle a la caja | Tu pregunta y el texto de hasta 14 capturas | Cuando preguntas |
| Describir imágenes | La imagen, más chica, con la app y la fecha | Con cada captura nueva que casi no tiene texto |
| Traducir, ordenar como nota | El texto de esa captura, la app y la fecha | Cuando lo tocas |
| Proponer colecciones | Títulos, apps y fechas de hasta 200 capturas | Cuando lo tocas |

Las capturas pueden tener lo que otras personas te escribieron. Tenlo en cuenta antes de activar una función.

## Qué no manda nunca

El cofre, las apps excluidas en Shoebox y las capturas marcadas «No usar IA». Shoebox lo aplica antes de que algo llegue a esta app.

Los números de tarjeta, cuentas, contraseñas y códigos se tapan antes en el teléfono. Ese filtro reconoce patrones y puede fallar. En las imágenes solo tapa lo que el teléfono pudo leer como texto.

## A dónde va

A la API de Anthropic (`api.anthropic.com`), según [las condiciones de tu propia cuenta de la API](https://www.anthropic.com/legal/commercial-terms). Anthropic decide cuánto tiempo guarda lo que recibe. Las respuestas a las capturas antiguas, leídas juntas, quedan disponibles allí hasta 29 días.

## Qué se queda en el teléfono

Tu clave, cifrada con el Keystore de Android. Lo que activaste, tu límite y lo que llevas gastado. Los últimos 100 envíos, que puedes borrar. Nada de esto entra en el respaldo de Android ni pasa a un teléfono nuevo. Al desinstalar la app se borra todo.

## Contacto

[Abre un issue](https://github.com/KbzonZito/shoebox_ai/issues). Es público: no incluyas información privada, y nunca tu clave.

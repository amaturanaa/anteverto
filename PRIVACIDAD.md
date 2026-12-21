# Política de privacidad de Anteverto

**Última actualización:** 21 de diciembre de 2026

Anteverto es una app Android que revisa si un link recibido por SMS, WhatsApp o correo es una estafa, antes de abrirlo. Es un proyecto personal y sin fines comerciales de Alejandro Maturana, estudiante de Ingeniería en Informática.

Esta política explica, en palabras simples, qué datos usa la app y qué hace con ellos.

## En resumen

- No necesitas crear una cuenta ni dar tu nombre, teléfono o correo.
- La app **no lee tus mensajes**: solo revisa el texto que tú pegas o compartes con ella, o el link que tocas si la eliges como navegador.
- Al servidor de Anteverto **solo se envían los links**, nunca el texto del mensaje.
- Tu historial **se queda en tu celular** y puedes borrarlo cuando quieras.
- No hay publicidad, no se venden datos y no se usan herramientas de seguimiento.

## 1. Qué permisos pide la app

Anteverto solo pide permiso para **usar Internet**, que necesita para consultar si un link es peligroso.

No pide acceso a tus SMS, contactos, fotos, ubicación, micrófono ni cámara.

## 2. Qué pasa cuando revisas un mensaje o tocas un link

1. **En tu celular:** la app busca los links dentro del texto y los analiza (por ejemplo, si imitan a una institución chilena). Este análisis no envía nada a Internet.
2. **Revisión en línea:** la app envía **solo los links** (no el mensaje) al servidor de Anteverto, que:
   - Si el link está acortado (como bit.ly), consulta al servicio acortador para saber a qué sitio lleva realmente.
   - Consulta a **Google Safe Browsing**, un servicio de Google que mantiene una lista de sitios peligrosos. Para eso, Google recibe el link. Puedes leer la política de privacidad de Google en <https://policies.google.com/privacy>.

Si eliges Anteverto como **navegador predeterminado**, cada link que tocas en otra app (WhatsApp, SMS, correo) llega primero a Anteverto y se revisa igual que un mensaje. Si es un sitio oficial, se abre al tiro en tu navegador habitual (por ejemplo, Chrome). Si no, te muestra el resultado antes de abrirlo. Anteverto solo revisa el link que tocaste: no ve ni guarda las páginas que visitas después en tu navegador.

El servidor **no guarda** los links que revisas. Por seguridad, recuerda por unos minutos la respuesta de Google para no repetir la misma consulta, y usa la dirección IP de tu conexión solo en memoria para limitar la cantidad de consultas por minuto. Ninguno de esos datos se guarda en una base de datos.

## 3. Historial

La app guarda en tu celular las últimas **100 revisiones**. De cada una guarda solo:

- El sitio (por ejemplo, `tgrcl.cc`)
- El resultado (Seguro, Sospechoso o Peligroso)
- Un título corto y la fecha
- Cuántos links tenía el mensaje

**No se guarda** el texto del mensaje ni el link completo.

El historial **no se copia** a los respaldos de Google Drive ni se pasa a otro celular. Puedes borrarlo completo desde la pantalla de historial. Si desinstalas la app, también se borra.

## 4. Reportar un sitio de estafa

Si tocas **Reportar**, la app envía el link al servidor de Anteverto, que guarda **solo el dominio** (por ejemplo, `tgrcl.cc`), cuántas veces se ha reportado y en qué fechas. No se guarda el link completo, el mensaje, tu IP ni tu teléfono.

Los reportes sirven para revisar sitios de estafa y avisar a otros usuarios.

La app también puede abrir el formulario de Google para reportar sitios de *phishing*. Ese formulario se abre en tu navegador y lo envías tú; lo que escribas ahí lo recibe Google según su propia política de privacidad.

## 5. Con quién se comparten los datos

- **Google Safe Browsing**, como se explica en el punto 2.
- **Servicios acortadores de links**, solo para saber a dónde lleva un link acortado.
- **Proveedores donde funciona el servidor:** Render (el servidor, protegido por Cloudflare) y Neon (la base de datos de reportes), ambos en Estados Unidos. Por ellos pasan los links que se revisan y la dirección IP de la conexión, y los tratan según sus propias políticas de privacidad. Anteverto no guarda esos datos (ver punto 2).

Nada más. Los datos no se venden ni se entregan a terceros con fines de publicidad.

## 6. Seguridad

- La versión final de la app solo se conecta al servidor por **HTTPS** (conexión cifrada).
- El servidor limita la cantidad de consultas por persona para evitar abusos.
- El código se revisa automáticamente en cada cambio con herramientas de seguridad (CodeQL y Dependabot).
- El código es público, así que cualquiera puede verificar lo que dice esta política: <https://github.com/amaturanaa/anteverto>

## 7. Tus derechos

En Chile, la protección de tus datos personales está regulada por la Ley N° 19.628 y sus modificaciones. Como la app no guarda datos que te identifiquen, en general no hay datos tuyos que consultar o borrar en el servidor. Tu historial está solo en tu celular y lo controlas tú.

## 8. Cambios a esta política

Si la app cambia lo que hace con los datos, esta política se actualizará y cambiará la fecha de arriba. El historial de cambios queda registrado en el repositorio.

## 9. Contacto

Si tienes preguntas sobre esta política, puedes abrir un *issue* en <https://github.com/amaturanaa/anteverto/issues>.
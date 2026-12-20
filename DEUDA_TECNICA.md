# Deuda técnica

Errores o límites no críticos, anotados para no frenar el avance (método C.C.D. §3).
Nada de esto es bloqueante ni pone en riesgo datos o seguridad.

## Diseño «Expresivo» (2026-12-20)

- **Sin la letra de la app (Bricolage Grotesque).** Los widgets no cargan fuentes propias de forma
  fiable: el título va en la negrita gruesa del sistema (`sans-serif-black`), parecida pero no igual.
- **Sin grupos ni cabeceras por día.** La app separa la lista por días y junta los importantes bajo
  su número en lima; el widget sigue con una sola lista: el tinte de cada fila (hoy, vencido) y la
  franja lima de los importantes hacen de guía.
- **El tinte cambia al actualizar.** Va por el día (como en la app, un aviso de hoy cuya hora pasó
  sigue en coral y solo su etiqueta pasa a roja); pasada la medianoche, lo de ayer sigue en coral
  hasta la siguiente actualización (↻ o cada ~30 min).
- **En Android 11 o anterior**, la nota y las etiquetas sobre fondo teñido fijan su color al
  actualizar, igual que las iniciales y las fechas (ver «Cálido», abajo).
- **Sin probar en el teléfono.** Lo compila la CI; en local solo se cotejaron los XML y sus
  referencias, el icono contra el de la app (píxel a píxel) y una vista previa en el navegador con
  los colores y dibujos reales.

## Guardar lugar desde Google Maps o Mundi (2026-10-13)

- **Depende del formato de los enlaces de Google.** El punto se saca del enlace (`!3d…!4d…`, `?q=`,
  `@lat,lon`, `geo:`), siguiendo las redirecciones del enlace corto y la página de cookies; si Google
  lo cambia, se recurre al Geocoder del teléfono con el nombre y la dirección, que es menos preciso.
- **El enlace corto se abre desde el teléfono** para leer adónde lleva (Google ve esa consulta).
- **«Avisos: guardar lugar» sale al compartir cualquier texto**, no solo desde mapas; sin punto, lo
  dice y no deja guardar.
- **Probado solo compilando** y con los patrones en una réplica; falta la prueba en el teléfono.

## Avisos por lugar (2026-10-10)

- **Lista de hasta media hora de antigüedad.** Al llegar a un lugar se enseña lo que había en la
  copia local (se actualiza cada ~30 min, con ↻ o al abrir la app); un aviso recién puesto en otro
  dispositivo puede no salir todavía.
- **«Una vez por visita» a la buena de Android.** Las zonas de 150 m pueden tardar unos minutos en
  dispararse y fallar en interiores sin GPS. Si la salida se pierde, la visita caduca a las 12 h;
  pasando más de 12 h seguidas en un lugar con avisos, puede volver a avisar.
- **Las zonas se vuelven a poner al arrancar, al cambiar la lista y cada 6 h.** Si se apaga y
  enciende la ubicación, puede pasar hasta una actualización sin vigilar.
- **Sin mapa.** Los lugares se guardan estando allí («Guardar dónde estoy»); para moverlos, se
  guarda otra vez con el mismo nombre.
- **Solo en este Android.** El iPhone (la app web) no puede vigilar lugares.
- **Probado solo compilando** hasta que se instale: no hay emulador en el flujo.

## «Te toca a ti» (2026-10-09)

- **Solo se ve, no se cambia.** El widget enseña «Para ti» / «Para Ana», pero pasar un aviso a
  alguien se hace desde la app.
- **Depende de la migración `2026-10-09-te-toca.sql` de app-avisos** (columna `para`). Está
  aplicada; sin ella, el widget no podría actualizar.

## Hora exacta (2026-10-08)

- **«Hoy · 18:00» pasa a relleno (ya pasó) con retraso.** El widget solo se repinta al
  actualizar (↻ o cada ~30 min), no en el minuto justo.
- **Depende de la migración `2026-10-08-hora.sql` de app-avisos** (columna `hora`). Está
  aplicada; sin ella, el widget no podría actualizar.
- **Reloj del teléfono.** «Hoy» y «ya pasó» usan la zona del teléfono; la hora guardada es la
  de España. Con el teléfono en otra zona horaria no cuadrarían.

## Diseño "Cálido" e iniciales (2026-09-25; el diseño lo sustituyó «Expresivo»)

- **Colores de iniciales y fechas en Android 11 o anterior.** En Android 12+ se resuelven al
  pintar y siguen al modo oscuro; en versiones anteriores se fijan al actualizar, y si cambia
  el modo oscuro se corrigen en la siguiente actualización (↻ o cada ~30 min).
- **Depende de la migración `2026-09-25-app-compartida.sql` de app-avisos.** Si la base no
  tuviera la columna `creado_por`, el widget no podría actualizar. Está aplicada.
- **Probado solo compilando.** No hay emulador en el flujo: el aspecto se revisa en el
  teléfono tras instalar.
- **Editar, notas, prioridades y fechas** siguen haciéndose desde la app, no desde el widget.

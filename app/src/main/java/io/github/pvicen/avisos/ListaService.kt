package io.github.pvicen.avisos

import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat

class ListaService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        ListaFactory(applicationContext)
}

class ListaFactory(private val contexto: Context) : RemoteViewsService.RemoteViewsFactory {

    /** Quién anotó un aviso, listo para pintar su inicial. */
    private data class Autor(val inicial: String, val nombre: String, val color: Int)

    private var datos: List<Aviso> = emptyList()
    private var personas: List<Persona> = emptyList()
    private var lugares: List<Lugar> = emptyList()

    override fun onCreate() {
        leer()
    }

    override fun onDataSetChanged() {
        leer()
    }

    private fun leer() {
        datos = Cache.leerAvisos(contexto)
        personas = Cache.personas(contexto)
        lugares = Cache.lugares(contexto)
    }

    override fun onDestroy() {
        datos = emptyList()
        personas = emptyList()
        lugares = emptyList()
    }

    override fun getCount(): Int = datos.size

    override fun getViewAt(position: Int): RemoteViews {
        val vistas = RemoteViews(contexto.packageName, R.layout.widget_item)
        val aviso = datos.getOrNull(position) ?: return vistas

        vistas.setTextViewText(R.id.texto, aviso.texto)
        // Como en la app: lo de hoy, teñido de coral, y lo vencido, de rosa (por el día, no por la
        // hora). Los importantes llevan además una franja lima a la izquierda.
        val tinte = Fechas.tinte(aviso.vence)
        vistas.setInt(R.id.tarjeta, "setBackgroundResource", fondoTarjeta(aviso.prioridad, tinte))
        vistas.setImageViewResource(
            R.id.check,
            when (tinte) {
                Fechas.TINTE_HOY -> R.drawable.ic_casilla_hoy
                Fechas.TINTE_VENCIDO -> R.drawable.ic_casilla_vencido
                else -> R.drawable.ic_casilla
            }
        )
        // Sobre una fila teñida, la nota y las etiquetas neutras van en el tono oscuro del tinte
        val sobreTinte = when (tinte) {
            Fechas.TINTE_HOY -> R.color.sobre_coral_cont
            Fechas.TINTE_VENCIDO -> R.color.sobre_rojo_cont
            else -> 0
        }

        if (aviso.nota.isNullOrBlank()) {
            vistas.setViewVisibility(R.id.nota, View.GONE)
        } else {
            vistas.setViewVisibility(R.id.nota, View.VISIBLE)
            vistas.setTextViewText(R.id.nota, aviso.nota)
            colorDeTexto(vistas, R.id.nota, if (sobreTinte != 0) sobreTinte else R.color.suave)
        }

        val etiqueta = Fechas.etiqueta(aviso.vence, aviso.hora)
        if (etiqueta == null) {
            vistas.setViewVisibility(R.id.vence, View.GONE)
        } else {
            vistas.setViewVisibility(R.id.vence, View.VISIBLE)
            vistas.setTextViewText(R.id.vence, etiqueta.first)
            val (fondo, color) = when (etiqueta.second) {
                Fechas.VENCIDO -> R.drawable.chip_vencido to R.color.sobre_rojo
                Fechas.HOY -> R.drawable.chip_hoy to R.color.sobre_coral
                Fechas.PRONTO -> R.drawable.chip_pronto to R.color.sobre_lima
                else -> R.drawable.chip_normal to R.color.texto
            }
            vistas.setInt(R.id.vence, "setBackgroundResource", fondo)
            colorDeTexto(vistas, R.id.vence, color)
        }

        // «Te toca a ti»: para quién es, con el color de esa persona (como en la app)
        val para = if (personas.size > 1) autorDe(aviso.para) else null
        if (para == null) {
            vistas.setViewVisibility(R.id.para, View.GONE)
        } else {
            val yo = Sesion.correo(contexto)?.lowercase()
            val texto = if (aviso.para?.lowercase() == yo) "Para ti" else "Para " + para.nombre.substringBefore("@")
            vistas.setViewVisibility(R.id.para, View.VISIBLE)
            vistas.setTextViewText(R.id.para, texto)
            // El coral de la primera persona (y el gris de quien ya no está) se perderían sobre el
            // tinte: ahí van en blanco velado, como en la app
            if (sobreTinte != 0 && (para.color == 0 || para.color == SIN_PERSONA)) {
                vistas.setInt(R.id.para, "setBackgroundResource", R.drawable.chip_tinte)
                colorDeTexto(vistas, R.id.para, sobreTinte)
            } else {
                vistas.setInt(R.id.para, "setBackgroundResource", FONDOS_CHIP[para.color])
                colorDeTexto(vistas, R.id.para, TEXTOS_CHIP[para.color])
            }
        }

        // Avisos por lugar: «📍 Súper»
        val lugar = aviso.lugarId?.let { id -> lugares.find { it.id == id } }
        if (lugar == null) {
            vistas.setViewVisibility(R.id.lugar, View.GONE)
        } else {
            vistas.setViewVisibility(R.id.lugar, View.VISIBLE)
            vistas.setTextViewText(R.id.lugar, "📍 " + lugar.nombre)
            if (sobreTinte != 0) {
                vistas.setInt(R.id.lugar, "setBackgroundResource", R.drawable.chip_tinte)
                colorDeTexto(vistas, R.id.lugar, sobreTinte)
            } else {
                vistas.setInt(R.id.lugar, "setBackgroundResource", R.drawable.chip_normal)
                colorDeTexto(vistas, R.id.lugar, R.color.texto)
            }
        }

        // Inicial de quien lo anotó (solo si la lista la comparten varias personas)
        val autor = if (personas.size > 1) autorDe(aviso.creadoPor) else null
        if (autor == null) {
            vistas.setViewVisibility(R.id.avatar, View.GONE)
        } else {
            vistas.setViewVisibility(R.id.avatar, View.VISIBLE)
            vistas.setTextViewText(R.id.avatar, autor.inicial)
            vistas.setInt(R.id.avatar, "setBackgroundResource", FONDOS_AVATAR[autor.color])
            colorDeTexto(vistas, R.id.avatar, TEXTOS_AVATAR[autor.color])
            vistas.setContentDescription(R.id.avatar, "Lo anotó " + autor.nombre)
        }

        // Tocar la casilla marca el aviso como hecho; tocar el resto abre la app.
        val completar = Intent()
        completar.putExtra(AvisosWidget.EXTRA_ACCION, AvisosWidget.ACCION_COMPLETAR)
        completar.putExtra(AvisosWidget.EXTRA_ID, aviso.id)
        vistas.setOnClickFillInIntent(R.id.check, completar)
        vistas.setOnClickFillInIntent(R.id.fila, Intent())
        return vistas
    }

    /** Mismo criterio de colores que la app: el orden de la lista de personas. */
    private fun autorDe(correo: String?): Autor? {
        if (correo.isNullOrBlank()) return null
        val clave = correo.lowercase()
        val indice = personas.indexOfFirst { it.correo == clave }
        if (indice < 0) return Autor(inicial(correo), correo, SIN_PERSONA)
        val persona = personas[indice]
        return Autor(inicial(persona.nombre), persona.nombre, indice % COLORES)
    }

    private fun inicial(texto: String): String {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return "?"
        return String(Character.toChars(limpio.codePointAt(0))).uppercase()
    }

    /** El fondo de la fila: el tinte de su día y, si es importante, la franja lima. */
    private fun fondoTarjeta(importante: Boolean, tinte: Int): Int = when (tinte) {
        Fechas.TINTE_HOY -> if (importante) R.drawable.tarjeta_importante_hoy else R.drawable.tarjeta_hoy
        Fechas.TINTE_VENCIDO -> if (importante) R.drawable.tarjeta_importante_vencido else R.drawable.tarjeta_vencido
        else -> if (importante) R.drawable.tarjeta_importante else R.drawable.tarjeta
    }

    /**
     * En Android 12+ el color se resuelve al pintar, así respeta el modo oscuro
     * aunque cambie después; antes se fija con el modo del momento.
     */
    private fun colorDeTexto(vistas: RemoteViews, id: Int, color: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            vistas.setColor(id, "setTextColor", color)
        } else {
            vistas.setTextColor(id, ContextCompat.getColor(contexto, color))
        }
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long =
        datos.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()

    override fun hasStableIds(): Boolean = true

    private companion object {
        const val COLORES = 4
        const val SIN_PERSONA = 4

        val FONDOS_AVATAR = intArrayOf(
            R.drawable.avatar_p0, R.drawable.avatar_p1, R.drawable.avatar_p2,
            R.drawable.avatar_p3, R.drawable.avatar_px
        )
        val FONDOS_CHIP = intArrayOf(
            R.drawable.chip_p0, R.drawable.chip_p1, R.drawable.chip_p2,
            R.drawable.chip_p3, R.drawable.chip_px
        )
        /** La inicial va sobre el color lleno de la persona; «Para …», sobre su versión suave. */
        val TEXTOS_AVATAR = intArrayOf(
            R.color.sobre_p0, R.color.sobre_p1, R.color.sobre_p2,
            R.color.sobre_p3, R.color.sobre_px
        )
        val TEXTOS_CHIP = intArrayOf(
            R.color.sobre_p0_cont, R.color.sobre_p1_cont, R.color.sobre_p2_cont,
            R.color.sobre_p3_cont, R.color.sobre_px
        )
    }
}

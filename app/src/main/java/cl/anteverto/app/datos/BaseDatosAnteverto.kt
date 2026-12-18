package cl.anteverto.app.datos

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [EntradaHistorial::class], version = 1, exportSchema = false)
abstract class BaseDatosAnteverto : RoomDatabase() {

    abstract fun historialDao(): HistorialDao

    companion object {
        /** Este nombre se usa también en las reglas de respaldo (res/xml). */
        const val NOMBRE = "anteverto.db"

        @Volatile
        private var instancia: BaseDatosAnteverto? = null

        /** Una sola base de datos para toda la app. */
        fun obtener(context: Context): BaseDatosAnteverto =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    BaseDatosAnteverto::class.java,
                    NOMBRE
                ).build().also { instancia = it }
            }
    }
}
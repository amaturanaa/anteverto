package cl.anteverto.app.datos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistorialDao {

    @Insert
    suspend fun insertar(entrada: EntradaHistorial)

    /** Lo más nuevo primero. El Flow avisa solo cuando algo cambia. */
    @Query("SELECT * FROM historial ORDER BY fecha DESC")
    fun todas(): Flow<List<EntradaHistorial>>

    /** Deja solo las últimas [maximo] revisiones y borra las más antiguas. */
    @Query("DELETE FROM historial WHERE id NOT IN (SELECT id FROM historial ORDER BY fecha DESC LIMIT :maximo)")
    suspend fun dejarSoloLasUltimas(maximo: Int)

    @Query("DELETE FROM historial")
    suspend fun borrarTodo()
}
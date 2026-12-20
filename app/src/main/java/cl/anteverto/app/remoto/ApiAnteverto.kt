package cl.anteverto.app.remoto

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

/** Lo único que la app envía: la URL limpia (sin el mensaje ni parámetros). */
@Keep
data class SolicitudAnalisisDto(
    @SerializedName("url") val url: String
)

/** Respuesta del servidor. Todo es opcional: no se confía en que venga completa. */
@Keep
data class RespuestaAnalisisDto(
    @SerializedName("url") val url: String?,
    @SerializedName("host") val host: String?,
    @SerializedName("destinoReal") val destinoReal: String?,
    @SerializedName("veredicto") val veredicto: String?,
    @SerializedName("fuentes") val fuentes: List<String>?,
    @SerializedName("motivos") val motivos: List<String>?
)

/** Al reportar se envía solo la URL limpia del sitio sospechoso. */
@Keep
data class SolicitudReporteDto(
    @SerializedName("url") val url: String
)

interface ApiAnteverto {
    @POST("api/v1/analizar")
    suspend fun analizar(@Body solicitud: SolicitudAnalisisDto): RespuestaAnalisisDto

    /** Solo interesa el código (202 recibido, 429 demasiados); el cuerpo se descarta. */
    @POST("api/v1/reportes")
    suspend fun reportar(@Body solicitud: SolicitudReporteDto): Response<Unit>
}

object ClienteApi {

    /**
     * Seguridad:
     *  - Timeouts cortos: si el servidor no responde, la app sigue con su revisión propia.
     *  - Sin seguir redirecciones: la app solo habla con SU servidor.
     *  - Sin registro (logging) de las solicitudes: no quedan URLs en el Logcat.
     *  - Solo HTTPS en la versión final (network_security_config.xml).
     */
    fun crear(urlBase: String): ApiAnteverto {
        val http = OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        return Retrofit.Builder()
            .baseUrl(urlBase)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiAnteverto::class.java)
    }
}
package cl.anteverto.backend.limite;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Averigua la IP de quien hace la consulta, para el límite de consultas por persona.
 *
 * En tu PC, la IP es la de la conexión (getRemoteAddr).
 * En Render, TODAS las consultas llegan desde su servidor intermedio (proxy), así que la
 * conexión siempre tiene la IP de Render. La IP real viene en el encabezado X-Forwarded-For.
 *
 * Seguridad: X-Forwarded-For lo puede escribir cualquiera. Render no lo borra, solo AGREGA
 * al final la IP real que vio. Por eso se usa SOLO el último valor (el que puso Render);
 * los anteriores los pudo inventar el cliente para saltarse el límite.
 * Y solo se confía en el encabezado si se activa con CONFIAR_X_FORWARDED_FOR=true
 * (únicamente en Render, donde nadie puede conectarse directo al servidor).
 *
 * Privacidad: la IP solo se usa en memoria para el límite; nunca se guarda ni se escribe en logs.
 */
@Component
public class IpCliente {

    /** Solo números, letras a-f, puntos y dos puntos: una IPv4 o IPv6, nunca un nombre. */
    private static final Pattern IP = Pattern.compile("[0-9a-fA-F:.]{2,45}");

    private final boolean confiarEnProxy;

    @Autowired
    public IpCliente(@Value("${anteverto.proxy.confiar-x-forwarded-for:false}") boolean confiarEnProxy) {
        this.confiarEnProxy = confiarEnProxy;
    }

    public String de(HttpServletRequest request) {
        Enumeration<String> valores = request.getHeaders("X-Forwarded-For");
        List<String> encabezados = valores == null ? List.of() : Collections.list(valores);
        return elegir(request.getRemoteAddr(), encabezados, confiarEnProxy);
    }

    /**
     * La lógica sin depender de Spring, para poder probarla fácil.
     *
     * @param ipConexion   la IP de la conexión (getRemoteAddr)
     * @param encabezados  todos los valores de X-Forwarded-For, en orden
     * @param confiar      true solo detrás del proxy de Render
     */
    static String elegir(String ipConexion, List<String> encabezados, boolean confiar) {
        if (!confiar || encabezados == null || encabezados.isEmpty()) return ipConexion;

        List<String> valores = new ArrayList<>();
        for (String encabezado : encabezados) {
            if (encabezado == null) continue;
            for (String parte : encabezado.split(",")) {
                if (!parte.isBlank()) valores.add(parte.strip());
            }
        }
        if (valores.isEmpty()) return ipConexion;

        // El último valor es el que agregó Render: es la IP real de quien se conectó
        String ultima = valores.get(valores.size() - 1);
        return IP.matcher(ultima).matches() ? ultima : ipConexion;
    }
}
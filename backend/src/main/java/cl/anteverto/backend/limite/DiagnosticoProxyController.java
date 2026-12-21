package cl.anteverto.backend.limite;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TEMPORAL: muestra cómo llega la IP a través de los proxies de Render, para elegir
 * bien qué encabezado usar en el límite de consultas. Se borra después de usarlo.
 *
 * Seguridad:
 *  - Solo existe si se activa con DIAGNOSTICO_PROXY=true (apagado por defecto).
 *  - Cada persona solo ve SUS PROPIOS encabezados: no expone datos de nadie más.
 *  - No guarda nada ni escribe en los logs.
 */
@RestController
@RequestMapping("/api/v1")
@ConditionalOnProperty(name = "anteverto.diagnostico-proxy", havingValue = "true")
public class DiagnosticoProxyController {

    private static final List<String> ENCABEZADOS = List.of(
            "X-Forwarded-For", "CF-Connecting-IP", "True-Client-IP", "X-Real-IP", "Forwarded");

    @GetMapping("/diagnostico-proxy")
    public Map<String, Object> diagnosticar(HttpServletRequest request) {
        Map<String, Object> resultado = new LinkedHashMap<>();
        resultado.put("remoteAddr", request.getRemoteAddr());
        for (String nombre : ENCABEZADOS) {
            var valores = request.getHeaders(nombre);
            resultado.put(nombre, valores == null ? List.of() : Collections.list(valores));
        }
        return resultado;
    }
}
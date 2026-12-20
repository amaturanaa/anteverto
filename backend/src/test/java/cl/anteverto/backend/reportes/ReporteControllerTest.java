package cl.anteverto.backend.reportes;

import cl.anteverto.backend.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prueba de punta a punta: solicitud HTTP → filtro → controlador → PostgreSQL real. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReporteControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RepositorioReportes repositorio;

    private void reportar(String ip, String json, int codigoEsperado) throws Exception {
        mvc.perform(post("/api/v1/reportes")
                        .with(r -> {
                            r.setRemoteAddr(ip);
                            return r;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().is(codigoEsperado));
    }

    @Test
    void unReporteValidoSeRecibeYSeGuarda() throws Exception {
        mvc.perform(post("/api/v1/reportes")
                        .with(r -> {
                            r.setRemoteAddr("10.0.0.1");
                            return r;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://www.controlador-estafa.cl/login\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.mensaje").value("Gracias por avisar. Revisaremos este sitio."));

        assertEquals(1, repositorio.findByDominio("controlador-estafa.cl").orElseThrow().getVeces());
    }

    @Test
    void unAcortadorDevuelve400() throws Exception {
        reportar("10.0.0.2", "{\"url\":\"https://bit.ly/abc\"}", 400);
    }

    @Test
    void sinUrlDevuelve400() throws Exception {
        reportar("10.0.0.3", "{}", 400);
    }

    @Test
    void elSextoReporteDeLaMismaIpDevuelve429() throws Exception {
        for (int i = 1; i <= 5; i++) {
            reportar("10.0.0.4", "{\"url\":\"https://limite-" + i + ".cl\"}", 202);
        }
        reportar("10.0.0.4", "{\"url\":\"https://limite-6.cl\"}", 429);
    }
}
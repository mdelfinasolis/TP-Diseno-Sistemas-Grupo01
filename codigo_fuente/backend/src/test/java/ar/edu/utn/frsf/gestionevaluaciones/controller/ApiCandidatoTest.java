package ar.edu.utn.frsf.gestionevaluaciones.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** API REST del candidato: CU001 3.A (autenticación) y CU026 (cuestionario en curso). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiCandidatoTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;

    private MockHttpSession autenticar(String nroDocumento, String clave, int estadoEsperado) throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        mvc.perform(post("/api/candidatos/autenticacion").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipoDocumento\":\"DNI\",\"nroDocumento\":\"" + nroDocumento
                                + "\",\"claveIngreso\":\"" + clave + "\"}"))
                .andExpect(status().is(estadoEsperado));
        return sesion;
    }

    @Test
    void datosInvalidos() throws Exception {
        autenticar("42111001", "NOEXISTE", 401);
        autenticar("99999999", "ACTIVA27", 401);
    }

    @Test
    void aCU026SoloSeLlegaDesdeCU001() throws Exception {
        mvc.perform(post("/api/cuestionarios/ingreso")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cuestionarios/en-curso/bloque")).andExpect(status().isConflict());
    }

    @Test
    void tiempoDeEsperaAlcanzado() throws Exception {
        MockHttpSession sesion = autenticar("42111002", "VENCID38", 200);
        mvc.perform(post("/api/cuestionarios/ingreso").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("SIN_CONTESTAR"))
                .andExpect(jsonPath("$.mensaje").value("Tiempo de espera alcanzado."));
        // el cuestionario terminó: ya no hay cuestionario en curso
        mvc.perform(get("/api/cuestionarios/en-curso/bloque").session(sesion)).andExpect(status().isConflict());
    }

    @Test
    void completarCuestionario() throws Exception {
        // la clave se ingresa en minúsculas y se convierte en el servidor
        MockHttpSession sesion = autenticar("42111001", "activa27", 200);
        mvc.perform(post("/api/cuestionarios/ingreso").session(sesion))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.nombreCandidato").value("VEGA, LAURA"));
        mvc.perform(get("/api/cuestionarios/en-curso/instrucciones").session(sesion))
                .andExpect(jsonPath("$.tiempoMaximo").value(20));
        mvc.perform(post("/api/cuestionarios/en-curso/inicio").session(sesion))
                .andExpect(jsonPath("$.estado").value("EN_PROCESO"))
                .andExpect(jsonPath("$.cantidadBloques").value(2));

        // 6.A: bloque sin respuestas
        mvc.perform(post("/api/cuestionarios/en-curso/bloque").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nroBloque\":1,\"respuestas\":[]}"))
                .andExpect(jsonPath("$.preguntasSinResponder.length()").value(4));

        for (int bloque = 1; bloque <= 2; bloque++) {
            JsonNode datos = objectMapper.readTree(mvc.perform(get("/api/cuestionarios/en-curso/bloque").session(sesion))
                    .andExpect(jsonPath("$.nroBloque").value(bloque))
                    .andReturn().getResponse().getContentAsString());
            List<String> respuestas = new ArrayList<>();
            datos.get("preguntas").forEach(p -> respuestas.add(
                    "{\"codigoPregunta\":\"" + p.get("codigoPregunta").asText() + "\",\"ordenItemSeleccionado\":5}"));
            String cuerpo = "{\"nroBloque\":" + bloque + ",\"respuestas\":[" + String.join(",", respuestas) + "]}";
            mvc.perform(post("/api/cuestionarios/en-curso/bloque").session(sesion)
                            .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value(bloque == 1 ? "EN_PROCESO" : "COMPLETO"));
        }
        mvc.perform(delete("/api/cuestionarios/en-curso").session(sesion)).andExpect(status().isNoContent());
    }
}

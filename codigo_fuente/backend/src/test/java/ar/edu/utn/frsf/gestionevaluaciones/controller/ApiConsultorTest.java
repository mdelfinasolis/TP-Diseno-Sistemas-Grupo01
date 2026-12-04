package ar.edu.utn.frsf.gestionevaluaciones.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API REST del consultor: CU001 (sesión), CU020, CU021, CU025 y CU028, a través de los controllers por entidad.
 * Cada test se revierte al terminar (@Transactional).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiConsultorTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;

    private MockHttpSession sesion;

    @BeforeEach
    void iniciarSesion() throws Exception {
        sesion = new MockHttpSession();
        // El identificador se convierte a mayúsculas; la contraseña se respeta
        mvc.perform(post("/api/consultores/sesion").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"lferrari\",\"contrasena\":\"Ferrari2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreUsuario").value("LFERRARI"))
                .andExpect(jsonPath("$.apellido").value("FERRARI"));
    }

    // =====================================================================
    // CU001 - sesión del consultor
    // =====================================================================

    @Test
    void sinSesionLaApiDelConsultorResponde401() throws Exception {
        for (String url : new String[]{"/api/preguntas", "/api/competencias", "/api/candidatos", "/api/puestos",
                "/api/evaluaciones/puestos", "/api/empresas"}) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void credencialesInvalidas() throws Exception {
        mvc.perform(post("/api/consultores/sesion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"LFERRARI\",\"contrasena\":\"ferrari2026\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.descripcion").value("El usuario o la contraseña no son válidos"));
        mvc.perform(post("/api/consultores/sesion").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"NOEXISTE\",\"contrasena\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void obtenerYCerrarSesion() throws Exception {
        mvc.perform(get("/api/consultores/sesion").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("LUCIA"));
        mvc.perform(delete("/api/consultores/sesion").session(sesion)).andExpect(status().isNoContent());
        mvc.perform(get("/api/consultores/sesion")).andExpect(status().isUnauthorized());
    }

    // =====================================================================
    // CU020 / CU021
    // =====================================================================

    @Test
    void listasDesplegablesDePreguntas() throws Exception {
        mvc.perform(get("/api/competencias").session(sesion)).andExpect(jsonPath("$", hasSize(7)));
        mvc.perform(get("/api/factores").param("codigoCompetencia", "C02").session(sesion))
                .andExpect(jsonPath("$[*].codigo", org.hamcrest.Matchers.contains("F03", "F04")));
        mvc.perform(get("/api/opciones-respuesta").session(sesion)).andExpect(status().isOk());
        mvc.perform(get("/api/opciones-respuesta/FRECUENCIA").session(sesion))
                .andExpect(jsonPath("$.items", hasSize(5)));
        mvc.perform(get("/api/opciones-respuesta/NO EXISTE").session(sesion)).andExpect(status().isNotFound());
    }

    @Test
    void buscarPreguntasConFiltros() throws Exception {
        mvc.perform(get("/api/preguntas").session(sesion)).andExpect(jsonPath("$", hasSize(28)));
        // el filtro se convierte a mayúsculas en el servidor
        mvc.perform(get("/api/preguntas").param("nombre", "equipo").session(sesion))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/preguntas").param("codigoCompetencia", "C01").param("codigoFactor", "F01").session(sesion))
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void altaDePreguntaConErroresYExitosa() throws Exception {
        mvc.perform(post("/api/preguntas").session(sesion).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasSize(4)));

        String pregunta = """
                {"codigoFactor":"F01","nombre":"liderazgo situacional","enunciado":"¿adapta su estilo?",
                 "nombreOpcionRespuesta":"FRECUENCIA",
                 "ponderaciones":[{"ordenItem":1,"ponderacion":0},{"ordenItem":2,"ponderacion":1},
                   {"ordenItem":3,"ponderacion":2},{"ordenItem":4,"ponderacion":3},{"ordenItem":5,"ponderacion":4}]}
                """;
        mvc.perform(post("/api/preguntas").session(sesion).contentType(MediaType.APPLICATION_JSON).content(pregunta))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descripcion", containsString("LIDERAZGO SITUACIONAL")));
    }

    // =====================================================================
    // CU025
    // =====================================================================

    @Test
    void evaluarCandidatosDeInicioAFin() throws Exception {
        mvc.perform(get("/api/candidatos").param("apellido", "garc").session(sesion))
                .andExpect(jsonPath("$[0].nroCandidato").value(16));

        // 6.A
        mvc.perform(get("/api/cuestionarios/activos").param("nrosCandidatos", "5", "8", "16").session(sesion))
                .andExpect(jsonPath("$", hasSize(2)));

        mvc.perform(get("/api/puestos").session(sesion)).andExpect(jsonPath("$", hasSize(6)));
        mvc.perform(get("/api/puestos/3030/competencias").session(sesion))
                .andExpect(jsonPath("$[?(@.codigoCompetencia == 'C06')].evaluable").value(false));

        String claves = mvc.perform(post("/api/cuestionarios/claves").session(sesion)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nrosCandidatos\":[16,17]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andReturn().getResponse().getContentAsString();

        String evaluacion = "{\"codigoPuesto\":\"6060\",\"candidatos\":" + claves + "}";
        String creada = mvc.perform(post("/api/evaluaciones").session(sesion)
                        .contentType(MediaType.APPLICATION_JSON).content(evaluacion))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(creada);
        assertThat(json.get("nombreArchivo").asText()).endsWith("-ANALISTA DE DATOS.xls");

        // Ya tienen cuestionario ACTIVO: no se pueden volver a evaluar (409)
        mvc.perform(post("/api/evaluaciones").session(sesion).contentType(MediaType.APPLICATION_JSON).content(evaluacion))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/evaluaciones/" + json.get("idEvaluacion").asInt() + "/exportacion")
                        .param("nombreArchivo", "claves").session(sesion))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/vnd.ms-excel"))
                .andExpect(header().string("Content-Disposition", containsString(".xls")));
    }

    // =====================================================================
    // CU028
    // =====================================================================

    @Test
    void emitirOrdenDeMerito() throws Exception {
        mvc.perform(get("/api/empresas").session(sesion)).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/evaluaciones/puestos").param("empresa", "FOLDER IT").session(sesion))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/evaluaciones").param("codigoPuesto", "7845").session(sesion))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/evaluaciones").param("codigoPuesto", "1515").session(sesion))
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(post("/api/evaluaciones/orden-merito").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoPuesto\":\"1515\",\"todasLasEvaluaciones\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombrePuesto").value("PROGRAMADOR"))
                .andExpect(jsonPath("$.candidatos", hasSize(10)))
                .andExpect(jsonPath("$.candidatos[0].apellido").value("PÉREZ"));
        mvc.perform(post("/api/evaluaciones/orden-merito").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoPuesto\":\"1515\",\"idsEvaluaciones\":[]}"))
                .andExpect(status().isBadRequest());
    }
}

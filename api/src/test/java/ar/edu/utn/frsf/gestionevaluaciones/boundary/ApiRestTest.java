package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de la API REST (capa boundary) con la base H2 de prueba y el LDAP embebido. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiRestTest {

    @Autowired
    private MockMvc mvc;

    private MockHttpSession sesionConsultor;

    @BeforeEach
    void iniciarSesionConsultor() throws Exception {
        sesionConsultor = new MockHttpSession();
        mvc.perform(post("/api/autenticacion/consultor").session(sesionConsultor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"lferrari\",\"contrasena\":\"Ferrari2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreUsuario", is("LFERRARI")));
    }

    @Nested
    class CU001 {

        @Test
        void sinSesionLosServiciosDelConsultorRespondenNoAutorizado() throws Exception {
            for (String url : new String[]{"/api/preguntas", "/api/evaluaciones/funciones", "/api/orden-merito/puestos"}) {
                mvc.perform(get(url))
                        .andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.tipo", is("ERROR")));
            }
        }

        @Test
        void contrasenaIncorrectaInformaElError() throws Exception {
            mvc.perform(post("/api/autenticacion/consultor").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"usuario\":\"LFERRARI\",\"contrasena\":\"otra\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.descripcion", is(PantallaAutenticacion.MENSAJE_CONSULTOR_INVALIDO)));
        }

        @Test
        void laSesionDevuelveAlConsultorYSeCierra() throws Exception {
            mvc.perform(get("/api/autenticacion/sesion").session(sesionConsultor))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.apellido", is("FERRARI")));
            mvc.perform(post("/api/autenticacion/cerrar-sesion").session(sesionConsultor))
                    .andExpect(status().isNoContent());
            mvc.perform(get("/api/autenticacion/sesion")).andExpect(status().isUnauthorized());
        }

        @Test
        void candidatoConClaveInvalidaNoIngresa() throws Exception {
            mvc.perform(post("/api/autenticacion/candidato").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tipoDocumento\":\"DNI\",\"nroDocumento\":\"42111001\",\"claveIngreso\":\"OTRA0000\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.descripcion", is(PantallaAutenticacion.MENSAJE_CANDIDATO_INVALIDO)));
        }
    }

    @Nested
    class CU020yCU021 {

        @Test
        void buscaPreguntasConFiltrosEnMayusculas() throws Exception {
            mvc.perform(get("/api/preguntas").session(sesionConsultor).param("codigoCompetencia", "c01"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()", greaterThan(0)));
            mvc.perform(get("/api/preguntas/factores").session(sesionConsultor).param("codigoCompetencia", "C02"))
                    .andExpect(jsonPath("$[*].codigo", hasSize(2)));
        }

        @Test
        void altaConDatosIncompletosDevuelveTodosLosErrores() throws Exception {
            mvc.perform(post("/api/preguntas").session(sesionConsultor).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nombre\":\"\",\"enunciado\":\"\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.length()", greaterThan(2)));
        }

        @Test
        void opcionDeRespuestaInexistenteRespondeNoEncontrado() throws Exception {
            mvc.perform(get("/api/preguntas/opciones-respuesta/NO EXISTE").session(sesionConsultor))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    class CU025 {

        @Test
        void flujoCompletoGeneraClavesRegistraYExporta() throws Exception {
            mvc.perform(get("/api/evaluaciones/funciones").session(sesionConsultor))
                    .andExpect(jsonPath("$.length()", greaterThan(0)));
            String seleccion = "{\"codigoPuesto\":\"7845\",\"nrosCandidatos\":[16]}";
            mvc.perform(post("/api/evaluaciones/verificacion").session(sesionConsultor)
                            .contentType(MediaType.APPLICATION_JSON).content(seleccion))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/evaluaciones/claves").session(sesionConsultor)
                            .contentType(MediaType.APPLICATION_JSON).content(seleccion))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].claveIngreso").isNotEmpty());
            String respuesta = mvc.perform(post("/api/evaluaciones").session(sesionConsultor))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.nombreArchivo", containsString(".xls")))
                    .andReturn().getResponse().getContentAsString();
            String id = respuesta.replaceAll(".*\"idEvaluacion\":(\\d+).*", "$1");
            mvc.perform(get("/api/evaluaciones/" + id + "/exportacion").session(sesionConsultor))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", "application/vnd.ms-excel"));
        }

        @Test
        void sinCandidatosOSinFuncionInformaElError() throws Exception {
            mvc.perform(post("/api/evaluaciones/verificacion").session(sesionConsultor)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"nrosCandidatos\":[]}"))
                    .andExpect(status().isBadRequest());
            mvc.perform(post("/api/evaluaciones/claves").session(sesionConsultor)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"codigoPuesto\":\"X\",\"nrosCandidatos\":[16]}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.descripcion", is(PantallaEvaluarCandidatos.MENSAJE_SIN_FUNCION)));
            mvc.perform(post("/api/evaluaciones").session(sesionConsultor)).andExpect(status().isBadRequest());
        }
    }

    @Nested
    class CU026 {

        @Test
        void candidatoActivoVeInstruccionesYRespondeElPrimerBloque() throws Exception {
            MockHttpSession sesion = new MockHttpSession();
            mvc.perform(post("/api/autenticacion/candidato").session(sesion).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tipoDocumento\":\"DNI\",\"nroDocumento\":\"42111001\",\"claveIngreso\":\"activa27\"}"))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/cuestionario/ingreso").session(sesion))
                    .andExpect(jsonPath("$.paso", is("INSTRUCCIONES")));
            mvc.perform(get("/api/cuestionario/instrucciones").session(sesion))
                    .andExpect(jsonPath("$.tiempoTotal", is("00:20:00")));
            mvc.perform(post("/api/cuestionario/aceptar").session(sesion))
                    .andExpect(jsonPath("$.paso", is("BLOQUE")));
            mvc.perform(get("/api/cuestionario/bloque").session(sesion))
                    .andExpect(jsonPath("$.bloque.nroBloque", is(1)))
                    .andExpect(jsonPath("$.bloque.preguntas.length()", greaterThan(0)));
            // 6.A: sin responder se queda en el mismo bloque
            mvc.perform(post("/api/cuestionario/bloque").session(sesion).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"respuestas\":[]}"))
                    .andExpect(jsonPath("$.alertaAuditiva", is(true)))
                    .andExpect(jsonPath("$.preguntasSinResponder.length()", greaterThan(0)));
        }

        @Test
        void sinAutenticarNoHayCuestionario() throws Exception {
            mvc.perform(post("/api/cuestionario/ingreso")).andExpect(status().isUnauthorized());
            mvc.perform(get("/api/cuestionario/bloque")).andExpect(status().isUnauthorized());
        }

        @Test
        void cuestionarioActivoVencidoTerminaSinContestar() throws Exception {
            MockHttpSession sesion = new MockHttpSession();
            mvc.perform(post("/api/autenticacion/candidato").session(sesion).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tipoDocumento\":\"DNI\",\"nroDocumento\":\"42111002\",\"claveIngreso\":\"VENCID38\"}"))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/cuestionario/ingreso").session(sesion))
                    .andExpect(jsonPath("$.paso", is("FIN")))
                    .andExpect(jsonPath("$.estado", is("SIN_CONTESTAR")))
                    .andExpect(jsonPath("$.mensaje", is(PantallaCompletarCuestionario.MENSAJE_TIEMPO_ESPERA)));
        }
    }

    @Nested
    class CU028 {

        @Test
        void emiteElOrdenDeMeritoDeTodasLasEvaluaciones() throws Exception {
            mvc.perform(get("/api/orden-merito/lista-empresas").session(sesionConsultor))
                    .andExpect(jsonPath("$.length()", greaterThan(0)));
            mvc.perform(get("/api/orden-merito/puestos").session(sesionConsultor).param("codigo", "1515"))
                    .andExpect(jsonPath("$[*].codigo", everyItem(containsString("1515"))));
            mvc.perform(get("/api/orden-merito/puestos/1515/evaluaciones").session(sesionConsultor))
                    .andExpect(jsonPath("$.length()", greaterThan(0)));
            mvc.perform(post("/api/orden-merito").session(sesionConsultor).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"codigoPuesto\":\"1515\",\"todasLasEvaluaciones\":true}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.candidatos.length()", greaterThan(0)));
        }

        @Test
        void puestoSinEvaluacionesInformaElMensaje() throws Exception {
            mvc.perform(get("/api/orden-merito/puestos/7845/evaluaciones").session(sesionConsultor))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.descripcion", is(PantallaOrdenMerito.MENSAJE_SIN_EVALUACIONES)));
            mvc.perform(post("/api/orden-merito").session(sesionConsultor).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"codigoPuesto\":\"1515\",\"idsEvaluaciones\":[]}"))
                    .andExpect(status().isBadRequest());
        }
    }
}

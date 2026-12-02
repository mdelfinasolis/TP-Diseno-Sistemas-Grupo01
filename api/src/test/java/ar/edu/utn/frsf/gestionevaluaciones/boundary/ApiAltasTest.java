package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import ar.edu.utn.frsf.gestionevaluaciones.dao.RegistroAuditoriaDAO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.ACCIONAUDITORIA;
import ar.edu.utn.frsf.gestionevaluaciones.entity.RegistroAuditoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de la API de CU009, CU013, CU017, CU022, CU023, CU024 y CU029. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiAltasTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private RegistroAuditoriaDAO registroAuditoriaDAO;

    private MockHttpSession sesion;

    @BeforeEach
    void iniciarSesionConsultor() throws Exception {
        sesion = new MockHttpSession();
        mvc.perform(post("/api/autenticacion/consultor").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"TBIANCHI\",\"contrasena\":\"Bianchi.2026\"}"))
                .andExpect(status().isOk());
    }

    private ResultActions enviar(String metodo, String url, String json) throws Exception {
        var pedido = switch (metodo) {
            case "PUT" -> put(url);
            case "DELETE" -> delete(url);
            default -> post(url);
        };
        return mvc.perform(pedido.session(sesion).contentType("application/json;charset=UTF-8").content(json));
    }

    @Nested
    class CU009 {

        @Test
        void creaElPuestoConSusCompetencias() throws Exception {
            enviar("POST", "/api/puestos", """
                    {"codigo":"8080","nombre":"tester","descripcion":"pruebas","idEmpresa":1,
                     "competencias":[{"codigoCompetencia":"C02","ponderacionMinima":5},
                                     {"codigoCompetencia":"C03","ponderacionMinima":7}]}""")
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.descripcion", containsString("El puesto TESTER se ha creado correctamente")));
            mvc.perform(get("/api/evaluaciones/funciones/8080/competencias").session(sesion))
                    .andExpect(jsonPath("$.length()", is(2)));
        }

        @Test
        void informaTodasLasOmisionesYLosDuplicados() throws Exception {
            enviar("POST", "/api/puestos", "{\"competencias\":[]}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.length()", is(5)));
            enviar("POST", "/api/puestos", """
                    {"codigo":"1515","nombre":"PROGRAMADOR","descripcion":"X","idEmpresa":1,
                     "competencias":[{"codigoCompetencia":"C02","ponderacionMinima":11},
                                     {"codigoCompetencia":"C02","ponderacionMinima":3}]}""")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores", hasItem("Ya existe un puesto con el código 1515.")))
                    .andExpect(jsonPath("$.errores", hasItem("Ya existe un puesto con el nombre PROGRAMADOR.")))
                    .andExpect(jsonPath("$.errores.length()", is(4)));
        }
    }

    @Nested
    class CU013yCU017 {

        @Test
        void creaLaCompetenciaYLuegoSusFactoresEnOrden() throws Exception {
            enviar("POST", "/api/competencias", "{\"codigo\":\"C90\",\"nombre\":\"empatía\",\"descripcion\":\"x\"}")
                    .andExpect(status().isCreated());
            enviar("POST", "/api/competencias", "{\"codigo\":\"C90\",\"nombre\":\"EMPATÍA\",\"descripcion\":\"x\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores.length()", is(2)));
            mvc.perform(get("/api/factores/ordenes-disponibles").session(sesion).param("codigoCompetencia", "C90"))
                    .andExpect(jsonPath("$", is(List.of(1))));
            enviar("POST", "/api/factores", """
                    {"codigo":"F90","nombre":"escucha","descripcion":"x","nroOrden":1,"codigoCompetencia":"C90"}""")
                    .andExpect(status().isCreated());
            enviar("POST", "/api/factores", """
                    {"codigo":"F91","nombre":"escucha","descripcion":"x","nroOrden":1,"codigoCompetencia":"C90"}""")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores", hasItem("El nro de orden 1 ya existe para la competencia seleccionada.")));
            mvc.perform(get("/api/factores").session(sesion).param("codigoCompetencia", "C90"))
                    .andExpect(jsonPath("$[0].nroOrden", is(1)));
        }
    }

    @Nested
    class CU022yCU023 {

        @Test
        void modificaLaPreguntaYRegistraLaAuditoria() throws Exception {
            mvc.perform(get("/api/preguntas/P001").session(sesion))
                    .andExpect(jsonPath("$.codigoFactor", is("F01")))
                    .andExpect(jsonPath("$.items.length()", is(5)));
            enviar("PUT", "/api/preguntas/P001", """
                    {"nombre":"decisiones urgentes","enunciado":"¿toma decisiones urgentes?","nombreOpcionRespuesta":"FRECUENCIA",
                     "ponderaciones":[{"ordenItem":1,"ponderacion":0},{"ordenItem":2,"ponderacion":1},
                                      {"ordenItem":3,"ponderacion":2},{"ordenItem":4,"ponderacion":3},
                                      {"ordenItem":5,"ponderacion":4}]}""")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.descripcion", is("La operación ha culminado con éxito")));
            mvc.perform(get("/api/preguntas/P001").session(sesion))
                    .andExpect(jsonPath("$.nombre", is("DECISIONES URGENTES")))
                    .andExpect(jsonPath("$.items[4].ponderacion", is(4.0)));
            assertThat(registroAuditoriaDAO.buscarPorUsuario("TBIANCHI"))
                    .extracting(RegistroAuditoria::getAccion, RegistroAuditoria::getIdentificadorEntidad)
                    .containsExactly(org.assertj.core.groups.Tuple.tuple(ACCIONAUDITORIA.MODIFICACION, "P001"));
        }

        @Test
        void preguntaRepetidaEnElFactorPoneElFocoEnElNombre() throws Exception {
            enviar("PUT", "/api/preguntas/P001", """
                    {"nombre":"ASUMIR RESPONSABILIDAD","enunciado":"OTRO TEXTO","nombreOpcionRespuesta":"FRECUENCIA",
                     "ponderaciones":[{"ordenItem":1,"ponderacion":10}]}""")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campoConFoco", is("nombre")));
        }

        @Test
        void daDeBajaLaPreguntaYRegistraLaAuditoria() throws Exception {
            enviar("DELETE", "/api/preguntas/P002", "")
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.descripcion",
                            is("Los datos de la pregunta ASUMIR RESPONSABILIDAD han sido eliminados del sistema.")));
            mvc.perform(get("/api/preguntas/P002").session(sesion)).andExpect(status().isNotFound());
            enviar("DELETE", "/api/preguntas/P002", "").andExpect(status().isNotFound());
            assertThat(registroAuditoriaDAO.buscarPorEntidad("PREGUNTA"))
                    .anySatisfy(r -> {
                        assertThat(r.getAccion()).isEqualTo(ACCIONAUDITORIA.BAJA);
                        assertThat(r.getUsuarioResponsable()).isEqualTo("TBIANCHI");
                        assertThat(r.getFechaHora()).isNotNull();
                    });
        }
    }

    @Nested
    class CU024yCU029 {

        @Test
        void buscaPorNombreConContieneYCreaUnaOpcion() throws Exception {
            mvc.perform(get("/api/opciones-respuesta").session(sesion).param("nombre", "frec"))
                    .andExpect(jsonPath("$.length()", is(1)))
                    .andExpect(jsonPath("$[0].nombre", is("FRECUENCIA")));
            mvc.perform(get("/api/opciones-respuesta").session(sesion))
                    .andExpect(jsonPath("$.length()", is(2)));
            enviar("POST", "/api/opciones-respuesta", """
                    {"nombre":"sí o no","descripcion":"binaria","items":[{"orden":1,"descripcion":"sí"},{"orden":2,"descripcion":"no"}]}""")
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.descripcion", containsString("La opción SÍ O NO se ha creado correctamente")));
            mvc.perform(get("/api/preguntas/opciones-respuesta/SÍ O NO").session(sesion))
                    .andExpect(jsonPath("$.items.length()", is(2)));
        }

        @Test
        void validaNombreOrdenConsecutivoYDescripcionesRepetidas() throws Exception {
            enviar("POST", "/api/opciones-respuesta", """
                    {"nombre":"ACUERDO","descripcion":"x","items":[{"orden":1,"descripcion":"A"},{"orden":3,"descripcion":"a"}]}""")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errores", hasItem("La opción de respuesta ACUERDO ya existe.")))
                    .andExpect(jsonPath("$.errores", hasItem("El orden de visualización debe ser consecutivo (1, 2, 3, ...).")))
                    .andExpect(jsonPath("$.errores",
                            hasItem("La descripción de una opción está más de una vez en la opción de respuesta.")));
        }
    }
}

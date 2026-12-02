package ar.edu.utn.frsf.gestionevaluaciones.boundary;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** CU006 - Importar candidatos con el archivo de ejemplo del repositorio. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiImportacionTest {

    @Autowired
    private MockMvc mvc;

    private MockHttpSession sesion;

    @BeforeEach
    void iniciarSesionConsultor() throws Exception {
        sesion = new MockHttpSession();
        mvc.perform(post("/api/autenticacion/consultor").session(sesion).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuario\":\"CROSSI\",\"contrasena\":\"Rossi#2026\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void importaElArchivoDeEjemploYDevuelveLaEstadistica() throws Exception {
        byte[] contenido = Files.readAllBytes(Path.of("ejemplos", "candidatos.csv"));
        mvc.perform(multipart("/api/candidatos/importacion")
                        .file(new MockMultipartFile("archivo", "candidatos.csv", "text/csv", contenido))
                        .session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidatosCreados", is(3)))
                .andExpect(jsonPath("$.candidatosActualizados", is(1)))
                .andExpect(jsonPath("$.candidatosEliminados", is(1)))
                .andExpect(jsonPath("$.errores.length()", is(2)))
                .andExpect(jsonPath("$.errores[0]", is("Línea 7: falta el nombre.")));
        mvc.perform(get("/api/evaluaciones/candidatos").session(sesion).param("nroCandidato", "16"))
                .andExpect(jsonPath("$[0].nombre", is("ANA MARÍA")));
        mvc.perform(get("/api/evaluaciones/candidatos").session(sesion).param("nroCandidato", "17"))
                .andExpect(jsonPath("$.length()", is(0)));
    }

    @Test
    void rechazaArchivosSinElFormatoEsperado() throws Exception {
        mvc.perform(multipart("/api/candidatos/importacion")
                        .file(new MockMultipartFile("archivo", "datos.csv", "text/csv",
                                "a;b;c\n1;2;3\n".getBytes(StandardCharsets.UTF_8)))
                        .session(sesion))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.descripcion", containsString("no tiene el formato esperado")));
        mvc.perform(multipart("/api/candidatos/importacion")
                        .file(new MockMultipartFile("archivo", "datos.txt", "text/plain", "x".getBytes(StandardCharsets.UTF_8)))
                        .session(sesion))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.descripcion", is(PantallaImportarCandidatos.MENSAJE_SIN_ARCHIVO)));
    }

    @Test
    void documentoDeOtroCandidatoSeInformaComoError() throws Exception {
        String csv = "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;Fecha nacimiento;Genero;"
                + "Nacionalidad;Email;Escolaridad;Eliminado\n"
                + "200;Copia;Juan;30111222;DNI;1985-03-12;H;Argentina;;;False\n";
        mvc.perform(multipart("/api/candidatos/importacion")
                        .file(new MockMultipartFile("archivo", "c.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                        .session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidatosCreados", is(0)))
                .andExpect(jsonPath("$.errores[0]", containsString("ya corresponde al candidato 1")));
    }
}

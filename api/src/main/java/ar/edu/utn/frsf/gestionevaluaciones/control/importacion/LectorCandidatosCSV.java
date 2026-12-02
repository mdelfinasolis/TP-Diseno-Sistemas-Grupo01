package ar.edu.utn.frsf.gestionevaluaciones.control.importacion;

import ar.edu.utn.frsf.gestionevaluaciones.dto.entrada.CandidatoImportadoDTO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.GENERO;
import ar.edu.utn.frsf.gestionevaluaciones.entity.TIPODOCUMENTO;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CU006: lee el archivo .csv del sistema de gestión de candidatos y CV. La primera fila tiene los nombres
 * de las columnas y los valores se separan con punto y coma (;). Las filas con datos inválidos se
 * informan y no se importan.
 */
@Component
public class LectorCandidatosCSV {

    static final String SEPARADOR = ";";
    static final List<String> COLUMNAS = List.of("NRO CANDIDATO", "APELLIDO", "NOMBRE", "NRO DOCUMENTO",
            "TIPO DOCUMENTO", "FECHA NACIMIENTO", "GENERO", "NACIONALIDAD", "EMAIL", "ESCOLARIDAD", "ELIMINADO");
    private static final char BOM = '\uFEFF';

    /**
     * Lee todas las filas del archivo.
     *
     * @param contenido archivo en UTF-8
     * @return filas válidas y errores por línea
     * @throws ArchivoInvalidoException si está vacío o el encabezado no tiene las columnas esperadas
     */
    public LecturaCandidatos leer(InputStream contenido) {
        List<CandidatoImportadoDTO> registros = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(contenido, StandardCharsets.UTF_8))) {
            String primeraLinea = lector.readLine();
            validarEncabezado(primeraLinea);
            String linea;
            int nroLinea = 1;
            while ((linea = lector.readLine()) != null) {
                nroLinea++;
                if (linea.isBlank()) {
                    continue;
                }
                try {
                    registros.add(parsearLinea(nroLinea, linea));
                } catch (LineaInvalidaException e) {
                    errores.add("Línea " + nroLinea + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo", e);
        }
        return new LecturaCandidatos(registros, errores);
    }

    /** Verifica que la primera fila tenga las 11 columnas en el orden del enunciado (sin distinguir tildes ni mayúsculas). */
    void validarEncabezado(String primeraLinea) {
        if (primeraLinea == null || primeraLinea.isBlank()) {
            throw new ArchivoInvalidoException("El archivo está vacío.");
        }
        String[] columnas = primeraLinea.replace(String.valueOf(BOM), "").split(SEPARADOR, -1);
        boolean coincide = columnas.length == COLUMNAS.size();
        for (int i = 0; coincide && i < columnas.length; i++) {
            coincide = normalizarEncabezado(columnas[i]).startsWith(COLUMNAS.get(i));
        }
        if (!coincide) {
            throw new ArchivoInvalidoException("El archivo no tiene el formato esperado: la primera fila debe tener"
                    + " las columnas " + String.join(";", COLUMNAS) + ".");
        }
    }

    /** Interpreta una fila; lanza LineaInvalidaException con el motivo si algún dato no es válido. */
    CandidatoImportadoDTO parsearLinea(int nroLinea, String linea) {
        String[] v = linea.split(SEPARADOR, -1);
        if (v.length != COLUMNAS.size()) {
            throw new LineaInvalidaException("tiene " + v.length + " columnas y se esperaban " + COLUMNAS.size() + ".");
        }
        for (int i = 0; i < v.length; i++) {
            v[i] = limpiar(v[i]);
        }
        int nroCandidato = entero(v[0], "el nro de candidato");
        String apellido = obligatorio(v[1], "el apellido").toUpperCase(Locale.ROOT);
        String nombre = obligatorio(v[2], "el nombre").toUpperCase(Locale.ROOT);
        String nroDocumento = obligatorio(v[3], "el nro de documento").toUpperCase(Locale.ROOT);
        TIPODOCUMENTO tipo = enumerado(TIPODOCUMENTO.class, v[4], "el tipo de documento (DNI, LE, LC o PP)");
        LocalDate fechaNacimiento = fecha(v[5]);
        GENERO genero = v[6].isEmpty() ? null : enumerado(GENERO.class, v[6], "el género (H o M)");
        boolean eliminado = booleano(v[10]);
        return new CandidatoImportadoDTO(nroLinea, nroCandidato, apellido, nombre, nroDocumento, tipo,
                fechaNacimiento, genero, opcional(v[7]), opcional(v[8]), opcional(v[9]), eliminado);
    }

    private static String limpiar(String valor) {
        String limpio = valor.trim();
        if (limpio.length() >= 2 && limpio.startsWith("\"") && limpio.endsWith("\"")) {
            limpio = limpio.substring(1, limpio.length() - 1).trim();
        }
        return limpio;
    }

    private static String normalizarEncabezado(String columna) {
        String sinTildes = Normalizer.normalize(limpiar(columna), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.toUpperCase(Locale.ROOT).replace('_', ' ').replace('.', ' ')
                .replaceAll("\\bDE\\b", " ").replaceAll("\\s+", " ").trim();
    }

    private static String obligatorio(String valor, String campo) {
        if (valor.isEmpty()) {
            throw new LineaInvalidaException("falta " + campo + ".");
        }
        return valor;
    }

    private static String opcional(String valor) {
        return valor.isEmpty() ? null : valor.toUpperCase(Locale.ROOT);
    }

    private static int entero(String valor, String campo) {
        try {
            int numero = Integer.parseInt(obligatorio(valor, campo));
            if (numero <= 0) {
                throw new LineaInvalidaException(campo + " debe ser mayor que 0.");
            }
            return numero;
        } catch (NumberFormatException e) {
            throw new LineaInvalidaException(campo + " no es un número.");
        }
    }

    private static <E extends Enum<E>> E enumerado(Class<E> tipo, String valor, String campo) {
        try {
            return Enum.valueOf(tipo, obligatorio(valor, campo).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new LineaInvalidaException(campo + " no es válido: " + valor + ".");
        }
    }

    private static LocalDate fecha(String valor) {
        if (valor.isEmpty()) {
            return null;
        }
        try {
            LocalDate fecha = LocalDate.parse(valor);
            if (fecha.isAfter(LocalDate.now())) {
                throw new LineaInvalidaException("la fecha de nacimiento es posterior a hoy.");
            }
            return fecha;
        } catch (DateTimeParseException e) {
            throw new LineaInvalidaException("la fecha de nacimiento debe tener el formato aaaa-mm-dd.");
        }
    }

    private static boolean booleano(String valor) {
        if ("TRUE".equalsIgnoreCase(valor)) {
            return true;
        }
        if ("FALSE".equalsIgnoreCase(valor) || valor.isEmpty()) {
            return false;
        }
        throw new LineaInvalidaException("eliminado debe ser True o False.");
    }
}

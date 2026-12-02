package ar.edu.utn.frsf.gestionevaluaciones.control;

import java.util.List;

/** Validaciones de campos de texto compartidas por los gestores (obligatorios y longitud máxima). */
final class ValidacionTexto {

    private ValidacionTexto() {
    }

    /** @return true si el texto es null o solo tiene espacios */
    static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    /**
     * Agrega un error si el campo obligatorio está vacío o si supera la longitud máxima.
     *
     * @param errores  lista donde se acumulan los errores
     * @param valor    valor ingresado
     * @param campo    nombre del campo con su artículo (por ejemplo "el código")
     * @param longitud longitud máxima
     */
    static void obligatorio(List<String> errores, String valor, String campo, int longitud) {
        if (vacio(valor)) {
            errores.add("Falta ingresar " + campo + ".");
        } else {
            longitudMaxima(errores, valor, campo, longitud);
        }
    }

    /** Agrega un error si el valor (opcional) supera la longitud máxima. */
    static void longitudMaxima(List<String> errores, String valor, String campo, int longitud) {
        if (!vacio(valor) && valor.trim().length() > longitud) {
            errores.add(Character.toUpperCase(campo.charAt(0)) + campo.substring(1)
                    + " supera los " + longitud + " caracteres.");
        }
    }

    /** @return el texto sin espacios al principio ni al final, en mayúsculas (o null) */
    static String normalizar(String valor) {
        return vacio(valor) ? null : valor.trim().toUpperCase();
    }
}

package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

import java.util.List;

/**
 * CU009: datos de un nuevo puesto o función.
 *
 * @param codigo       código (único)
 * @param nombre       nombre (único)
 * @param descripcion  descripción
 * @param idEmpresa    empresa que solicita el puesto
 * @param competencias características del puesto: competencias y ponderación deseada
 */
public record PuestoEntradaDTO(String codigo, String nombre, String descripcion, Integer idEmpresa,
                               List<CompetenciaPuestoEntradaDTO> competencias) {

    public PuestoEntradaDTO {
        competencias = competencias == null ? List.of() : List.copyOf(competencias);
    }
}

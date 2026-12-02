package ar.edu.utn.frsf.gestionevaluaciones.dto.entrada;

import java.util.List;

/**
 * CU025: candidatos a evaluar y, cuando corresponde, la función o puesto elegido.
 *
 * @param codigoPuesto   código de la función o puesto (null al verificar los candidatos)
 * @param nrosCandidatos números de los candidatos seleccionados
 */
public record SeleccionCandidatosEntradaDTO(String codigoPuesto, List<Integer> nrosCandidatos) {

    public SeleccionCandidatosEntradaDTO {
        nrosCandidatos = nrosCandidatos == null ? List.of() : List.copyOf(nrosCandidatos);
    }
}

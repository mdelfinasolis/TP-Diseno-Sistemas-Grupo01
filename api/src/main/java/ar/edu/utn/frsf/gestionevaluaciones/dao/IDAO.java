package ar.edu.utn.frsf.gestionevaluaciones.dao;

import java.util.List;
import java.util.Optional;

/**
 * Interfaz genérica de persistencia (diagrama de clases, Capa de Persistencia).
 *
 * @param <T>  entidad persistida
 * @param <ID> tipo del identificador de la entidad
 */
public interface IDAO<T, ID> {

    void guardar(T entidad);

    void modificar(T entidad);

    void eliminarLogico(ID id);

    T buscarPorId(ID id);

    List<T> buscarTodos();

    /** @return la entidad con ese id, o vacío si no existe (evita exponer {@code null} a quien la busca) */
    default Optional<T> buscarOpcional(ID id) {
        return Optional.ofNullable(buscarPorId(id));
    }
}

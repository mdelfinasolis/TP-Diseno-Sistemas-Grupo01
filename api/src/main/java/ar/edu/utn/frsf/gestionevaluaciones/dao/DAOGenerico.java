package ar.edu.utn.frsf.gestionevaluaciones.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

/**
 * Patrón Template Method: implementación común de {@link IDAO} con JPA. Las operaciones genéricas
 * (guardar, modificar, buscar) se resuelven aquí y {@link #eliminarLogico(Object)} define el algoritmo
 * de la baja lógica, cuyo paso variable ({@link #marcarEliminado(Object)}) completa cada DAO concreto.
 *
 * @param <T>  entidad persistida
 * @param <ID> tipo del identificador de la entidad
 */
public abstract class DAOGenerico<T, ID> implements IDAO<T, ID> {

    @PersistenceContext
    protected EntityManager em;

    /** @return la clase de la entidad que persiste el DAO */
    protected abstract Class<T> getClaseEntidad();

    /**
     * Paso propio de cada entidad dentro de la baja lógica (por ejemplo, poner eliminada en true).
     *
     * @param entidad entidad a marcar
     */
    protected abstract void marcarEliminado(T entidad);

    @Override
    public void guardar(T entidad) {
        em.persist(entidad);
    }

    @Override
    public void modificar(T entidad) {
        em.merge(entidad);
    }

    @Override
    public T buscarPorId(ID id) {
        return id == null ? null : em.find(getClaseEntidad(), id);
    }

    @Override
    public List<T> buscarTodos() {
        String entidad = getClaseEntidad().getSimpleName();
        return em.createQuery("SELECT e FROM " + entidad + " e", getClaseEntidad()).getResultList();
    }

    /**
     * Método plantilla de la baja lógica: busca la entidad, la marca como eliminada y la guarda.
     * Si no existe, no hace nada.
     */
    @Override
    public final void eliminarLogico(ID id) {
        T entidad = buscarPorId(id);
        if (entidad == null) {
            return;
        }
        marcarEliminado(entidad);
        modificar(entidad);
    }

    /** @return true si el texto tiene algún carácter distinto de espacio */
    protected static boolean tieneValor(String valor) {
        return valor != null && !valor.isBlank();
    }
}

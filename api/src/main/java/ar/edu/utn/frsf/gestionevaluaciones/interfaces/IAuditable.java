package ar.edu.utn.frsf.gestionevaluaciones.interfaces;

/** Entidad cuyas altas, modificaciones y bajas pueden registrarse en la auditoría. */
public interface IAuditable {

    /** @return tipo de entidad que se registra (por ejemplo "PREGUNTA") */
    String obtenerTipoEntidad();

    /** @return identificador de la instancia (su código) */
    String obtenerIdentificador();
}

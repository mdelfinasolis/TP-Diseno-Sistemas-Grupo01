"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import Paginacion, { paginar } from "@/components/Paginacion";
import { Ventana } from "@/components/Mensajes";
import { IconoBuscar, IconoListado, IconoSalir } from "@/components/Iconos";
import { consulta, llamar } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import { useSesionConsultor } from "@/lib/useSesion";
import type { OpcionRespuestaListado } from "@/lib/tipos";

/** CU024 - Gestionar Opciones de Respuesta (Nuevo: CU029; Modificar y Eliminar: CU030/CU031 en construcción). */
export default function PantallaGestionOpcionesRespuesta() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const [nombre, setNombre] = useState("");
  const [opciones, setOpciones] = useState<OpcionRespuestaListado[] | null>(null);
  const [pagina, setPagina] = useState(1);
  const [seleccionada, setSeleccionada] = useState<string | null>(null);
  const [mensaje, setMensaje] = useState<string | null>(null);

  const buscar = async () => {
    const r = await llamar<OpcionRespuestaListado[]>("/api/opciones-respuesta" + consulta({ nombre }));
    if (r.ok) { setOpciones(r.datos); setPagina(1); setSeleccionada(null); }
    else setMensaje(r.error.descripcion ?? "No se pudo buscar.");
  };

  /** Modificar (CU030) y Eliminar (CU031) requieren una opción seleccionada. */
  const conSeleccion = (cu: string) => {
    if (!seleccionada) {
      emitirAlertaAuditiva();
      setMensaje("Debe seleccionar una opción de respuesta.");
      return;
    }
    router.push("/en-construccion?cu=" + cu + "&volver=/opciones-respuesta");
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  const vista = opciones ? paginar(opciones, pagina) : null;

  return (
    <>
      <Pantalla titulo="Opciones de Respuesta" icono={<IconoListado />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Opciones de respuesta"]]}>
        <form onSubmit={(e) => { e.preventDefault(); buscar(); }}>
          <div className="criterios">
            <Campo etiqueta="Nombre de la opción de respuesta" clase="campo-ancho">
              <input type="text" value={nombre} maxLength={100} autoFocus onChange={(e) => setNombre(e.target.value)} />
            </Campo>
          </div>
          <p className="nota">Se buscan las opciones cuyo nombre contiene el texto; sin texto se muestran todas.</p>
          <div className="acciones">
            <button type="button" className="boton boton-contorno" onClick={() => router.push("/opciones-respuesta/alta")}>Nuevo</button>
            <button type="submit" className="boton boton-primario" data-boton-defecto><IconoBuscar /> Buscar</button>
          </div>
        </form>

        {vista && (
          <div className="recuadro">
            <h2>Opciones de respuesta</h2>
            <table className="grilla">
              <thead><tr><th className="seleccion" /><th>Nombre</th><th>Descripción</th></tr></thead>
              <tbody>
                {vista.filas.length === 0 && <tr className="vacia"><td colSpan={3}>No se encontraron opciones de respuesta.</td></tr>}
                {vista.filas.map((o) => (
                  <tr key={o.nombre} className={"seleccionable" + (seleccionada === o.nombre ? " fila-seleccionada" : "")}
                      onClick={() => setSeleccionada(o.nombre)}>
                    <td className="seleccion">
                      <input type="radio" name="opcion" checked={seleccionada === o.nombre} aria-label={o.nombre}
                             onChange={() => setSeleccionada(o.nombre)} />
                    </td>
                    <td>{o.nombre}</td><td>{o.descripcion}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            <Paginacion total={opciones!.length} pagina={vista.pagina} totalPaginas={vista.totalPaginas} alCambiar={setPagina} />
            <div className="acciones">
              <button type="button" className="boton boton-secundario" onClick={() => conSeleccion("CU030")}>Modificar</button>
              <button type="button" className="boton boton-secundario" onClick={() => conSeleccion("CU031")}>Eliminar</button>
            </div>
          </div>
        )}

        <div className="acciones">
          <button type="button" className="boton boton-contorno" onClick={() => router.push("/menu")}><IconoSalir /> Salir</button>
        </div>
      </Pantalla>
      {mensaje && <Ventana alCerrar={() => setMensaje(null)}><p>{mensaje}</p></Ventana>}
    </>
  );
}

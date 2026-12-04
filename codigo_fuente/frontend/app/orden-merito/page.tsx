"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import Paginacion, { paginar } from "@/components/Paginacion";
import { Ventana } from "@/components/Mensajes";
import { IconoBuscar, IconoListado, IconoSalir } from "@/components/Iconos";
import { consulta, llamar } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import { useSesionConsultor } from "@/lib/useSesion";
import type { CandidatoOrdenMerito, EmpresaListado, EstadoCuestionario, EvaluacionListado, OrdenMerito, PuestoListado, PuestoOrdenMerito } from "@/lib/tipos";

const fecha = (valor: string | null) => (valor ? new Date(valor).toLocaleString("es-AR", { dateStyle: "short", timeStyle: "short" }) : "-");
const ESTADOS: Record<EstadoCuestionario, string> = {
  ACTIVO: "Activo", EN_PROCESO: "En proceso", COMPLETO: "Completo", INCOMPLETO: "Incompleto", SIN_CONTESTAR: "Sin contestar",
};

/**
 * CU028 - Emitir orden de mérito: puesto, evaluaciones (o TODAS) y listado de candidatos para imprimir.
 * API: GET /api/puestos, GET /api/empresas, GET /api/evaluaciones/puestos, GET /api/evaluaciones?codigoPuesto=
 * y POST /api/evaluaciones/orden-merito.
 */
export default function PantallaOrdenMerito() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const [listaPuestos, setListaPuestos] = useState<PuestoListado[]>([]);
  const [listaEmpresas, setListaEmpresas] = useState<EmpresaListado[]>([]);
  const [codigo, setCodigo] = useState("");
  const [nombre, setNombre] = useState("");
  const [empresa, setEmpresa] = useState("");
  const [puestos, setPuestos] = useState<PuestoOrdenMerito[] | null>(null);
  const [pagina, setPagina] = useState(1);
  const [puestoElegido, setPuestoElegido] = useState<PuestoOrdenMerito | null>(null);
  const [evaluaciones, setEvaluaciones] = useState<EvaluacionListado[] | null>(null);
  const [idsElegidos, setIdsElegidos] = useState<number[]>([]);
  const [orden, setOrden] = useState<OrdenMerito | null>(null);
  const [mensaje, setMensaje] = useState<string | null>(null);

  useEffect(() => {
    llamar<PuestoListado[]>("/api/puestos").then((r) => r.ok && setListaPuestos(r.datos));
    llamar<EmpresaListado[]>("/api/empresas").then((r) => r.ok && setListaEmpresas(r.datos));
  }, []);

  const buscar = async () => {
    const r = await llamar<PuestoOrdenMerito[]>("/api/evaluaciones/puestos" + consulta({ codigo, nombre, empresa }));
    if (r.ok) { setPuestos(r.datos); setPagina(1); setPuestoElegido(null); }
  };

  /** Botón "Emitir el orden de mérito": evaluaciones del puesto (6.A: sin evaluaciones). */
  const elegirPuesto = async () => {
    if (!puestoElegido) { emitirAlertaAuditiva(); setMensaje("Debe seleccionar un puesto."); return; }
    const r = await llamar<EvaluacionListado[]>("/api/evaluaciones" + consulta({ codigoPuesto: puestoElegido.codigo }));
    if (r.ok && r.datos.length > 0) { setEvaluaciones(r.datos); setIdsElegidos([]); }
    // alt [la lista de evaluaciones está vacía] (6.A)
    else { emitirAlertaAuditiva(); setMensaje(r.ok ? "El puesto seleccionado no posee evaluaciones." : r.error.descripcion ?? "Error"); }
  };

  const emitir = async (todas: boolean) => {
    if (!puestoElegido) return;
    if (!todas && idsElegidos.length === 0) { emitirAlertaAuditiva(); setMensaje("Debe seleccionar al menos una evaluación."); return; }
    const r = await llamar<OrdenMerito>("/api/evaluaciones/orden-merito", {
      method: "POST", json: { codigoPuesto: puestoElegido.codigo, idsEvaluaciones: todas ? [] : idsElegidos, todasLasEvaluaciones: todas },
    });
    if (r.ok) setOrden(r.datos);
    else { emitirAlertaAuditiva(); setMensaje(r.error.descripcion ?? "No se pudo emitir el orden de mérito."); }
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;

  if (orden) {
    const enOrden = orden.candidatos.filter((c) => c.estadoCuestionario === "COMPLETO" && c.cumpleMinimos);
    const noAlcanzan = orden.candidatos.filter((c) => c.estadoCuestionario === "COMPLETO" && !c.cumpleMinimos);
    const otros = orden.candidatos.filter((c) => c.estadoCuestionario !== "COMPLETO");
    return (
      <Pantalla titulo="Orden de mérito" icono={<IconoListado />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Orden de mérito", "/orden-merito"], ["Listado"]]}>
        <p className="encabezado-listado">Puesto: <strong>{orden.nombrePuesto}</strong> ({orden.codigoPuesto}) — {orden.empresa}</p>
        <p className="fecha-emision">Emitido el {fecha(orden.fechaEmision)}</p>
        <SeccionCandidatos titulo="Orden de mérito" filas={enOrden} conPuntaje />
        <SeccionCandidatos titulo="No alcanzan el puntaje mínimo" filas={noAlcanzan} conPuntaje />
        <SeccionCandidatos titulo="Cuestionarios incompletos o sin contestar" filas={otros} />
        <div className="acciones no-imprimir">
          <button type="button" className="boton boton-secundario" onClick={() => setOrden(null)}>Volver</button>
          <button type="button" className="boton boton-primario" autoFocus onClick={() => window.print()}>Imprimir</button>
        </div>
      </Pantalla>
    );
  }

  const vista = puestos ? paginar(puestos, pagina) : null;
  return (
    <>
      <Pantalla titulo="Emitir orden de mérito" icono={<IconoListado />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Orden de mérito"]]}>
        {!evaluaciones && (
          <>
            <form onSubmit={(e) => { e.preventDefault(); buscar(); }}>
              <div className="criterios">
                <Campo etiqueta="Código"><input type="text" value={codigo} maxLength={20} autoFocus onChange={(e) => setCodigo(e.target.value)} /></Campo>
                <Campo etiqueta="Nombre del puesto">
                  <select value={nombre} onChange={(e) => setNombre(e.target.value)}>
                    <option value="">TODOS</option>
                    {listaPuestos.map((p) => <option key={p.codigo} value={p.nombre}>{p.nombre}</option>)}
                  </select>
                </Campo>
                <Campo etiqueta="Empresa">
                  <select value={empresa} onChange={(e) => setEmpresa(e.target.value)}>
                    <option value="">TODAS</option>
                    {listaEmpresas.map((e) => <option key={e.id} value={e.nombre}>{e.nombre}</option>)}
                  </select>
                </Campo>
              </div>
              <div className="acciones">
                <button type="submit" className="boton boton-primario" data-boton-defecto><IconoBuscar /> Buscar</button>
              </div>
            </form>
            {vista && (
              <div className="recuadro">
                <h2>Puestos</h2>
                <table className="grilla">
                  <thead><tr><th className="seleccion" /><th>Código</th><th>Puesto</th><th>Empresa</th><th>Candidatos</th><th>Evaluaciones completas</th></tr></thead>
                  <tbody>
                    {vista.filas.length === 0 && <tr className="vacia"><td colSpan={6}>No se encontraron puestos.</td></tr>}
                    {vista.filas.map((p) => (
                      <tr key={p.codigo} className={"seleccionable" + (puestoElegido?.codigo === p.codigo ? " fila-seleccionada" : "")} onClick={() => setPuestoElegido(p)}>
                        <td className="seleccion"><input type="radio" name="puesto" checked={puestoElegido?.codigo === p.codigo} aria-label={p.nombre} onChange={() => setPuestoElegido(p)} /></td>
                        <td>{p.codigo}</td><td>{p.nombre}</td><td>{p.empresa}</td><td>{p.cantidadCandidatos}</td><td>{p.evaluacionesCompletas}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
                <Paginacion total={puestos!.length} pagina={vista.pagina} totalPaginas={vista.totalPaginas} alCambiar={setPagina} />
                <div className="acciones"><button type="button" className="boton boton-primario" onClick={elegirPuesto}>Emitir el orden de mérito</button></div>
              </div>
            )}
            <div className="acciones">
              <button type="button" className="boton boton-contorno" onClick={() => router.push("/menu")}><IconoSalir /> Salir</button>
            </div>
          </>
        )}

        {evaluaciones && puestoElegido && (
          <>
            <div className="resumen">
              <div>Puesto seleccionado<br /><strong>{puestoElegido.nombre}</strong></div>
              <div>Cantidad de candidatos<br /><strong>{puestoElegido.cantidadCandidatos}</strong></div>
            </div>
            <div className="recuadro">
              <h2>Evaluaciones del puesto</h2>
              <table className="grilla">
                <thead><tr><th className="seleccion" /><th>Evaluación</th><th>Fecha de creación</th><th>Candidatos</th></tr></thead>
                <tbody>
                  {evaluaciones.map((e) => (
                    <tr key={e.idEvaluacion}>
                      <td className="seleccion"><input type="checkbox" checked={idsElegidos.includes(e.idEvaluacion)} aria-label={"Evaluación " + e.idEvaluacion}
                        onChange={() => setIdsElegidos(idsElegidos.includes(e.idEvaluacion) ? idsElegidos.filter((x) => x !== e.idEvaluacion) : [...idsElegidos, e.idEvaluacion])} /></td>
                      <td>{e.idEvaluacion}</td><td>{new Date(e.fechaCreacion + "T00:00").toLocaleDateString("es-AR")}</td><td>{e.cantidadCandidatos}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="acciones">
              <button type="button" className="boton boton-secundario" onClick={() => setEvaluaciones(null)}>Volver</button>
              <button type="button" className="boton boton-contorno" onClick={() => emitir(true)}>TODAS</button>
              <button type="button" className="boton boton-primario" onClick={() => emitir(false)}>Emitir</button>
            </div>
          </>
        )}
      </Pantalla>
      {mensaje && <Ventana alCerrar={() => setMensaje(null)}><p>{mensaje}</p></Ventana>}
    </>
  );
}

function SeccionCandidatos({ titulo, filas, conPuntaje = false }: { titulo: string; filas: CandidatoOrdenMerito[]; conPuntaje?: boolean }) {
  return (
    <div className="recuadro">
      <h2>{titulo}</h2>
      <table className="grilla">
        <thead>
          <tr>
            {conPuntaje && <th>N.º</th>}<th>Apellido y nombre</th><th>Documento</th>
            {conPuntaje ? <><th>Puntaje</th><th>Inicio</th><th>Fin</th></> : <><th>Estado</th><th>Último ingreso</th><th>Accesos</th></>}
          </tr>
        </thead>
        <tbody>
          {filas.length === 0 && <tr className="vacia"><td colSpan={conPuntaje ? 6 : 5}>No hay candidatos en esta sección.</td></tr>}
          {filas.map((c, i) => (
            <tr key={c.tipoDocumento + c.nroDocumento + i}>
              {conPuntaje && <td>{i + 1}</td>}
              <td>{c.apellido}, {c.nombre}</td><td>{c.tipoDocumento} {c.nroDocumento}</td>
              {conPuntaje
                ? <><td>{c.puntajeObtenido?.toFixed(2) ?? "-"}</td><td>{fecha(c.fechaInicio)}</td><td>{fecha(c.fechaFin)}</td></>
                : <><td>{ESTADOS[c.estadoCuestionario]}</td><td>{fecha(c.ultimoIngreso)}</td><td>{c.cantidadAccesos}</td></>}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

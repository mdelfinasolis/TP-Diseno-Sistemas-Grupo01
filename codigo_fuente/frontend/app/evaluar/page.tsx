"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import Paginacion, { paginar } from "@/components/Paginacion";
import { Ventana } from "@/components/Mensajes";
import { IconoBuscar, IconoCandidatos } from "@/components/Iconos";
import { consulta, llamar } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import { useSesionConsultor } from "@/lib/useSesion";
import type { CandidatoClave, CandidatoEvaluado, CompetenciaRequerida, EvaluacionCreada, PuestoListado } from "@/lib/tipos";

type Paso = 1 | 2 | 3;

/**
 * CU025 - Evaluar a Candidatos: candidatos, función o puesto, claves de ingreso y exportación.
 * API: GET /api/candidatos, GET /api/cuestionarios/activos, GET /api/puestos, GET /api/puestos/{codigo}/competencias,
 * POST /api/cuestionarios/claves, POST /api/evaluaciones y GET /api/evaluaciones/{id}/exportacion.
 */
export default function PantallaEvaluarCandidatos() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const [paso, setPaso] = useState<Paso>(1);
  const [mensaje, setMensaje] = useState<{ titulo?: string; texto: string; lista?: string[]; alCerrar?: () => void } | null>(null);
  // Paso 1
  const [apellido, setApellido] = useState("");
  const [nombre, setNombre] = useState("");
  const [nroCandidato, setNroCandidato] = useState("");
  const [encontrados, setEncontrados] = useState<CandidatoEvaluado[] | null>(null);
  const [pagina, setPagina] = useState(1);
  const [marcados, setMarcados] = useState<number[]>([]);
  const [aEvaluar, setAEvaluar] = useState<CandidatoEvaluado[]>([]);
  const [marcadosAEvaluar, setMarcadosAEvaluar] = useState<number[]>([]);
  // Paso 2
  const [funciones, setFunciones] = useState<PuestoListado[]>([]);
  const [codigoPuesto, setCodigoPuesto] = useState("");
  const [competencias, setCompetencias] = useState<CompetenciaRequerida[] | null>(null);
  // Paso 3
  const [claves, setClaves] = useState<CandidatoClave[]>([]);
  const [evaluacion, setEvaluacion] = useState<EvaluacionCreada | null>(null);
  const [exportar, setExportar] = useState(false);
  const [nombreArchivo, setNombreArchivo] = useState("");

  const avisar = (texto: string, lista?: string[], titulo?: string, alCerrar?: () => void) => {
    emitirAlertaAuditiva();
    setMensaje({ texto, lista, titulo, alCerrar });
  };

  const buscarCandidatos = async () => {
    if (nroCandidato && !/^\d+$/.test(nroCandidato)) { avisar("El número de candidato debe ser numérico."); return; }
    const r = await llamar<CandidatoEvaluado[]>("/api/candidatos" + consulta({ apellido, nombre, nroCandidato }));
    if (r.ok) { setEncontrados(r.datos); setPagina(1); setMarcados([]); }
  };

  const alternar = (lista: number[], nro: number) => (lista.includes(nro) ? lista.filter((x) => x !== nro) : [...lista, nro]);

  const agregar = () => {
    if (marcados.length === 0) { avisar("Se debe seleccionar al menos un candidato."); return; }
    const nuevos = (encontrados ?? []).filter((c) => marcados.includes(c.nroCandidato) && !aEvaluar.some((a) => a.nroCandidato === c.nroCandidato));
    setAEvaluar([...aEvaluar, ...nuevos]);
    setMarcados([]);
  };

  const quitar = () => {
    if (marcadosAEvaluar.length === 0) { avisar("Se debe seleccionar al menos un candidato."); return; }
    setAEvaluar(aEvaluar.filter((c) => !marcadosAEvaluar.includes(c.nroCandidato)));
    setMarcadosAEvaluar([]);
  };

  /** Paso 6 (6.A): los candidatos con un cuestionario activo o en proceso no pueden evaluarse. */
  const siguientePaso1 = async () => {
    if (aEvaluar.length === 0) { avisar("Se debe seleccionar al menos un candidato."); return; }
    const nros = aEvaluar.map((c) => c.nroCandidato);
    const r = await llamar<CandidatoEvaluado[]>("/api/cuestionarios/activos" + consulta({ nrosCandidatos: nros.join(",") }));
    if (!r.ok) { avisar(r.error.descripcion ?? "Error"); return; }
    if (r.datos.length > 0) {
      avisar("Los siguientes candidatos ya tienen un cuestionario activo o en proceso. Debe quitarlos para continuar:",
        r.datos.map((c) => c.apellido + ", " + c.nombre + " (" + c.tipoDocumento + " " + c.nroDocumento + ")"));
      return;
    }
    const f = await llamar<PuestoListado[]>("/api/puestos");
    setFunciones(f.ok ? [...f.datos].sort((a, b) => a.nombre.localeCompare(b.nombre)) : []);
    setCodigoPuesto("");
    setCompetencias(null);
    setPaso(2);
  };

  /** Paso 9 (9.A): competencias requeridas; si alguna no puede evaluarse, el CU termina. */
  const buscarCompetencias = async () => {
    if (!codigoPuesto) { avisar("Se debe seleccionar al menos una función o puesto."); return; }
    const r = await llamar<CompetenciaRequerida[]>("/api/puestos/" + encodeURIComponent(codigoPuesto) + "/competencias");
    if (!r.ok) return;
    setCompetencias(r.datos);
    const noEvaluables = r.datos.filter((c) => !c.evaluable).map((c) => c.competencia);
    if (noEvaluables.length > 0) {
      avisar("Las siguientes competencias no pueden evaluarse por falta de preguntas:", noEvaluables,
        "No es posible evaluar la función", () => router.push("/menu"));
    }
  };

  const siguientePaso2 = async () => {
    if (!codigoPuesto || !competencias) { avisar("Se debe seleccionar al menos una función o puesto."); return; }
    const r = await llamar<CandidatoClave[]>("/api/cuestionarios/claves", {
      method: "POST", json: { nrosCandidatos: aEvaluar.map((c) => c.nroCandidato) },
    });
    if (!r.ok) { avisar(r.error.descripcion ?? "Error"); return; }
    setClaves(r.datos);
    setPaso(3);
  };

  /** Paso 12: Finalizar registra la evaluación y los cuestionarios. */
  const finalizar = async () => {
    const r = await llamar<EvaluacionCreada>("/api/evaluaciones", { method: "POST", json: { codigoPuesto, candidatos: claves } });
    if (r.ok) { setEvaluacion(r.datos); setNombreArchivo(r.datos.nombreArchivo); return; }
    avisar(r.error.descripcion ?? "No se pudo registrar la evaluación.", r.error.errores, undefined,
      r.status === 409 ? () => { setMensaje(null); setPaso(1); } : undefined);
  };

  /** Paso 16: descarga el .xls con los candidatos y claves. */
  const descargar = () => {
    if (!evaluacion) return;
    const enlace = document.createElement("a");
    enlace.href = "/api/evaluaciones/" + evaluacion.idEvaluacion + "/exportacion" + consulta({ nombreArchivo });
    enlace.click();
    router.push("/menu");
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  const vista = encontrados ? paginar(encontrados, pagina) : null;
  const puesto = funciones.find((f) => f.codigo === codigoPuesto);

  return (
    <>
      <Pantalla titulo="Evaluar Candidatos" icono={<IconoCandidatos />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Evaluar candidatos"], ["Paso " + paso + " de 3"]]}>
        {paso === 1 && (
          <>
            <form onSubmit={(e) => { e.preventDefault(); buscarCandidatos(); }}>
              <div className="criterios">
                <Campo etiqueta="Apellido"><input type="text" value={apellido} maxLength={100} autoFocus onChange={(e) => setApellido(e.target.value)} /></Campo>
                <Campo etiqueta="Nombre"><input type="text" value={nombre} maxLength={100} onChange={(e) => setNombre(e.target.value)} /></Campo>
                <Campo etiqueta="Nro de candidato"><input type="text" value={nroCandidato} maxLength={9} inputMode="numeric" onChange={(e) => setNroCandidato(e.target.value)} /></Campo>
              </div>
              <div className="acciones">
                <button type="submit" className="boton boton-primario" data-boton-defecto><IconoBuscar /> Buscar</button>
              </div>
            </form>
            {vista && (
              <div className="recuadro">
                <h2>Candidatos encontrados</h2>
                <TablaCandidatos filas={vista.filas} marcados={marcados} alAlternar={(n) => setMarcados(alternar(marcados, n))} />
                <Paginacion total={encontrados!.length} pagina={vista.pagina} totalPaginas={vista.totalPaginas} alCambiar={setPagina} />
                <div className="acciones"><button type="button" className="boton boton-contorno" onClick={agregar}>Agregar</button></div>
              </div>
            )}
            <div className="recuadro">
              <h2>Candidatos a evaluar</h2>
              <TablaCandidatos filas={aEvaluar} marcados={marcadosAEvaluar} alAlternar={(n) => setMarcadosAEvaluar(alternar(marcadosAEvaluar, n))} />
              <div className="acciones"><button type="button" className="boton boton-contorno" onClick={quitar}>Quitar</button></div>
            </div>
            <div className="acciones">
              <button type="button" className="boton boton-secundario" onClick={() => router.push("/menu")}>Cancelar</button>
              <button type="button" className="boton boton-primario" onClick={siguientePaso1}>Siguiente</button>
            </div>
          </>
        )}

        {paso === 2 && (
          <>
            <form onSubmit={(e) => { e.preventDefault(); buscarCompetencias(); }}>
              <div className="criterios criterios-puesto">
                <Campo etiqueta="Función o puesto (*)" clase="campo-ancho">
                  <select value={codigoPuesto} autoFocus onChange={(e) => { setCodigoPuesto(e.target.value); setCompetencias(null); }}>
                    <option value="">SELECCIONE</option>
                    {funciones.map((f) => <option key={f.codigo} value={f.codigo}>{f.codigo} - {f.nombre} ({f.empresa})</option>)}
                  </select>
                </Campo>
                <button type="submit" className="boton boton-primario" data-boton-defecto><IconoBuscar /> Buscar</button>
              </div>
            </form>
            {competencias && (
              <div className="recuadro">
                <h2>Competencias requeridas</h2>
                <table className="grilla">
                  <thead><tr><th>Competencia</th><th>Ponderación mínima</th><th>Evaluable</th></tr></thead>
                  <tbody>
                    {competencias.map((c) => (
                      <tr key={c.codigoCompetencia}><td>{c.competencia}</td><td>{c.ponderacionRequerida}</td><td>{c.evaluable ? "SÍ" : "NO"}</td></tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
            <div className="acciones">
              <button type="button" className="boton boton-secundario" onClick={() => setPaso(1)}>Anterior</button>
              <button type="button" className="boton boton-secundario" onClick={() => router.push("/menu")}>Cancelar</button>
              <button type="button" className="boton boton-primario" onClick={siguientePaso2}>Siguiente</button>
            </div>
          </>
        )}

        {paso === 3 && (
          <>
            {puesto && <p className="info-puesto">Función o puesto: <strong>{puesto.nombre}</strong> ({puesto.empresa})</p>}
            <div className="recuadro">
              <h2>Candidatos y claves de ingreso</h2>
              <table className="grilla">
                <thead><tr><th>Apellido</th><th>Nombre</th><th>Tipo doc.</th><th>Nro doc.</th><th>Clave</th></tr></thead>
                <tbody>
                  {claves.map((c) => (
                    <tr key={c.nroCandidato}><td>{c.apellido}</td><td>{c.nombre}</td><td>{c.tipoDocumento}</td><td>{c.nroDocumento}</td><td className="clave">{c.claveIngreso}</td></tr>
                  ))}
                </tbody>
              </table>
            </div>
            <div className="acciones">
              <button type="button" className="boton boton-secundario" onClick={() => router.push("/menu")}>Cancelar</button>
              <button type="button" className="boton boton-primario" onClick={finalizar} autoFocus>Finalizar</button>
            </div>
          </>
        )}
      </Pantalla>

      {evaluacion && !exportar && (
        <Ventana tipo="exito" titulo="La evaluación se guardó correctamente" acciones={<>
          <button type="button" className="boton boton-primario" data-boton-defecto onClick={() => setExportar(true)}>Exportar</button>
          <button type="button" className="boton boton-secundario" onClick={() => router.push("/menu")}>Salir</button>
        </>}>
          <p>¿Desea exportar los candidatos con sus claves a un archivo Excel?</p>
        </Ventana>
      )}
      {evaluacion && exportar && (
        <Ventana tipo="exito" titulo="Exportar a Excel" ancha acciones={<>
          <button type="button" className="boton boton-primario" data-boton-defecto onClick={descargar}>Guardar</button>
          <button type="button" className="boton boton-secundario" onClick={() => setExportar(false)}>Cancelar</button>
        </>}>
          <label className="etiqueta" htmlFor="nombreArchivo">Nombre del archivo</label>
          <input id="nombreArchivo" className="campo-texto" type="text" value={nombreArchivo} data-sin-mayusculas
                 onChange={(e) => setNombreArchivo(e.target.value)} />
          <p className="nota izquierda">El archivo se guarda en la carpeta de descargas del navegador.</p>
        </Ventana>
      )}
      {mensaje && (
        <Ventana titulo={mensaje.titulo} alCerrar={() => (mensaje.alCerrar ? mensaje.alCerrar() : setMensaje(null))}>
          <p>{mensaje.texto}</p>
          {mensaje.lista && <ul className="lista-mensaje izquierda">{mensaje.lista.map((x) => <li key={x}>{x}</li>)}</ul>}
        </Ventana>
      )}
    </>
  );
}

function TablaCandidatos({ filas, marcados, alAlternar }: { filas: CandidatoEvaluado[]; marcados: number[]; alAlternar: (nro: number) => void }) {
  return (
    <table className="grilla">
      <thead><tr><th className="seleccion" /><th>Apellido</th><th>Nombre</th><th>Tipo doc.</th><th>Nro doc.</th><th>Nro candidato</th></tr></thead>
      <tbody>
        {filas.length === 0 && <tr className="vacia"><td colSpan={6}>No hay candidatos.</td></tr>}
        {filas.map((c) => (
          <tr key={c.nroCandidato} className={marcados.includes(c.nroCandidato) ? "fila-seleccionada" : ""}>
            <td className="seleccion"><input type="checkbox" checked={marcados.includes(c.nroCandidato)} aria-label={c.apellido + ", " + c.nombre} onChange={() => alAlternar(c.nroCandidato)} /></td>
            <td>{c.apellido}</td><td>{c.nombre}</td><td>{c.tipoDocumento}</td><td>{c.nroDocumento}</td><td>{c.nroCandidato}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

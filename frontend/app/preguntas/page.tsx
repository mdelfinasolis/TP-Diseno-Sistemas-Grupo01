"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import Paginacion, { paginar } from "@/components/Paginacion";
import { Ventana } from "@/components/Mensajes";
import { IconoBuscar, IconoEditar, IconoEliminar, IconoPregunta, IconoSalir } from "@/components/Iconos";
import { consulta, llamar } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import { useSesionConsultor } from "@/lib/useSesion";
import type { CompetenciaListado, FactorListado, PreguntaListado } from "@/lib/tipos";

/** CU020 - Gestionar Preguntas (Nuevo: CU021, Modificar: CU022, Eliminar: CU023). */
export default function PantallaGestionPreguntas() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const [competencias, setCompetencias] = useState<CompetenciaListado[]>([]);
  const [factores, setFactores] = useState<FactorListado[]>([]);
  const [codigoCompetencia, setCodigoCompetencia] = useState("");
  const [codigoFactor, setCodigoFactor] = useState("");
  const [nombre, setNombre] = useState("");
  const [preguntas, setPreguntas] = useState<PreguntaListado[] | null>(null);
  const [pagina, setPagina] = useState(1);
  const [aEliminar, setAEliminar] = useState<PreguntaListado | null>(null);
  const [mensaje, setMensaje] = useState<{ texto: string; exito: boolean } | null>(null);

  useEffect(() => {
    llamar<CompetenciaListado[]>("/api/preguntas/competencias").then((r) => r.ok && setCompetencias(r.datos));
  }, []);

  const seleccionarCompetencia = async (codigo: string) => {
    setCodigoCompetencia(codigo);
    setCodigoFactor("");
    if (!codigo) { setFactores([]); return; }
    const r = await llamar<FactorListado[]>("/api/preguntas/factores" + consulta({ codigoCompetencia: codigo }));
    setFactores(r.ok ? r.datos : []);
  };

  const buscar = async () => {
    const r = await llamar<PreguntaListado[]>("/api/preguntas" + consulta({ codigoCompetencia, codigoFactor, nombre }));
    if (r.ok) { setPreguntas(r.datos); setPagina(1); }
    else setMensaje({ texto: r.error.descripcion ?? "No se pudo buscar.", exito: false });
  };

  /** CU023 paso 3: el consultor presiona ELIMINAR. */
  const confirmarEliminacion = async () => {
    if (!aEliminar) return;
    const r = await llamar<{ descripcion: string }>("/api/preguntas/" + encodeURIComponent(aEliminar.codigo), { method: "DELETE" });
    setAEliminar(null);
    if (r.ok) {
      setMensaje({ texto: r.datos.descripcion, exito: true });
      buscar(); // se actualiza la grilla
    } else {
      emitirAlertaAuditiva();
      setMensaje({ texto: r.error.descripcion ?? "No se pudo eliminar la pregunta.", exito: false });
    }
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  const vista = preguntas ? paginar(preguntas, pagina) : null;

  return (
    <>
      <Pantalla titulo="Gestionar Preguntas" icono={<IconoPregunta />} ruta={[["Menú", "/menu"], ["Preguntas"]]}
                usuario={usuario} cerrarSesion>
        <form onSubmit={(e) => { e.preventDefault(); buscar(); }}>
          <div className="criterios">
            <Campo etiqueta="Competencia">
              <select value={codigoCompetencia} autoFocus onChange={(e) => seleccionarCompetencia(e.target.value)}>
                <option value="">TODAS</option>
                {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
              </select>
            </Campo>
            <Campo etiqueta="Factor">
              <select value={codigoFactor} onChange={(e) => setCodigoFactor(e.target.value)} disabled={!codigoCompetencia}>
                <option value="">TODOS</option>
                {factores.map((f) => <option key={f.codigo} value={f.codigo}>{f.nombre}</option>)}
              </select>
            </Campo>
            <Campo etiqueta="Nombre de la pregunta" clase="campo-ancho">
              <input type="text" value={nombre} maxLength={100} onChange={(e) => setNombre(e.target.value)} />
            </Campo>
          </div>
          <div className="acciones">
            <button type="button" className="boton boton-secundario" onClick={() => router.push("/en-construccion?cu=CU033")}>
              Generar con IA
            </button>
            <button type="button" className="boton boton-contorno" onClick={() => router.push("/preguntas/alta")}>Nuevo</button>
            <button type="submit" className="boton boton-primario" data-boton-defecto><IconoBuscar /> Buscar</button>
          </div>
        </form>

        {vista && (
          <div className="recuadro">
            <h2>Preguntas</h2>
            <table className="grilla">
              <thead><tr><th>Código</th><th>Competencia</th><th>Factor</th><th>Pregunta</th><th className="accion">Acciones</th></tr></thead>
              <tbody>
                {vista.filas.length === 0 && <tr className="vacia"><td colSpan={5}>No se encontraron preguntas.</td></tr>}
                {vista.filas.map((p) => (
                  <tr key={p.codigo}>
                    <td>{p.codigo}</td><td>{p.competencia}</td><td>{p.factor}</td><td>{p.pregunta}</td>
                    <td className="accion">
                      <button type="button" className="icono-accion editar" title="Modificar"
                              onClick={() => router.push("/preguntas/" + encodeURIComponent(p.codigo) + "/modificar")}><IconoEditar /></button>
                      <button type="button" className="icono-accion eliminar" title="Eliminar"
                              onClick={() => setAEliminar(p)}><IconoEliminar /></button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            <Paginacion total={preguntas!.length} pagina={vista.pagina} totalPaginas={vista.totalPaginas} alCambiar={setPagina} />
          </div>
        )}

        <div className="acciones">
          <button type="button" className="boton boton-contorno" onClick={() => router.push("/menu")}><IconoSalir /> Salir</button>
        </div>
      </Pantalla>

      {aEliminar && (
        <Ventana alCerrar={() => setAEliminar(null)} acciones={<>
          <button type="button" className="boton boton-primario" data-boton-defecto onClick={confirmarEliminacion}>ELIMINAR</button>
          <button type="button" className="boton boton-secundario" onClick={() => setAEliminar(null)}>CANCELAR</button>
        </>}>
          <p>Los datos de la pregunta <strong>{aEliminar.pregunta}</strong> ({aEliminar.codigo}) serán eliminados del sistema.</p>
        </Ventana>
      )}
      {mensaje && (
        <Ventana tipo={mensaje.exito ? "exito" : "alerta"} alCerrar={() => setMensaje(null)}><p>{mensaje.texto}</p></Ventana>
      )}
    </>
  );
}

"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import Paginacion, { paginar } from "@/components/Paginacion";
import { Ventana } from "@/components/Mensajes";
import { IconoBuscar, IconoEditar, IconoEliminar, IconoPregunta, IconoSalir } from "@/components/Iconos";
import { consulta, llamar } from "@/lib/api";
import { useSesionConsultor } from "@/lib/useSesion";
import type { CompetenciaListado, FactorListado, PreguntaListado } from "@/lib/tipos";

/**
 * CU020 - Gestionar Preguntas. Nuevo invoca CU021; Modificar (CU022) y Eliminar (CU023) están fuera del alcance
 * y se muestran "en construcción"; al volver se actualiza la grilla.
 * API: GET /api/competencias, GET /api/factores, GET /api/preguntas.
 */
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
  const [mensaje, setMensaje] = useState<string | null>(null);

  useEffect(() => {
    llamar<CompetenciaListado[]>("/api/competencias").then((r) => r.ok && setCompetencias(r.datos));
  }, []);

  /** opt [actor selecciona una competencia]: se cargan sus factores. */
  const seleccionarCompetencia = async (codigo: string) => {
    setCodigoCompetencia(codigo);
    setCodigoFactor("");
    if (!codigo) { setFactores([]); return; }
    const r = await llamar<FactorListado[]>("/api/factores" + consulta({ codigoCompetencia: codigo }));
    setFactores(r.ok ? r.datos : []);
  };

  /** Botón Buscar: sin filtros devuelve todas las preguntas. */
  const buscar = async () => {
    const r = await llamar<PreguntaListado[]>("/api/preguntas" + consulta({ codigoCompetencia, codigoFactor, nombre }));
    if (r.ok) { setPreguntas(r.datos); setPagina(1); }
    else setMensaje(r.error.descripcion ?? "No se pudo buscar.");
  };

  const enConstruccion = (cu: string) => router.push("/en-construccion" + consulta({ cu, volver: "/preguntas" }));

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
                              onClick={() => enConstruccion("CU022")}><IconoEditar /></button>
                      <button type="button" className="icono-accion eliminar" title="Eliminar"
                              onClick={() => enConstruccion("CU023")}><IconoEliminar /></button>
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
      {mensaje && <Ventana alCerrar={() => setMensaje(null)}><p>{mensaje}</p></Ventana>}
    </>
  );
}

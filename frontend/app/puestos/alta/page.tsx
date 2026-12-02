"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import { PanelErrores, PreguntaCargarOtro } from "@/components/Mensajes";
import { IconoEliminar, IconoListado } from "@/components/Iconos";
import { llamar, type Mensaje } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import { useSesionConsultor } from "@/lib/useSesion";
import type { CompetenciaListado, EmpresaListado } from "@/lib/tipos";

interface Requerida { codigoCompetencia: string; nombre: string; ponderacionMinima: number; }

/** CU009 - Dar de alta Puesto o función. */
export default function PantallaAltaPuesto() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const codigoRef = useRef<HTMLInputElement>(null);
  const [empresas, setEmpresas] = useState<EmpresaListado[]>([]);
  const [competencias, setCompetencias] = useState<CompetenciaListado[]>([]);
  const [codigo, setCodigo] = useState("");
  const [nombre, setNombre] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [idEmpresa, setIdEmpresa] = useState("");
  const [requeridas, setRequeridas] = useState<Requerida[]>([]);
  const [competenciaElegida, setCompetenciaElegida] = useState("");
  const [ponderacion, setPonderacion] = useState(5);
  const [errores, setErrores] = useState<string[]>([]);
  const [exito, setExito] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    llamar<EmpresaListado[]>("/api/puestos/empresas").then((r) => r.ok && setEmpresas(r.datos));
    llamar<CompetenciaListado[]>("/api/puestos/competencias").then((r) => r.ok && setCompetencias(r.datos));
  }, []);

  /** Cada competencia puede existir una sola vez para el puesto: las ya agregadas no se ofrecen. */
  const disponibles = competencias.filter((c) => !requeridas.some((r) => r.codigoCompetencia === c.codigo));

  const agregarCompetencia = () => {
    const competencia = competencias.find((c) => c.codigo === competenciaElegida);
    if (!competencia) return;
    setRequeridas([...requeridas, { codigoCompetencia: competencia.codigo, nombre: competencia.nombre, ponderacionMinima: ponderacion }]);
    setCompetenciaElegida("");
    setPonderacion(5);
  };

  const limpiarFormulario = () => {
    setCodigo(""); setNombre(""); setDescripcion(""); setIdEmpresa(""); setRequeridas([]); setErrores([]);
    codigoRef.current?.focus();
  };

  const aceptar = async () => {
    setEnviando(true);
    const r = await llamar<Mensaje>("/api/puestos", {
      method: "POST",
      json: {
        codigo, nombre, descripcion, idEmpresa: idEmpresa ? Number(idEmpresa) : null,
        competencias: requeridas.map(({ codigoCompetencia, ponderacionMinima }) => ({ codigoCompetencia, ponderacionMinima })),
      },
    });
    setEnviando(false);
    if (r.ok) { setErrores([]); setExito(r.datos.descripcion ?? ""); }
    else { setErrores(r.error.errores); emitirAlertaAuditiva(); }
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  return (
    <>
      <Pantalla titulo="Dar de alta Puesto" icono={<IconoListado />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Alta de puesto"]]}>
        <form onSubmit={(e) => { e.preventDefault(); aceptar(); }}>
          <PanelErrores errores={errores} />
          <div className="criterios">
            <Campo etiqueta="Código (*)">
              <input ref={codigoRef} type="text" value={codigo} maxLength={20} autoFocus onChange={(e) => setCodigo(e.target.value)} />
            </Campo>
            <Campo etiqueta="Nombre del puesto (*)" clase="campo-ancho">
              <input type="text" value={nombre} maxLength={100} onChange={(e) => setNombre(e.target.value)} />
            </Campo>
            <Campo etiqueta="Empresa (*)">
              <select value={idEmpresa} onChange={(e) => setIdEmpresa(e.target.value)}>
                <option value="">SELECCIONE</option>
                {empresas.map((e) => <option key={e.id} value={e.id}>{e.nombre}</option>)}
              </select>
            </Campo>
          </div>
          <div className="criterios" style={{ marginTop: 14 }}>
            <Campo etiqueta="Descripción (*)">
              <textarea rows={2} value={descripcion} maxLength={500} onChange={(e) => setDescripcion(e.target.value)} />
            </Campo>
          </div>

          <div className="recuadro">
            <h2>Características del puesto</h2>
            <p className="subtitulo">Competencias requeridas y la ponderación deseada en cada una (0 a 10).</p>
            <div className="criterios criterios-puesto">
              <Campo etiqueta="Competencia">
                <select value={competenciaElegida} onChange={(e) => setCompetenciaElegida(e.target.value)}>
                  <option value="">SELECCIONE</option>
                  {disponibles.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
                </select>
              </Campo>
              <Campo etiqueta="Ponderación">
                <select value={ponderacion} onChange={(e) => setPonderacion(Number(e.target.value))}>
                  {Array.from({ length: 11 }, (_, n) => <option key={n} value={n}>{n}</option>)}
                </select>
              </Campo>
              <button type="button" className="boton boton-contorno" onClick={agregarCompetencia} disabled={!competenciaElegida}>
                Agregar competencia
              </button>
            </div>
            <table className="grilla" style={{ marginTop: 12 }}>
              <thead><tr><th>Competencia</th><th>Ponderación</th><th className="accion" /></tr></thead>
              <tbody>
                {requeridas.length === 0 && <tr className="vacia"><td colSpan={3}>Todavía no se agregaron competencias.</td></tr>}
                {requeridas.map((r, i) => (
                  <tr key={r.codigoCompetencia}>
                    <td>{r.nombre}</td>
                    <td>
                      <select className="chico" value={r.ponderacionMinima} aria-label={"Ponderación de " + r.nombre}
                              onChange={(e) => setRequeridas(requeridas.map((x, j) => j === i ? { ...x, ponderacionMinima: Number(e.target.value) } : x))}>
                        {Array.from({ length: 11 }, (_, n) => <option key={n} value={n}>{n}</option>)}
                      </select>
                    </td>
                    <td className="accion">
                      <button type="button" className="icono-accion eliminar" title="Quitar competencia"
                              onClick={() => setRequeridas(requeridas.filter((_, j) => j !== i))}><IconoEliminar /></button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="acciones">
            <button type="button" className="boton boton-secundario" onClick={() => router.push("/menu")}>Cancelar</button>
            <button type="submit" className="boton boton-primario" data-boton-defecto disabled={enviando}>Aceptar</button>
          </div>
        </form>
      </Pantalla>
      {exito && <PreguntaCargarOtro mensaje={exito} alSi={() => { limpiarFormulario(); setExito(null); }} alNo={() => router.push("/menu")} />}
    </>
  );
}

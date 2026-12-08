"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import { PanelErrores, PreguntaCargarOtro } from "@/components/Mensajes";
import { IconoListado } from "@/components/Iconos";
import { consulta, llamar, type Mensaje } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import { useSesionConsultor } from "@/lib/useSesion";
import type { CompetenciaListado, FactorListado } from "@/lib/tipos";

/**
 * CU017 - Dar de alta Factor. Mecanismo para gestionar el orden: al elegir la competencia se muestran
 * sus factores en orden y la lista de nro de orden ofrece solo los libres (sugiere el siguiente).
 */
export default function PantallaAltaFactor() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const codigoRef = useRef<HTMLInputElement>(null);
  const [competencias, setCompetencias] = useState<CompetenciaListado[]>([]);
  const [codigoCompetencia, setCodigoCompetencia] = useState("");
  const [existentes, setExistentes] = useState<FactorListado[]>([]);
  const [ordenes, setOrdenes] = useState<number[]>([]);
  const [codigo, setCodigo] = useState("");
  const [nombre, setNombre] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [nroOrden, setNroOrden] = useState("");
  const [errores, setErrores] = useState<string[]>([]);
  const [exito, setExito] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    llamar<CompetenciaListado[]>("/api/factores/competencias").then((r) => r.ok && setCompetencias(r.datos));
  }, []);

  const cargarOrden = async (competencia: string) => {
    if (!competencia) { setExistentes([]); setOrdenes([]); setNroOrden(""); return; }
    const q = consulta({ codigoCompetencia: competencia });
    const [f, o] = await Promise.all([
      llamar<FactorListado[]>("/api/factores" + q),
      llamar<number[]>("/api/factores/ordenes-disponibles" + q),
    ]);
    setExistentes(f.ok ? f.datos : []);
    const libres = o.ok ? o.datos : [];
    setOrdenes(libres);
    setNroOrden(libres.length ? String(libres[libres.length - 1]) : "");
  };

  const seleccionarCompetencia = (c: string) => { setCodigoCompetencia(c); cargarOrden(c); };

  const limpiarFormulario = () => {
    setCodigo(""); setNombre(""); setDescripcion(""); setErrores([]);
    cargarOrden(codigoCompetencia);
    codigoRef.current?.focus();
  };

  const aceptar = async () => {
    setEnviando(true);
    const r = await llamar<Mensaje>("/api/factores", {
      method: "POST", json: { codigo, nombre, descripcion, codigoCompetencia, nroOrden: nroOrden ? Number(nroOrden) : null },
    });
    setEnviando(false);
    if (r.ok) { setErrores([]); setExito(r.datos.descripcion ?? ""); }
    else { setErrores(r.error.errores); emitirAlertaAuditiva(); }
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  return (
    <>
      <Pantalla titulo="Dar de alta Factor" icono={<IconoListado />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Alta de factor"]]}>
        <form onSubmit={(e) => { e.preventDefault(); aceptar(); }}>
          <PanelErrores errores={errores} />
          <div className="criterios">
            <Campo etiqueta="Código (*)">
              <input ref={codigoRef} type="text" value={codigo} maxLength={20} autoFocus onChange={(e) => setCodigo(e.target.value)} />
            </Campo>
            <Campo etiqueta="Nombre (*)" clase="campo-ancho">
              <input type="text" value={nombre} maxLength={100} onChange={(e) => setNombre(e.target.value)} />
            </Campo>
          </div>
          <div className="criterios" style={{ marginTop: 14 }}>
            <Campo etiqueta="Descripción (*)">
              <textarea rows={2} value={descripcion} maxLength={500} onChange={(e) => setDescripcion(e.target.value)} />
            </Campo>
          </div>
          <div className="criterios" style={{ marginTop: 14 }}>
            <Campo etiqueta="Competencia (*)">
              <select value={codigoCompetencia} onChange={(e) => seleccionarCompetencia(e.target.value)}>
                <option value="">SELECCIONE</option>
                {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
              </select>
            </Campo>
            <Campo etiqueta="Nro de orden (*)">
              <select value={nroOrden} onChange={(e) => setNroOrden(e.target.value)} disabled={!codigoCompetencia}>
                <option value="">SELECCIONE</option>
                {ordenes.map((n) => <option key={n} value={n}>{n}</option>)}
              </select>
            </Campo>
          </div>

          {codigoCompetencia && (
            <div className="recuadro">
              <h2>Orden de los factores de la competencia</h2>
              <table className="grilla">
                <thead><tr><th>Nro de orden</th><th>Código</th><th>Factor</th></tr></thead>
                <tbody>
                  {existentes.length === 0 && <tr className="vacia"><td colSpan={3}>La competencia todavía no tiene factores.</td></tr>}
                  {existentes.map((f) => <tr key={f.codigo}><td>{f.nroOrden}</td><td>{f.codigo}</td><td>{f.nombre}</td></tr>)}
                  {nroOrden && <tr className="fila-seleccionada"><td>{nroOrden}</td><td>{codigo || "-"}</td><td>{nombre || "(nuevo factor)"}</td></tr>}
                </tbody>
              </table>
              <p className="nota">Solo se ofrecen los números de orden libres; se sugiere el siguiente al último.</p>
            </div>
          )}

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

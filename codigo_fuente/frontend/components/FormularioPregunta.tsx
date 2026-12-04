"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Campo from "./Campo";
import { PanelErrores } from "./Mensajes";
import { consulta, llamar, type Mensaje } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import type { CompetenciaListado, FactorListado, ItemPonderacion, OpcionRespuestaDetalle, OpcionRespuestaListado } from "@/lib/tipos";

/** PreguntaEntradaDTO */
export interface DatosPregunta {
  nombre: string;
  enunciado: string;
  descripcion: string;
  codigoFactor: string;
  nombreOpcionRespuesta: string;
  ponderaciones: { ordenItem: number; ponderacion: number }[];
}

interface Props {
  /** Envía los datos a la API y devuelve el resultado. */
  alAceptar: (datos: DatosPregunta) => Promise<{ ok: true; mensaje: string } | { ok: false; error: Mensaje }>;
  alExito: (mensaje: string, limpiar: () => void) => void;
  alCancelar: () => void;
}

/**
 * Formulario de CU021: datos de la pregunta y ponderación de cada ítem de la opción de respuesta.
 * API: GET /api/competencias, GET /api/factores, GET /api/opciones-respuesta y GET /api/opciones-respuesta/{nombre}.
 */
export default function FormularioPregunta({ alAceptar, alExito, alCancelar }: Props) {
  const router = useRouter();
  const nombreRef = useRef<HTMLInputElement>(null);
  const [competencias, setCompetencias] = useState<CompetenciaListado[]>([]);
  const [factores, setFactores] = useState<FactorListado[]>([]);
  const [opciones, setOpciones] = useState<OpcionRespuestaListado[]>([]);
  const [codigoCompetencia, setCodigoCompetencia] = useState("");
  const [codigoFactor, setCodigoFactor] = useState("");
  const [nombre, setNombre] = useState("");
  const [enunciado, setEnunciado] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [nombreOpcion, setNombreOpcion] = useState("");
  const [items, setItems] = useState<ItemPonderacion[]>([]);
  const [errores, setErrores] = useState<string[]>([]);
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    llamar<CompetenciaListado[]>("/api/competencias").then((r) => r.ok && setCompetencias(r.datos));
    llamar<OpcionRespuestaListado[]>("/api/opciones-respuesta").then((r) => r.ok && setOpciones(r.datos));
  }, []);

  const seleccionarCompetencia = async (codigo: string) => {
    setCodigoCompetencia(codigo);
    setCodigoFactor("");
    if (!codigo) { setFactores([]); return; }
    const r = await llamar<FactorListado[]>("/api/factores" + consulta({ codigoCompetencia: codigo }));
    setFactores(r.ok ? r.datos : []);
  };

  /** Al elegir la opción de respuesta se muestra la grilla: orden, descripción y ponderación (editable). */
  const seleccionarOpcionRespuesta = async (nombreOpcionRespuesta: string) => {
    setNombreOpcion(nombreOpcionRespuesta);
    if (!nombreOpcionRespuesta) { setItems([]); return; }
    const r = await llamar<OpcionRespuestaDetalle>("/api/opciones-respuesta/" + encodeURIComponent(nombreOpcionRespuesta));
    setItems(r.ok ? r.datos.items.map((i) => ({ ...i, ponderacion: 0 })) : []);
  };

  const limpiarFormulario = () => {
    setNombre(""); setEnunciado(""); setDescripcion(""); setErrores([]);
    setItems((actuales) => actuales.map((i) => ({ ...i, ponderacion: 0 })));
    nombreRef.current?.focus();
  };

  const suma = items.reduce((total, i) => total + i.ponderacion, 0);

  const aceptar = async () => {
    setEnviando(true);
    const resultado = await alAceptar({
      nombre, enunciado, descripcion, codigoFactor, nombreOpcionRespuesta: nombreOpcion,
      ponderaciones: items.map((i) => ({ ordenItem: i.orden, ponderacion: i.ponderacion })),
    });
    setEnviando(false);
    if (resultado.ok) {
      setErrores([]);
      alExito(resultado.mensaje, limpiarFormulario);
    } else {
      // 2.A / 2.B / 2.C: TODOS los errores en un panel que no tapa campos ni botones, con alerta auditiva
      setErrores(resultado.error.errores.length ? resultado.error.errores : [resultado.error.descripcion ?? "Error"]);
      emitirAlertaAuditiva();
    }
  };

  return (
    <form onSubmit={(e) => { e.preventDefault(); aceptar(); }}>
      <PanelErrores errores={errores} />
      <div className="criterios">
        <Campo etiqueta="Competencia (*)">
          <select value={codigoCompetencia} autoFocus onChange={(e) => seleccionarCompetencia(e.target.value)}>
            <option value="">SELECCIONE</option>
            {competencias.map((c) => <option key={c.codigo} value={c.codigo}>{c.nombre}</option>)}
          </select>
        </Campo>
        <Campo etiqueta="Factor (*)">
          <select value={codigoFactor} onChange={(e) => setCodigoFactor(e.target.value)} disabled={!codigoCompetencia}>
            <option value="">SELECCIONE</option>
            {factores.map((f) => <option key={f.codigo} value={f.codigo}>{f.nombre}</option>)}
          </select>
        </Campo>
      </div>
      <div className="dos-columnas">
        <div>
          <Campo etiqueta="Nombre de la pregunta (*)">
            <input ref={nombreRef} type="text" value={nombre} maxLength={100} onChange={(e) => setNombre(e.target.value)} />
          </Campo>
          <p className="ayuda-campo">Máximo 100 caracteres.</p>
          <Campo etiqueta="Pregunta (*)">
            <textarea rows={3} value={enunciado} maxLength={500} onChange={(e) => setEnunciado(e.target.value)} />
          </Campo>
          <p className="ayuda-campo">Máximo 500 caracteres.</p>
          <Campo etiqueta="Descripción">
            <textarea rows={2} value={descripcion} maxLength={500} onChange={(e) => setDescripcion(e.target.value)} />
          </Campo>
        </div>
        <div className="caja-ia">
          <p>Genere el texto de la pregunta con inteligencia artificial.</p>
          <button type="button" className="boton boton-secundario boton-grande"
                  onClick={() => router.push("/en-construccion?cu=CU033&volver=/preguntas/alta")}>
            Generar con IA
          </button>
        </div>
      </div>

      <h2 className="titulo-seccion">Opción de respuesta</h2>
      <Campo etiqueta="Opción de respuesta (*)" clase="campo-opcion">
        <select value={nombreOpcion} onChange={(e) => seleccionarOpcionRespuesta(e.target.value)}>
          <option value="">SELECCIONE</option>
          {opciones.map((o) => <option key={o.nombre} value={o.nombre}>{o.nombre}</option>)}
        </select>
      </Campo>
      {items.length > 0 && (
        <div className="recuadro">
          <table className="grilla grilla-ponderaciones">
            <thead><tr><th>Orden</th><th>Descripción</th><th>Ponderación</th></tr></thead>
            <tbody>
              {items.map((item, i) => (
                <tr key={item.orden}>
                  <td>{item.orden}</td>
                  <td>{item.descripcion}</td>
                  <td>
                    <select value={item.ponderacion} aria-label={"Ponderación de " + item.descripcion}
                            onChange={(e) => setItems(items.map((x, j) => j === i ? { ...x, ponderacion: Number(e.target.value) } : x))}>
                      {Array.from({ length: 11 }, (_, n) => <option key={n} value={n}>{n}</option>)}
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="nota">Las ponderaciones deben sumar 10. Suma actual:{" "}
            <span className={suma === 10 ? "" : "suma-incorrecta"}>{suma}</span></p>
        </div>
      )}

      <div className="acciones">
        <button type="button" className="boton boton-secundario" onClick={alCancelar}>Cancelar</button>
        <button type="submit" className="boton boton-primario" data-boton-defecto disabled={enviando}>Aceptar</button>
      </div>
    </form>
  );
}

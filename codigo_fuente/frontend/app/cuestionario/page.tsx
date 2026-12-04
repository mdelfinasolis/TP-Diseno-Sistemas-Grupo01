"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import { PanelErrores, Ventana } from "@/components/Mensajes";
import { IconoCuestionario, IconoExito, IconoSalir } from "@/components/Iconos";
import { llamar } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import type { BloqueCuestionario, CuestionarioSalida, InstruccionesCuestionario } from "@/lib/tipos";

const reloj = (s: number) => [Math.floor(s / 3600), Math.floor((s % 3600) / 60), s % 60].map((n) => String(n).padStart(2, "0")).join(":");

/**
 * CU026 - Completar Cuestionario (actor Candidato, autenticado en CU001 3.A).
 * API: POST /api/cuestionarios/ingreso, GET /api/cuestionarios/en-curso/instrucciones,
 * POST /api/cuestionarios/en-curso/inicio, GET y POST /api/cuestionarios/en-curso/bloque, DELETE /api/cuestionarios/en-curso.
 * Toda la lógica (vencimientos, accesos, bloques, resultados) está en el backend; la pantalla solo muestra el estado.
 */
export default function PantallaCompletarCuestionario() {
  const router = useRouter();
  const iniciado = useRef(false);
  const [nombre, setNombre] = useState("");
  const [instrucciones, setInstrucciones] = useState<InstruccionesCuestionario | null>(null);
  const [bloque, setBloque] = useState<BloqueCuestionario | null>(null);
  const [respuestas, setRespuestas] = useState<Record<string, number>>({});
  const [sinResponder, setSinResponder] = useState<string[]>([]);
  const [fin, setFin] = useState<CuestionarioSalida | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [segundos, setSegundos] = useState(0);
  const [enviando, setEnviando] = useState(false);

  /** Muestra el paso que corresponde al estado del cuestionario devuelto por el backend. */
  const mostrarEstado = useCallback(async (estado: CuestionarioSalida) => {
    setNombre(estado.nombreCandidato ?? "");
    setSinResponder([]);
    if (estado.estado === "ACTIVO") {
      const r = await llamar<InstruccionesCuestionario>("/api/cuestionarios/en-curso/instrucciones");
      if (r.ok) setInstrucciones(r.datos); else setError(r.error.descripcion ?? "Error");
      return;
    }
    setInstrucciones(null);
    if (estado.estado === "EN_PROCESO") {
      const r = await llamar<BloqueCuestionario>("/api/cuestionarios/en-curso/bloque");
      if (!r.ok) { setError(r.error.descripcion ?? "Error"); return; }
      setBloque(r.datos);
      setSegundos(r.datos.segundosRestantes);
      setRespuestas({});
      return;
    }
    // COMPLETO, INCOMPLETO o SIN_CONTESTAR: fin del CU
    setBloque(null);
    if (estado.estado !== "COMPLETO") emitirAlertaAuditiva();
    setFin(estado);
  }, []);

  /** Ingreso: el backend registra el acceso y controla los vencimientos (CU001 3.A.3). */
  useEffect(() => {
    if (iniciado.current) return;
    iniciado.current = true;
    llamar<CuestionarioSalida>("/api/cuestionarios/ingreso", { method: "POST" }).then((r) => {
      if (r.ok) mostrarEstado(r.datos);
      else { emitirAlertaAuditiva(); setError(r.error.descripcion ?? "No se pudo ingresar al cuestionario."); }
    });
  }, [mostrarEstado]);

  /** Cuenta regresiva del tiempo máximo. */
  useEffect(() => {
    if (!bloque) return;
    const intervalo = setInterval(() => setSegundos((s) => Math.max(0, s - 1)), 1000);
    return () => clearInterval(intervalo);
  }, [bloque]);

  /** Aceptar de las instrucciones: el backend asigna las preguntas y pasa el cuestionario a EN_PROCESO. */
  const aceptarInstrucciones = async () => {
    const r = await llamar<CuestionarioSalida>("/api/cuestionarios/en-curso/inicio", { method: "POST" });
    if (r.ok) mostrarEstado(r.datos); else setError(r.error.descripcion ?? "Error");
  };

  /** Siguiente / Finalizar: el backend valida (6.A), verifica la vigencia, guarda y, si es el último, finaliza. */
  const enviarBloque = async () => {
    if (!bloque) return;
    setEnviando(true);
    const r = await llamar<CuestionarioSalida>("/api/cuestionarios/en-curso/bloque", {
      method: "POST",
      json: {
        nroBloque: bloque.nroBloque,
        respuestas: Object.entries(respuestas).map(([codigoPregunta, ordenItemSeleccionado]) => ({ codigoPregunta, ordenItemSeleccionado })),
      },
    });
    setEnviando(false);
    if (!r.ok) { setError(r.error.descripcion ?? "Error"); return; }
    if (r.datos.preguntasSinResponder.length > 0) {
      // 6.A: se mantiene el mismo bloque con las respuestas ya ingresadas
      setSinResponder(r.datos.preguntasSinResponder);
      emitirAlertaAuditiva();
      return;
    }
    mostrarEstado(r.datos);
  };

  const salir = async () => {
    await llamar("/api/cuestionarios/en-curso", { method: "DELETE" });
    router.replace("/");
  };

  return (
    <>
      <Pantalla titulo="Cuestionario" icono={<IconoCuestionario />} usuario={nombre}>
        {!instrucciones && !bloque && !fin && !error && <p className="cargando"><span className="indicador" />Cargando el cuestionario…</p>}

        {instrucciones && (
          <>
            <p className="subtitulo-pantalla">Puesto: {instrucciones.nombrePuesto}</p>
            <h2 className="titulo-instrucciones">Instrucciones</h2>
            <div className="caja-instrucciones">
              <p><strong>{instrucciones.encabezado}</strong></p>
              <ul>{instrucciones.items.map((i) => <li key={i}>{i}</li>)}</ul>
              <p>{instrucciones.pie}</p>
            </div>
            <p className="tiempo"><span className="etiqueta-tiempo">TIEMPO TOTAL</span>{reloj(instrucciones.tiempoMaximo * 60)}</p>
            <div className="acciones">
              <button type="button" className="boton boton-secundario" onClick={salir}>Cancelar</button>
              <button type="button" className="boton boton-primario" data-boton-defecto autoFocus onClick={aceptarInstrucciones}>Aceptar</button>
            </div>
          </>
        )}

        {bloque && (
          <form onSubmit={(e) => { e.preventDefault(); enviarBloque(); }}>
            <div className="encabezado-bloque">
              <h2 className="titulo-instrucciones">Bloque ({bloque.nroBloque}/{bloque.cantidadBloques})</h2>
              <div className="barra-progreso">
                <div className="barra-avance" style={{ width: Math.round((100 * bloque.nroBloque) / Math.max(1, bloque.cantidadBloques)) + "%" }} />
              </div>
              <span className="tiempo"><span className="etiqueta-tiempo">TIEMPO RESTANTE</span>
                <span id="cuentaRegresiva" className={segundos === 0 ? "agotado" : ""}>{reloj(segundos)}</span></span>
            </div>
            <PanelErrores errores={sinResponder} titulo="Debe responder todas las preguntas del bloque:" />
            <ol className="preguntas" start={1}>
              {bloque.preguntas.map((p, i) => (
                <li key={p.codigoPregunta} className={"pregunta" + (sinResponder.includes("Pregunta " + (i + 1)) ? " sin-responder" : "")}>
                  <label htmlFor={"r" + p.codigoPregunta}>{p.enunciado}</label>
                  <select id={"r" + p.codigoPregunta} value={respuestas[p.codigoPregunta] ?? ""} autoFocus={i === 0}
                          onChange={(e) => setRespuestas({ ...respuestas, [p.codigoPregunta]: Number(e.target.value) })}>
                    <option value="">SELECCIONE UNA RESPUESTA</option>
                    {p.opciones.map((o) => <option key={o.orden} value={o.orden}>{o.descripcion}</option>)}
                  </select>
                </li>
              ))}
            </ol>
            <div className="pie-cuestionario">
              <span className="estado">Las respuestas se guardan al pasar de bloque; no se puede volver atrás.</span>
              <div className="acciones">
                <button type="button" className="boton boton-contorno" onClick={salir}><IconoSalir /> Salir</button>
                <button type="submit" className="boton boton-primario" data-boton-defecto disabled={enviando}>
                  {bloque.ultimoBloque ? "Finalizar" : "Siguiente"}
                </button>
              </div>
            </div>
          </form>
        )}

        {fin && (
          <>
            <div className="tarjeta-resultado">
              {fin.estado === "COMPLETO" && <IconoExito grande />}
              <p className="mensaje-principal">{fin.mensaje}</p>
              <p className="estado">Estado del cuestionario: {(fin.estado ?? "").replace("_", " ")}</p>
            </div>
            <div className="acciones centradas">
              <button type="button" className="boton boton-primario" autoFocus onClick={salir}>Salir</button>
            </div>
          </>
        )}
      </Pantalla>
      {bloque && segundos === 0 && (
        <Ventana alCerrar={salir}><p>Tiempo máximo alcanzado.</p></Ventana>
      )}
      {error && <Ventana alCerrar={() => router.replace("/")}><p>{error}</p></Ventana>}
    </>
  );
}

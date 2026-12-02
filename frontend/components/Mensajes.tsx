"use client";

import type { ReactNode } from "react";
import { useEffect, useRef } from "react";
import { IconoAlerta, IconoExito } from "./Iconos";

/** Panel con TODOS los errores, arriba del formulario: no tapa campos ni botones. */
export function PanelErrores({ errores, titulo = "Revise los siguientes datos:" }: { errores: string[]; titulo?: string }) {
  if (errores.length === 0) return null;
  return (
    <div className="panel-errores" role="alert">
      <strong>{titulo}</strong>
      <ul>{errores.map((e) => <li key={e}>{e}</li>)}</ul>
    </div>
  );
}

interface VentanaProps {
  tipo?: "alerta" | "exito";
  titulo?: string;
  children: ReactNode;
  /** Botones de la ventana; si no se indican, se muestra "Aceptar". */
  acciones?: ReactNode;
  alCerrar?: () => void;
  ancha?: boolean;
}

/** Ventana de mensaje sobre la pantalla (se cierra con la X, Escape o el botón). */
export function Ventana({ tipo = "alerta", titulo, children, acciones, alCerrar, ancha = false }: VentanaProps) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    ref.current?.querySelector<HTMLButtonElement>("[data-boton-defecto], .acciones button")?.focus();
    const alPresionar = (e: KeyboardEvent) => { if (e.key === "Escape" && alCerrar) alCerrar(); };
    document.addEventListener("keydown", alPresionar);
    return () => document.removeEventListener("keydown", alPresionar);
  }, [alCerrar]);
  return (
    <div className="velo" role="alertdialog" aria-modal="true">
      <div className={"ventana-mensaje" + (ancha ? " ventana-ancha" : "")} ref={ref}>
        {alCerrar && <button type="button" className="cerrar" aria-label="Cerrar" onClick={alCerrar}>&times;</button>}
        {tipo === "exito" ? <IconoExito /> : <IconoAlerta />}
        {titulo && <p className="titulo-error">{titulo}</p>}
        <div>{children}</div>
        <div className="acciones">
          {acciones ?? <button type="button" className="boton boton-primario" data-boton-defecto onClick={alCerrar}>Aceptar</button>}
        </div>
      </div>
    </div>
  );
}

/** "¿Desea cargar otro/a?" con los botones SI y NO. */
export function PreguntaCargarOtro({ mensaje, alSi, alNo }: { mensaje: string; alSi: () => void; alNo: () => void }) {
  return (
    <Ventana tipo="exito" acciones={<>
      <button type="button" className="boton boton-primario" data-boton-defecto onClick={alSi}>SI</button>
      <button type="button" className="boton boton-secundario" onClick={alNo}>NO</button>
    </>}>
      <p>{mensaje}</p>
    </Ventana>
  );
}

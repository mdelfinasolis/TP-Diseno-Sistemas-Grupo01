"use client";

import { Suspense } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import { IconoPregunta } from "@/components/Iconos";

const CASOS: Record<string, string> = {
  CU022: "CU022 - Modificar Pregunta",
  CU023: "CU023 - Dar de baja Pregunta",
  CU033: "CU033 - Generar pregunta con Inteligencia Artificial",
};

function Contenido() {
  const router = useRouter();
  const parametros = useSearchParams();
  const cu = parametros.get("cu") ?? "";
  const volver = parametros.get("volver");
  return (
    <Pantalla titulo="Pantalla en construcción" icono={<IconoPregunta />} ruta={[["Menú", "/menu"], ["En construcción"]]}>
      <div className="en-construccion">
        <h2>Pantalla en construcción</h2>
        <p>{CASOS[cu] ?? "Caso de uso fuera del alcance de esta entrega"}</p>
      </div>
      <div className="acciones">
        <button type="button" className="boton boton-primario" autoFocus
                onClick={() => (volver && volver.startsWith("/") ? router.push(volver) : router.back())}>Volver</button>
      </div>
    </Pantalla>
  );
}

/** Casos de uso fuera del alcance de esta entrega (CU022, CU023 y CU033). */
export default function PantallaEnConstruccion() {
  return <Suspense><Contenido /></Suspense>;
}

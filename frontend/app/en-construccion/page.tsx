"use client";

import { Suspense } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import { IconoPregunta } from "@/components/Iconos";

const CASOS: Record<string, string> = {
  CU030: "CU030 - Modificar Opción de Respuesta",
  CU031: "CU031 - Dar de baja Opción de Respuesta",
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

/** Casos de uso fuera del alcance (CU030, CU031 y CU033 opcional). */
export default function PantallaEnConstruccion() {
  return <Suspense><Contenido /></Suspense>;
}

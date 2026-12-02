"use client";

import Link from "next/link";
import type { ReactNode } from "react";
import { useRouter } from "next/navigation";
import { llamar } from "@/lib/api";

interface Props {
  titulo: string;
  icono: ReactNode;
  /** Ruta de navegación: pares [texto, enlace]; el último es la pantalla actual (sin enlace). */
  ruta?: [string, string?][];
  /** Nombre que se muestra arriba a la derecha (consultor o candidato). */
  usuario?: string | null;
  /** Si se muestra "Cerrar sesión" (solo para el consultor). */
  cerrarSesion?: boolean;
  clase?: string;
  children: ReactNode;
}

/** Marco común de las pantallas: usuario arriba a la derecha, título con ícono y ruta. */
export default function Pantalla({ titulo, icono, ruta, usuario, cerrarSesion = false, clase, children }: Props) {
  const router = useRouter();

  const salir = async () => {
    await llamar("/api/autenticacion/cerrar-sesion", { method: "POST" });
    router.replace("/");
  };

  return (
    <main className={"pantalla" + (clase ? " " + clase : "")}>
      {usuario !== undefined && (
        <div className="usuario">
          <span>{usuario ?? ""}</span>
          <svg className="avatar" viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="12" r="10.5" fill="none" stroke="currentColor" strokeWidth="1.6" />
            <circle cx="12" cy="9.5" r="3.6" fill="currentColor" />
            <path d="M5.2 18.6c1.6-2.6 4-3.9 6.8-3.9s5.2 1.3 6.8 3.9" fill="currentColor" />
          </svg>
          {cerrarSesion && (
            <button type="button" className="cerrar-sesion no-imprimir" onClick={salir}>Cerrar sesión</button>
          )}
        </div>
      )}
      <h1 className="titulo">{icono}<span>{titulo}</span></h1>
      {ruta && (
        <nav className="ruta">
          {ruta.map(([texto, enlace], i) => (
            <span key={texto + i}>
              {i > 0 && " > "}
              {enlace ? <Link href={enlace}>{texto}</Link> : <strong>{texto}</strong>}
            </span>
          ))}
        </nav>
      )}
      {children}
    </main>
  );
}

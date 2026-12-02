"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { llamar } from "./api";
import type { SesionConsultor } from "./tipos";

/**
 * Pantallas del consultor: obtiene el consultor de la sesión (CU001) o vuelve a la pantalla de ingreso.
 * @returns "APELLIDO, NOMBRE" del consultor, o null mientras se verifica
 */
export function useSesionConsultor(): string | null {
  const router = useRouter();
  const [nombre, setNombre] = useState<string | null>(null);
  useEffect(() => {
    llamar<SesionConsultor>("/api/autenticacion/sesion").then((r) => {
      if (r.ok) setNombre(r.datos.apellido + ", " + r.datos.nombre);
      else router.replace("/");
    });
  }, [router]);
  return nombre;
}

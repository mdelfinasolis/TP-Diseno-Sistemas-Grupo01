"use client";

import Link from "next/link";
import Pantalla from "@/components/Pantalla";
import { IconoPregunta } from "@/components/Iconos";
import { useSesionConsultor } from "@/lib/useSesion";

const OPCIONES: [string, string][] = [
  ["Importar Candidatos", "/candidatos/importar"],
  ["Dar de alta Puesto", "/puestos/alta"],
  ["Dar de alta Competencia", "/competencias/alta"],
  ["Dar de alta Factor", "/factores/alta"],
  ["Gestionar Preguntas", "/preguntas"],
  ["Opciones de Respuesta", "/opciones-respuesta"],
  ["Evaluar Candidatos", "/evaluar"],
  ["Emitir Orden de Mérito", "/orden-merito"],
];

/** Pantalla principal del consultor (CU001 paso 6). */
export default function PantallaMenuPrincipal() {
  const usuario = useSesionConsultor();
  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  return (
    <Pantalla titulo="Menú" icono={<IconoPregunta />} ruta={[["Menú"]]} usuario={usuario} cerrarSesion>
      <div className="menu-opciones">
        {OPCIONES.map(([texto, enlace], i) => (
          <Link key={enlace} className="boton boton-contorno" href={enlace} autoFocus={i === 0}>{texto}</Link>
        ))}
      </div>
    </Pantalla>
  );
}

"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import FormularioPregunta, { type DatosPregunta } from "@/components/FormularioPregunta";
import { PreguntaCargarOtro } from "@/components/Mensajes";
import { IconoPregunta } from "@/components/Iconos";
import { llamar, type Mensaje } from "@/lib/api";
import { useSesionConsultor } from "@/lib/useSesion";

/** CU021 - Dar de alta Pregunta. */
export default function PantallaAltaPregunta() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const [exito, setExito] = useState<{ mensaje: string; limpiar: () => void } | null>(null);

  const aceptar = async (datos: DatosPregunta) => {
    const r = await llamar<Mensaje>("/api/preguntas", { method: "POST", json: datos });
    return r.ok ? { ok: true as const, mensaje: r.datos.descripcion ?? "" } : { ok: false as const, error: r.error };
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  return (
    <>
      <Pantalla titulo="Dar de alta Pregunta" icono={<IconoPregunta />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Preguntas", "/preguntas"], ["Alta de pregunta"]]}>
        <FormularioPregunta alAceptar={aceptar} alExito={(mensaje, limpiar) => setExito({ mensaje, limpiar })}
                            alCancelar={() => router.push("/preguntas")} />
      </Pantalla>
      {exito && (
        <PreguntaCargarOtro mensaje={exito.mensaje}
                            alSi={() => { exito.limpiar(); setExito(null); }}
                            alNo={() => router.push("/preguntas")} />
      )}
    </>
  );
}

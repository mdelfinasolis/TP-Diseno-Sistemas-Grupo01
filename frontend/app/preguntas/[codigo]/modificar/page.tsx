"use client";

import { use, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import FormularioPregunta, { type DatosPregunta } from "@/components/FormularioPregunta";
import { Ventana } from "@/components/Mensajes";
import { IconoPregunta } from "@/components/Iconos";
import { llamar, type Mensaje } from "@/lib/api";
import { useSesionConsultor } from "@/lib/useSesion";
import type { PreguntaDetalle } from "@/lib/tipos";

/** CU022 - Modificar Pregunta (competencia y factor de solo lectura). */
export default function PantallaModifPregunta({ params }: { params: Promise<{ codigo: string }> }) {
  const { codigo } = use(params);
  const router = useRouter();
  const usuario = useSesionConsultor();
  const [pregunta, setPregunta] = useState<PreguntaDetalle | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);

  useEffect(() => {
    llamar<PreguntaDetalle>("/api/preguntas/" + encodeURIComponent(codigo)).then((r) => {
      if (r.ok) setPregunta(r.datos);
      else setError(r.error.descripcion ?? "La pregunta no existe.");
    });
  }, [codigo]);

  const aceptar = async (datos: DatosPregunta) => {
    const r = await llamar<Mensaje>("/api/preguntas/" + encodeURIComponent(codigo), { method: "PUT", json: datos });
    return r.ok ? { ok: true as const, mensaje: r.datos.descripcion ?? "" } : { ok: false as const, error: r.error };
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  return (
    <>
      <Pantalla titulo="Modificar Pregunta" icono={<IconoPregunta />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Preguntas", "/preguntas"], ["Modificar " + codigo]]}>
        {!pregunta && !error && <p className="cargando"><span className="indicador" />Cargando la pregunta…</p>}
        {pregunta && (
          <FormularioPregunta pregunta={pregunta} alAceptar={aceptar} alExito={(m) => setExito(m)}
                              alCancelar={() => router.push("/preguntas")} />
        )}
      </Pantalla>
      {error && <Ventana alCerrar={() => router.push("/preguntas")}><p>{error}</p></Ventana>}
      {exito && <Ventana tipo="exito" alCerrar={() => router.push("/preguntas")}><p>{exito}</p></Ventana>}
    </>
  );
}

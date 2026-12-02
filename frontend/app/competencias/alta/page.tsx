"use client";

import { useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import { PanelErrores, PreguntaCargarOtro } from "@/components/Mensajes";
import { IconoListado } from "@/components/Iconos";
import { llamar, type Mensaje } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import { useSesionConsultor } from "@/lib/useSesion";

/** CU013 - Dar de alta Competencia. */
export default function PantallaAltaCompetencia() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const codigoRef = useRef<HTMLInputElement>(null);
  const [codigo, setCodigo] = useState("");
  const [nombre, setNombre] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [errores, setErrores] = useState<string[]>([]);
  const [exito, setExito] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  const limpiarFormulario = () => {
    setCodigo(""); setNombre(""); setDescripcion(""); setErrores([]);
    codigoRef.current?.focus();
  };

  const aceptar = async () => {
    setEnviando(true);
    const r = await llamar<Mensaje>("/api/competencias", { method: "POST", json: { codigo, nombre, descripcion } });
    setEnviando(false);
    if (r.ok) { setErrores([]); setExito(r.datos.descripcion ?? ""); }
    else { setErrores(r.error.errores); emitirAlertaAuditiva(); }
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  return (
    <>
      <Pantalla titulo="Dar de alta Competencia" icono={<IconoListado />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Alta de competencia"]]}>
        <form onSubmit={(e) => { e.preventDefault(); aceptar(); }}>
          <PanelErrores errores={errores} />
          <div className="criterios">
            <Campo etiqueta="Código (*)">
              <input ref={codigoRef} type="text" value={codigo} maxLength={20} autoFocus onChange={(e) => setCodigo(e.target.value)} />
            </Campo>
            <Campo etiqueta="Nombre (*)" clase="campo-ancho">
              <input type="text" value={nombre} maxLength={100} onChange={(e) => setNombre(e.target.value)} />
            </Campo>
          </div>
          <div className="criterios" style={{ marginTop: 14 }}>
            <Campo etiqueta="Descripción (*)">
              <textarea rows={3} value={descripcion} maxLength={500} onChange={(e) => setDescripcion(e.target.value)} />
            </Campo>
          </div>
          <div className="acciones">
            <button type="button" className="boton boton-secundario" onClick={() => router.push("/menu")}>Cancelar</button>
            <button type="submit" className="boton boton-primario" data-boton-defecto disabled={enviando}>Aceptar</button>
          </div>
        </form>
      </Pantalla>
      {exito && <PreguntaCargarOtro mensaje={exito} alSi={() => { limpiarFormulario(); setExito(null); }} alNo={() => router.push("/menu")} />}
    </>
  );
}

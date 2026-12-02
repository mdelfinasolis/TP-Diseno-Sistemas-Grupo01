"use client";

import { useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import { PanelErrores, PreguntaCargarOtro } from "@/components/Mensajes";
import { IconoEliminar, IconoListado } from "@/components/Iconos";
import { llamar, type Mensaje } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import { useSesionConsultor } from "@/lib/useSesion";

interface Opcion { orden: string; descripcion: string; }
const VACIAS: Opcion[] = [{ orden: "1", descripcion: "" }, { orden: "2", descripcion: "" }];

/** CU029 - Dar de alta Opción de Respuesta: nombre, descripción y lista de opciones (orden, descripción). */
export default function PantallaAltaOpcionRespuesta() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const nombreRef = useRef<HTMLInputElement>(null);
  const [nombre, setNombre] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [opciones, setOpciones] = useState<Opcion[]>(VACIAS);
  const [errores, setErrores] = useState<string[]>([]);
  const [exito, setExito] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  const agregarOpcion = () => setOpciones([...opciones, { orden: String(opciones.length + 1), descripcion: "" }]);
  const quitarOpcion = (i: number) => setOpciones(opciones.filter((_, j) => j !== i));
  const cambiar = (i: number, campo: keyof Opcion, valor: string) =>
    setOpciones(opciones.map((o, j) => (j === i ? { ...o, [campo]: valor } : o)));

  const limpiarFormulario = () => {
    setNombre(""); setDescripcion(""); setOpciones(VACIAS); setErrores([]);
    nombreRef.current?.focus();
  };

  const aceptar = async () => {
    setEnviando(true);
    const items = opciones.map((o) => ({ orden: o.orden.trim() === "" ? null : Number(o.orden), descripcion: o.descripcion }));
    const r = await llamar<Mensaje>("/api/opciones-respuesta", { method: "POST", json: { nombre, descripcion, items } });
    setEnviando(false);
    if (r.ok) {
      setErrores([]);
      setExito(r.datos.descripcion ?? "");
    } else {
      setErrores(r.error.errores);
      emitirAlertaAuditiva();
    }
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  return (
    <>
      <Pantalla titulo="Dar de alta Opción de Respuesta" icono={<IconoListado />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Opciones de respuesta", "/opciones-respuesta"], ["Alta"]]}>
        <form onSubmit={(e) => { e.preventDefault(); aceptar(); }}>
          <PanelErrores errores={errores} />
          <div className="criterios">
            <Campo etiqueta="Nombre (*)">
              <input ref={nombreRef} type="text" value={nombre} maxLength={100} autoFocus onChange={(e) => setNombre(e.target.value)} />
            </Campo>
            <Campo etiqueta="Descripción (*)" clase="campo-ancho">
              <input type="text" value={descripcion} maxLength={500} onChange={(e) => setDescripcion(e.target.value)} />
            </Campo>
          </div>

          <div className="recuadro">
            <h2>Lista de opciones</h2>
            <p className="subtitulo">El orden de visualización debe ser consecutivo (1, 2, 3, ...) y las descripciones no pueden repetirse.</p>
            <table className="grilla">
              <thead><tr><th>Orden de visualización</th><th>Descripción</th><th className="accion" /></tr></thead>
              <tbody>
                {opciones.map((o, i) => (
                  <tr key={i}>
                    <td><input className="chico" type="number" min={1} value={o.orden} aria-label="Orden"
                               onChange={(e) => cambiar(i, "orden", e.target.value)} /></td>
                    <td><input className="ancho" type="text" value={o.descripcion} maxLength={100} aria-label="Descripción"
                               onChange={(e) => cambiar(i, "descripcion", e.target.value)} /></td>
                    <td className="accion">
                      <button type="button" className="icono-accion eliminar" title="Quitar opción" onClick={() => quitarOpcion(i)}>
                        <IconoEliminar />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            <div className="acciones izquierda">
              <button type="button" className="boton boton-contorno" onClick={agregarOpcion}>Agregar opción</button>
            </div>
          </div>

          <div className="acciones">
            <button type="button" className="boton boton-secundario" onClick={() => router.push("/opciones-respuesta")}>Cancelar</button>
            <button type="submit" className="boton boton-primario" data-boton-defecto disabled={enviando}>Aceptar</button>
          </div>
        </form>
      </Pantalla>
      {exito && (
        <PreguntaCargarOtro mensaje={exito} alSi={() => { limpiarFormulario(); setExito(null); }}
                            alNo={() => router.push("/opciones-respuesta")} />
      )}
    </>
  );
}

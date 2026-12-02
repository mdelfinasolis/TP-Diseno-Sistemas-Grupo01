"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import { Ventana } from "@/components/Mensajes";
import { IconoCandado, IconoSalir } from "@/components/Iconos";
import { llamar } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import type { SesionConsultor, TipoDocumento } from "@/lib/tipos";

type Acceso = null | "consultor" | "candidato";

/** CU001 - Autenticar usuario: selección del tipo de acceso e ingreso del consultor o del candidato. */
export default function PantallaAutenticacion() {
  const router = useRouter();
  const [acceso, setAcceso] = useState<Acceso>(null);
  const [usuario, setUsuario] = useState("");
  const [contrasena, setContrasena] = useState("");
  const [tipoDocumento, setTipoDocumento] = useState<TipoDocumento>("DNI");
  const [nroDocumento, setNroDocumento] = useState("");
  const [clave, setClave] = useState("");
  const [mensaje, setMensaje] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  const blanquearCampos = () => {
    setUsuario(""); setContrasena(""); setNroDocumento(""); setClave("");
  };

  const mostrarError = (texto: string) => {
    setMensaje(texto);
    emitirAlertaAuditiva();
  };

  const ingresarConsultor = async () => {
    if (!usuario.trim() || !contrasena) {
      mostrarError("Debe ingresar el usuario y la contraseña.");
      return;
    }
    setEnviando(true);
    const r = await llamar<SesionConsultor>("/api/autenticacion/consultor", { method: "POST", json: { usuario, contrasena } });
    setEnviando(false);
    if (r.ok) {
      router.push("/menu");
    } else {
      blanquearCampos();
      mostrarError(r.error.descripcion ?? "El usuario o la contraseña no son válidos");
    }
  };

  const ingresarCandidato = async () => {
    if (!nroDocumento.trim() || !clave.trim()) {
      mostrarError("Debe ingresar el número de documento y la clave.");
      return;
    }
    setEnviando(true);
    const r = await llamar("/api/autenticacion/candidato", {
      method: "POST", json: { tipoDocumento, nroDocumento, claveIngreso: clave },
    });
    setEnviando(false);
    if (r.ok) {
      router.push("/cuestionario"); // 3.A.3: se invoca CU026
    } else {
      blanquearCampos();
      mostrarError(r.error.descripcion ?? "Los datos ingresados no son válidos");
    }
  };

  const ruta: [string, string?][] = acceso === null ? [["Inicio"]]
    : [["Inicio", "/"], [acceso === "consultor" ? "Ingresar como usuario consultor" : "Realizar cuestionario"]];

  return (
    <>
      <Pantalla titulo="Gestión de Evaluaciones" icono={<IconoCandado />} ruta={ruta} clase="pantalla-ingreso">
        {acceso === null && (
          <section>
            <p className="subtitulo-pantalla">Seleccione cómo desea ingresar al sistema.</p>
            <div className="opciones-acceso">
              <button type="button" className="opcion-acceso" onClick={() => setAcceso("consultor")} autoFocus>
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <circle cx="12" cy="8" r="3.6" fill="none" stroke="currentColor" strokeWidth="1.8" />
                  <path d="M5 20c.9-3.6 3.7-5.6 7-5.6s6.1 2 7 5.6" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
                </svg>
                <strong>Ingresar como usuario consultor</strong>
                <span>Gestión de preguntas, evaluaciones y reportes.</span>
              </button>
              <button type="button" className="opcion-acceso" onClick={() => setAcceso("candidato")}>
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="7" y="2.5" width="14" height="14" rx="1.5" fill="none" stroke="currentColor" strokeWidth="1.8" />
                  <path d="M3.5 7v13.5H17" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
                  <path d="M11 9.5h6M11 12.5h4" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" />
                </svg>
                <strong>Realizar cuestionario</strong>
                <span>Para candidatos con una clave de ingreso.</span>
              </button>
            </div>
          </section>
        )}

        {acceso === "consultor" && (
          <form onSubmit={(e) => { e.preventDefault(); ingresarConsultor(); }} autoComplete="off">
            <p className="subtitulo-pantalla">Ingrese su usuario y contraseña de la organización.</p>
            <div className="criterios criterios-ingreso">
              <Campo etiqueta="Usuario (*)">
                <input type="text" value={usuario} maxLength={15} autoFocus onChange={(e) => setUsuario(e.target.value)} />
              </Campo>
              <Campo etiqueta="Contraseña (*)">
                <input type="password" value={contrasena} maxLength={20} data-sin-mayusculas
                       onChange={(e) => setContrasena(e.target.value)} />
              </Campo>
            </div>
            <div className="acciones">
              <button type="button" className="boton boton-secundario" onClick={() => { blanquearCampos(); setAcceso(null); }}>
                Cambiar tipo de acceso
              </button>
              <button type="submit" className="boton boton-primario" data-boton-defecto disabled={enviando}>Ingresar</button>
            </div>
          </form>
        )}

        {acceso === "candidato" && (
          <form onSubmit={(e) => { e.preventDefault(); ingresarCandidato(); }} autoComplete="off">
            <p className="subtitulo-pantalla">Ingrese su documento y la clave que recibió de la consultora.</p>
            <div className="criterios criterios-ingreso">
              <Campo etiqueta="Tipo de documento (*)">
                <select value={tipoDocumento} autoFocus onChange={(e) => setTipoDocumento(e.target.value as TipoDocumento)}>
                  {(["DNI", "LE", "LC", "PP"] as TipoDocumento[]).map((t) => <option key={t} value={t}>{t}</option>)}
                </select>
              </Campo>
              <Campo etiqueta="Número de documento (*)">
                <input type="text" value={nroDocumento} maxLength={20} onChange={(e) => setNroDocumento(e.target.value)} />
              </Campo>
              <Campo etiqueta="Clave (*)">
                <input type="password" value={clave} maxLength={20} onChange={(e) => setClave(e.target.value)} />
              </Campo>
            </div>
            <div className="acciones">
              <button type="button" className="boton boton-secundario" onClick={() => { blanquearCampos(); setAcceso(null); }}>
                Cambiar tipo de acceso
              </button>
              <button type="submit" className="boton boton-primario" data-boton-defecto disabled={enviando}>Ingresar</button>
            </div>
          </form>
        )}

        <div className="acciones">
          <button type="button" className="boton boton-contorno" onClick={() => { blanquearCampos(); setAcceso(null); }}>
            <IconoSalir /> Salir
          </button>
        </div>
      </Pantalla>
      {mensaje && <Ventana alCerrar={() => setMensaje(null)}><p>{mensaje}</p></Ventana>}
    </>
  );
}

"use client";

import { useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Pantalla from "@/components/Pantalla";
import Campo from "@/components/Campo";
import { PanelErrores, Ventana } from "@/components/Mensajes";
import { IconoCandidatos } from "@/components/Iconos";
import { llamar } from "@/lib/api";
import { emitirAlertaAuditiva } from "@/lib/alerta";
import { useSesionConsultor } from "@/lib/useSesion";
import type { ResultadoImportacion } from "@/lib/tipos";

/** CU006 - Importar Candidatos desde el archivo .csv del sistema de gestión de candidatos y CV. */
export default function PantallaImportarCandidatos() {
  const router = useRouter();
  const usuario = useSesionConsultor();
  const cancelacion = useRef<AbortController | null>(null);
  const [archivo, setArchivo] = useState<File | null>(null);
  const [importando, setImportando] = useState(false);
  const [errores, setErrores] = useState<string[]>([]);
  const [resultado, setResultado] = useState<ResultadoImportacion | null>(null);

  /** Paso 3: el consultor selecciona el archivo y presiona Importar. */
  const importar = async () => {
    if (!archivo || !archivo.name.toLowerCase().endsWith(".csv")) {
      setErrores(["Debe seleccionar un archivo .csv."]);
      emitirAlertaAuditiva();
      return;
    }
    setErrores([]);
    setImportando(true);
    cancelacion.current = new AbortController();
    const datos = new FormData();
    datos.append("archivo", archivo);
    const r = await llamar<ResultadoImportacion>("/api/candidatos/importacion", {
      method: "POST", body: datos, signal: cancelacion.current.signal,
    });
    setImportando(false);
    if (r.ok) setResultado(r.datos);
    else if (r.status !== 0 || !cancelacion.current.signal.aborted) {
      setErrores(r.error.errores);
      emitirAlertaAuditiva();
    }
  };

  /** En cualquier paso el actor puede cancelar y volver a la pantalla principal. */
  const cancelar = () => {
    cancelacion.current?.abort();
    router.push("/menu");
  };

  if (!usuario) return <p className="cargando"><span className="indicador" />Verificando la sesión…</p>;
  return (
    <>
      <Pantalla titulo="Importar Candidatos" icono={<IconoCandidatos />} usuario={usuario} cerrarSesion
                ruta={[["Menú", "/menu"], ["Importar candidatos"]]}>
        <form onSubmit={(e) => { e.preventDefault(); importar(); }}>
          <p className="subtitulo-pantalla">Seleccione el archivo .csv exportado del sistema de gestión de candidatos y CV.</p>
          <PanelErrores errores={errores} titulo="No se pudo importar:" />
          <div className="criterios">
            <Campo etiqueta="Archivo .csv (*)" clase="campo-ancho">
              <input type="file" accept=".csv,text/csv" autoFocus disabled={importando}
                     onChange={(e) => setArchivo(e.target.files?.[0] ?? null)} />
            </Campo>
          </div>
          <p className="nota">
            Primera fila con los nombres de las columnas, separadas por punto y coma (;): Nro candidato; Apellido; Nombre;
            Nro documento; Tipo documento (DNI, LE, LC, PP); Fecha nacimiento (aaaa-mm-dd); Género (H/M); Nacionalidad;
            Email; Escolaridad; Eliminado (True/False).
          </p>
          {importando && (
            <div aria-live="polite">
              <div className="barra-importacion"><div /></div>
              <p className="cargando"><span className="indicador" />Importando candidatos…</p>
            </div>
          )}
          <div className="acciones">
            <button type="button" className="boton boton-secundario" onClick={cancelar}>Cancelar</button>
            <button type="submit" className="boton boton-primario" data-boton-defecto disabled={importando}>Importar</button>
          </div>
        </form>
      </Pantalla>

      {resultado && (
        <Ventana tipo="exito" titulo="Importación realizada con éxito" ancha alCerrar={() => router.push("/menu")}>
          <div className="estadistica">
            <div><strong>{resultado.candidatosCreados}</strong>Candidatos creados</div>
            <div><strong>{resultado.candidatosActualizados}</strong>Candidatos actualizados</div>
            <div><strong>{resultado.candidatosEliminados}</strong>Candidatos eliminados</div>
          </div>
          {resultado.errores.length > 0 && (
            <div className="panel-errores izquierda">
              <strong>Líneas no importadas:</strong>
              <ul>{resultado.errores.map((e) => <li key={e}>{e}</li>)}</ul>
            </div>
          )}
        </Ventana>
      )}
    </>
  );
}

/** Mensaje que devuelve la API ante éxito o error (MensajeSalidaDTO). */
export interface Mensaje {
  tipo: "EXITO" | "ERROR";
  titulo?: string;
  descripcion?: string | null;
  errores: string[];
  campoConFoco?: string | null;
}

/** Resultado de una llamada: los datos si salió bien o el mensaje de error de la API. */
export type Respuesta<T> = { ok: true; status: number; datos: T } | { ok: false; status: number; error: Mensaje };

const ERROR_CONEXION: Mensaje = {
  tipo: "ERROR",
  titulo: "Sin conexión",
  descripcion: "No se pudo conectar con el servidor. Verifique que la API esté en ejecución.",
  errores: ["No se pudo conectar con el servidor. Verifique que la API esté en ejecución."],
};

/**
 * Llama a la API REST (Next.js reenvía /api al backend, con la cookie de sesión).
 * Si el consultor no tiene sesión (401 fuera de la autenticación) vuelve a la pantalla de ingreso.
 */
export async function llamar<T>(ruta: string, opciones: RequestInit & { json?: unknown } = {}): Promise<Respuesta<T>> {
  const { json, headers, ...resto } = opciones;
  let respuesta: Response;
  try {
    respuesta = await fetch(ruta, {
      credentials: "same-origin",
      ...resto,
      headers: json !== undefined ? { "Content-Type": "application/json;charset=UTF-8", ...headers } : headers,
      body: json !== undefined ? JSON.stringify(json) : resto.body,
    });
  } catch {
    return { ok: false, status: 0, error: ERROR_CONEXION };
  }
  const texto = await respuesta.text();
  const cuerpo = texto ? JSON.parse(texto) : null;
  if (respuesta.ok) {
    return { ok: true, status: respuesta.status, datos: cuerpo as T };
  }
  // Las rutas del ingreso (CU001) y del cuestionario del candidato (CU026) no exigen sesión de consultor
  const protegida = !["/api/consultores/sesion", "/api/candidatos/autenticacion", "/api/cuestionarios/ingreso", "/api/cuestionarios/en-curso"]
    .some((libre) => ruta.startsWith(libre));
  if (respuesta.status === 401 && protegida && typeof window !== "undefined") {
    window.location.href = "/";
  }
  // MensajeSalidaDTO (tipo/descripcion) o CuestionarioSalidaDTO (mensaje)
  const texto2 = cuerpo && !cuerpo.tipo && cuerpo.mensaje ? String(cuerpo.mensaje) : "Error " + respuesta.status;
  const error: Mensaje = cuerpo && cuerpo.tipo ? cuerpo : { ...ERROR_CONEXION, titulo: "Error", descripcion: texto2, errores: [texto2] };
  return { ok: false, status: respuesta.status, error };
}

/** Arma la query string ignorando los valores vacíos. */
export function consulta(parametros: Record<string, string | number | undefined | null>): string {
  const p = new URLSearchParams();
  Object.entries(parametros).forEach(([clave, valor]) => {
    if (valor !== undefined && valor !== null && String(valor).trim() !== "") p.set(clave, String(valor).trim());
  });
  const texto = p.toString();
  return texto ? "?" + texto : "";
}

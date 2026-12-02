/** Tipos de los DTO que devuelve la API. */

export interface SesionConsultor { nombreUsuario: string; nombre: string; apellido: string; valido: boolean; }
export interface CompetenciaListado { codigo: string; nombre: string; }
export interface FactorListado { codigo: string; nombre: string; competencia: string; nroOrden: number; }
export interface EmpresaListado { id: number; nombre: string; }
export interface PreguntaListado { codigo: string; competencia: string; factor: string; pregunta: string; }
export interface OpcionRespuestaListado { nombre: string; descripcion: string; }
export interface ItemOpcion { orden: number; descripcion: string; }
export interface OpcionRespuestaDetalle { nombre: string; descripcion: string; items: ItemOpcion[]; }
export interface ItemPonderacion { orden: number; descripcion: string; ponderacion: number; }
export interface PreguntaDetalle {
  codigo: string; nombre: string; enunciado: string; descripcion: string | null;
  codigoCompetencia: string; nombreCompetencia: string; codigoFactor: string; nombreFactor: string;
  nombreOpcionRespuesta: string; items: ItemPonderacion[];
}
export type TipoDocumento = "DNI" | "LE" | "LC" | "PP";
export interface CandidatoEvaluado {
  apellido: string; nombre: string; tipoDocumento: TipoDocumento; nroDocumento: string; nroCandidato: number;
}
export interface FuncionBusqueda { codigo: string; nombre: string; empresa: string; }
export interface CompetenciaRequerida { codigoCompetencia: string; competencia: string; ponderacionRequerida: number; evaluable: boolean; }
export interface CandidatoClave extends CandidatoEvaluado { claveIngreso: string; }
export interface EvaluacionCreada { idEvaluacion: number; nombreArchivo: string; }
export interface PuestoListado { codigo: string; nombre: string; empresa: string; }
export interface PuestoOrdenMerito { codigo: string; nombre: string; empresa: string; cantidadCandidatos: number; evaluacionesCompletas: number; }
export interface EvaluacionListado { idEvaluacion: number; fechaCreacion: string; cantidadCandidatos: number; }
export type EstadoCuestionario = "ACTIVO" | "EN_PROCESO" | "COMPLETO" | "INCOMPLETO" | "SIN_CONTESTAR";
export interface CandidatoOrdenMerito {
  tipoDocumento: TipoDocumento; nroDocumento: string; apellido: string; nombre: string;
  estadoCuestionario: EstadoCuestionario; puntajeObtenido: number | null; fechaInicio: string | null;
  fechaFin: string | null; ultimoIngreso: string | null; cantidadAccesos: number; cumpleMinimos: boolean;
}
export interface OrdenMerito {
  codigoPuesto: string; nombrePuesto: string; empresa: string; fechaEmision: string; candidatos: CandidatoOrdenMerito[];
}
export interface OpcionCuestionario { orden: number; descripcion: string; }
export interface PreguntaVista { codigoPregunta: string; enunciado: string; opciones: OpcionCuestionario[]; }
export interface BloqueVista {
  nroBloque: number; cantidadBloques: number; ultimoBloque: boolean; progreso: number;
  segundosRestantes: number; preguntas: PreguntaVista[];
}
export interface PasoCuestionario {
  paso: "INSTRUCCIONES" | "BLOQUE" | "FIN"; nombreCandidato: string; estado: EstadoCuestionario;
  mensaje: string | null; alertaAuditiva: boolean; preguntasSinResponder: string[]; bloque: BloqueVista | null;
}
export interface InstruccionesCuestionario {
  nombreCandidato: string; nombrePuesto: string; encabezado: string; items: string[]; pie: string; tiempoTotal: string;
}
export interface ResultadoImportacion {
  candidatosCreados: number; candidatosActualizados: number; candidatosEliminados: number; errores: string[];
}

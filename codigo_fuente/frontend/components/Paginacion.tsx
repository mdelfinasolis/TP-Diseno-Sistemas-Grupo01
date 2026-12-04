"use client";

/** Pie de grilla: "Mostrando N resultados" y "Página X de Y". */
export default function Paginacion({ total, pagina, totalPaginas, alCambiar }: {
  total: number; pagina: number; totalPaginas: number; alCambiar: (pagina: number) => void;
}) {
  return (
    <div className="pie-grilla">
      <span>Mostrando {total} resultados</span>
      <span className="paginacion">
        <span>Página {pagina} de {totalPaginas}</span>
        <button type="button" className={"pag-boton" + (pagina <= 1 ? " deshabilitado" : "")}
                aria-label="Página anterior" onClick={() => alCambiar(pagina - 1)}>&lsaquo;</button>
        <span className="pag-actual">{pagina}</span>
        <button type="button" className={"pag-boton" + (pagina >= totalPaginas ? " deshabilitado" : "")}
                aria-label="Página siguiente" onClick={() => alCambiar(pagina + 1)}>&rsaquo;</button>
      </span>
    </div>
  );
}

/** Filas de la página actual (10 por página). */
export function paginar<T>(filas: T[], pagina: number, porPagina = 10): { filas: T[]; totalPaginas: number; pagina: number } {
  const totalPaginas = Math.max(1, Math.ceil(filas.length / porPagina));
  const actual = Math.min(Math.max(1, pagina), totalPaginas);
  return { filas: filas.slice((actual - 1) * porPagina, actual * porPagina), totalPaginas, pagina: actual };
}

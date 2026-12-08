import type { ReactNode } from "react";

/** Campo con la etiqueta sobre el borde, como en el diseño. */
export default function Campo({ etiqueta, children, clase }: { etiqueta: string; children: ReactNode; clase?: string }) {
  return (
    <fieldset className={"campo" + (clase ? " " + clase : "")}>
      <legend>{etiqueta}</legend>
      {children}
    </fieldset>
  );
}

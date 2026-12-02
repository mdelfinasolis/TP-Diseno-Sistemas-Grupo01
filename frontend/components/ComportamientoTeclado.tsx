"use client";

import { useEffect } from "react";

/**
 * Requerimientos especiales comunes a los CU:
 *  - Enter tiene el mismo efecto que hacer click: sobre un botón lo presiona y sobre un campo
 *    presiona el botón principal de la pantalla (marcado con data-boton-defecto).
 *  - Shift+Tab retrocede un campo (comportamiento nativo del navegador).
 *  - Los datos literales se escriben SIEMPRE en mayúsculas (salvo la contraseña del consultor).
 */
export default function ComportamientoTeclado() {
  useEffect(() => {
    const alPresionar = (e: KeyboardEvent) => {
      if (e.key !== "Enter" || e.shiftKey || e.ctrlKey || e.altKey) return;
      const el = e.target as HTMLElement;
      if (!el.matches("input:not([type=button]):not([type=submit]):not([type=checkbox]):not([type=radio]), select")) return;
      const contenedor = el.closest("form, .velo") ?? document;
      const boton = contenedor.querySelector<HTMLButtonElement>("[data-boton-defecto]")
        ?? document.querySelector<HTMLButtonElement>("[data-boton-defecto]");
      if (boton && !boton.disabled) {
        e.preventDefault();
        boton.click();
      }
    };
    const alEscribir = (e: Event) => {
      const el = e.target as HTMLInputElement | HTMLTextAreaElement;
      if (!el.matches("input[type=text], input[type=password], textarea") || el.matches("[data-sin-mayusculas]")) return;
      const mayusculas = el.value.toUpperCase();
      if (mayusculas === el.value) return;
      const { selectionStart, selectionEnd } = el;
      // Se usa el setter nativo: el evento sigue su curso y React recibe el valor en mayúsculas
      const prototipo = el instanceof HTMLTextAreaElement ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
      Object.getOwnPropertyDescriptor(prototipo, "value")?.set?.call(el, mayusculas);
      el.setSelectionRange(selectionStart, selectionEnd);
    };
    document.addEventListener("keydown", alPresionar);
    document.addEventListener("input", alEscribir, true);
    return () => {
      document.removeEventListener("keydown", alPresionar);
      document.removeEventListener("input", alEscribir, true);
    };
  }, []);
  return null;
}

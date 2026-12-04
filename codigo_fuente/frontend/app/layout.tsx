import type { Metadata } from "next";
import type { ReactNode } from "react";
import ComportamientoTeclado from "@/components/ComportamientoTeclado";
import "./globals.css";

export const metadata: Metadata = {
  title: "Gestión de Evaluaciones",
  description: "TP Diseño de Sistemas 2026 - Grupo 01",
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="es">
      <body>
        <ComportamientoTeclado />
        {children}
      </body>
    </html>
  );
}

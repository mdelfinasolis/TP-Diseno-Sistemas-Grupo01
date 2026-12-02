/**
 * El navegador solo habla con Next.js: las llamadas a /api se reenvían a la API Spring Boot,
 * así la cookie de sesión del consultor queda en el mismo origen.
 */
const API_URL = process.env.API_URL ?? "http://localhost:8080";

/** @type {import('next').NextConfig} */
const nextConfig = {
  async rewrites() {
    return [{ source: "/api/:ruta*", destination: `${API_URL}/api/:ruta*` }];
  },
};

export default nextConfig;

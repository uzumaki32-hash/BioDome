import { defineConfig } from 'vite';

// Configuración del servidor de desarrollo de Vite.
//
// PROXY: el navegador abre la página en http://localhost:5173 (Vite).
// Cuando el código hace fetch('/api/lex'), Vite reenvía esa petición a
// http://localhost:7070/api/lex (el servidor Java) y devuelve su respuesta.
// Así el navegador cree que todo viene del mismo sitio y no hay que
// configurar CORS en el backend.
export default defineConfig({
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:7070',
    },
  },
});

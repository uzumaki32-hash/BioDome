// ════════════════════════════════════════════════════════════════════
//  resaltado.ts — COLORES DEL CÓDIGO EN EL EDITOR
// ════════════════════════════════════════════════════════════════════
//
//  Pinta el código mientras se escribe, como el editor de MatrixCore:
//
//     palabra reservada  → morado y en negritas   (dome, sensor, if, ...)
//     número con unidad  → verde claro            (30C, 80.5%, 10min)
//     ubicación          → ámbar                  (@A1)
//     texto              → naranja                ("Hace calor")
//     comentario         → verde y en cursiva     (// ... y /* ... */)
//
//  CÓMO FUNCIONA
//    Un <textarea> no puede tener colores. Por eso hay DOS capas, una
//    encima de la otra, con la misma letra y el mismo tamaño:
//      - abajo, un <pre> con el código ya pintado (este archivo lo arma);
//      - arriba, el <textarea> donde se escribe, con letra TRANSPARENTE.
//    Se ve el color de la capa de abajo y el cursor de la capa de arriba.
//
//  Es un "mini lexer": recorre el texto carácter por carácter igual que
//  Lexer.java, pero solo para elegir colores. NO reporta errores: los
//  errores de verdad los da el backend al pulsar Analizar.
//
//  La lista de palabras reservadas NO se escribe aquí: llega del backend
//  (GET /api/reservadas), así sale de TipoToken.java y nunca se desfasa.
// ════════════════════════════════════════════════════════════════════

/** Las palabras reservadas que se pintan. Se llena con ponerPalabrasReservadas(). */
let palabrasReservadas = new Set<string>();

/** Guarda la lista de palabras reservadas que mandó el backend. */
export function ponerPalabrasReservadas(lista: string[]): void {
  palabrasReservadas = new Set(lista);
}

/**
 * Convierte el código en HTML con colores.
 *   'if (temp > 30C)'  →  '<span class="c-reservada">if</span> (temp &gt; <span class="c-numero">30C</span>)'
 */
export function colorearCodigo(texto: string): string {
  let html = '';
  let i = 0; // el "cursor", igual que posicion en Lexer.java

  while (i < texto.length) {
    const c = texto[i];
    const siguiente = texto[i + 1];

    // ── Comentario de línea: desde // hasta el fin de la línea ──
    if (c === '/' && siguiente === '/') {
      let fin = texto.indexOf('\n', i);
      if (fin === -1) {
        fin = texto.length;
      }
      html += pintar(texto.substring(i, fin), 'c-comentario');
      i = fin;
      continue;
    }

    // ── Comentario de bloque: desde /* hasta */ (o hasta el final si no se cierra) ──
    if (c === '/' && siguiente === '*') {
      let fin = texto.indexOf('*/', i + 2);
      if (fin === -1) {
        fin = texto.length;
      } else {
        fin = fin + 2; // incluir el */
      }
      html += pintar(texto.substring(i, fin), 'c-comentario');
      i = fin;
      continue;
    }

    // ── Texto entre comillas (termina en la comilla o en el salto de línea) ──
    if (c === '"') {
      let j = i + 1;
      while (j < texto.length && texto[j] !== '"' && texto[j] !== '\n') {
        if (texto[j] === '\\') {
          j++; // un escape (\" o \\) ocupa dos caracteres: saltamos el siguiente
        }
        j++;
      }
      if (texto[j] === '"') {
        j++; // incluir la comilla de cierre
      }
      j = Math.min(j, texto.length);
      html += pintar(texto.substring(i, j), 'c-texto');
      i = j;
      continue;
    }

    // ── Palabra: reservada (se pinta) o identificador (se queda normal) ──
    if (esLetra(c)) {
      let j = i;
      while (j < texto.length && (esLetra(texto[j]) || esDigito(texto[j]))) {
        j++;
      }
      const palabra = texto.substring(i, j);
      if (palabrasReservadas.has(palabra)) {
        html += pintar(palabra, 'c-reservada');
      } else {
        html += escapar(palabra);
      }
      i = j;
      continue;
    }

    // ── Número con su unidad pegada: 30C, 80.5%, 10min, 400ppm ──
    if (esDigito(c)) {
      let j = i;
      while (j < texto.length && (esDigito(texto[j]) || texto[j] === '.')) {
        j++;
      }
      while (j < texto.length && (esLetra(texto[j]) || texto[j] === '%')) {
        j++; // la unidad
      }
      html += pintar(texto.substring(i, j), 'c-numero');
      i = j;
      continue;
    }

    // ── Ubicación: @ seguida de letras y dígitos ──
    if (c === '@') {
      let j = i + 1;
      while (j < texto.length && (esLetra(texto[j]) || esDigito(texto[j]))) {
        j++;
      }
      html += pintar(texto.substring(i, j), 'c-ubicacion');
      i = j;
      continue;
    }

    // ── Cualquier otra cosa (espacios, llaves, operadores) va sin color ──
    html += escapar(c);
    i++;
  }

  // Un salto extra al final para que la última línea vacía también ocupe espacio
  return html + '\n';
}

// ── Ayudantes ───────────────────────────────────────────────────────

/** Envuelve un pedazo de texto en un <span> con una clase de color (style.css). */
function pintar(pedazo: string, clase: string): string {
  return '<span class="' + clase + '">' + escapar(pedazo) + '</span>';
}

/**
 * Cambia < > & por su código HTML, para que el navegador los muestre
 * como texto y no los confunda con etiquetas.
 */
function escapar(pedazo: string): string {
  return pedazo.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;');
}

function esLetra(c: string): boolean {
  return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c === '_';
}

function esDigito(c: string): boolean {
  return c >= '0' && c <= '9';
}

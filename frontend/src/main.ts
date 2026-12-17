// ════════════════════════════════════════════════════════════════════
//  main.ts — PUNTO DE ENTRADA DEL IDE
// ════════════════════════════════════════════════════════════════════
//
//  Aquí se juntan las piezas:
//    editor.ts  → el editor de código
//    api.ts     → las peticiones al backend Java
//    tablas.ts  → las tablas de resultados
//
//  Qué pasa al pulsar "Analizar":
//    1. Tomar el código del editor
//    2. Mandarlo al backend           (api.ts  → POST /api/analizar)
//       Ahí pasa por el léxico (tokens) y luego por el sintáctico (árbol).
//    3. Recibir tokens, símbolos, árbol y errores de las dos fases
//    4. Escribirlos en las pestañas   (tablas.ts)
// ════════════════════════════════════════════════════════════════════

import './style.css';
import { analizarCodigo, obtenerPalabrasReservadas, ResultadoAnalisis, Token } from './api';
import { iniciarEditor, irALinea, obtenerCodigo, ponerCodigo, repintar } from './editor';
import { ponerPalabrasReservadas } from './resaltado';
import { iniciarPestanas, mostrarArbol, mostrarDerivacion, mostrarErrores, mostrarPalabrasReservadas, mostrarSimbolos, mostrarTokens } from './tablas';

/** Programa que aparece en el editor al abrir el IDE. */
const CODIGO_DE_EJEMPLO = `dome Tropical01 {

    sensor temperature temp @A1;
    sensor humidity humedad @A2;
    actuator ventilation ventilador @B2;

    every 10min {
        if (temp > 30C and humedad >= 80.5%) {
            activate ventilador -> 5min;
            alert "Temperatura elevada";
        } else {
            deactivate ventilador;
        }
    }
}
`;

const mensajeDeEstado = document.getElementById('estado') as HTMLSpanElement;
const botonAnalizar = document.getElementById('btn-analizar') as HTMLButtonElement;

// ─------------------------------------------------------------------─ Analizar ------------------------------------------------------------------

/**
 * "async" significa que esta función espera una respuesta de internet.
 * "await" pausa la función hasta que el backend conteste, sin congelar la página.
 */
async function analizar(): Promise<void> {
  mostrarEstado('Analizando…', '');

  try {
    // 1 y 2. Mandar el código al backend y esperar su respuesta
    const resultado = await analizarCodigo(obtenerCodigo());
    // 3 y 4. Mostrar lo que contestó
    mostrarResultado(resultado);
  } catch (error) {
    // Si el backend no está corriendo, fetch falla y llegamos aquí
    mostrarEstado('No se pudo conectar con el backend. ¿Está corriendo en el puerto 7070?', 'error');
  }
}

function mostrarResultado(resultado: ResultadoAnalisis): void {
  const lexico = resultado.lexico; // fase 1: tokens, errores léxicos, símbolos
  const sintactico = resultado.sintactico; // fase 2: árbol, errores sintácticos, declaraciones

  // Quitamos el último token (EOF = fin de archivo) porque no aporta nada en la tabla.
  const tokens: Token[] = [];
  for (const token of lexico.tokens) {
    if (token.tipo !== 'EOF') {
      tokens.push(token);
    }
  }

  // Llenar las tablas. Al dar clic en un token o error, el cursor va a su posición.
  mostrarTokens(tokens, function (token) {
    irALinea(token.linea, token.columna);
  });
  mostrarSimbolos(lexico.simbolos, sintactico.declaraciones, function (simbolo) {
    irALinea(simbolo.linea, simbolo.columna);
  });
  mostrarArbol('arbol', sintactico.arbol, function (nodo) {
    irALinea(nodo.linea, nodo.columna);
  });
  mostrarDerivacion(sintactico.derivacion, function (nodo) {
    irALinea(nodo.linea, nodo.columna);
  });
  mostrarErrores(lexico.errores, sintactico.errores, function (error) {
    irALinea(error.linea, error.columna);
  });

  // Mensaje de resumen arriba
  const resumen = tokens.length + ' tokens · ' + lexico.simbolos.length + ' símbolos · '
    + lexico.errores.length + ' errores léxicos · ' + sintactico.errores.length + ' errores sintácticos';

  if (lexico.errores.length + sintactico.errores.length > 0) {
    mostrarEstado(resumen, 'error');
  } else {
    mostrarEstado(resumen, 'ok');
  }
}

/** Escribe un mensaje arriba. tipo: '' = gris, 'ok' = verde, 'error' = rojo */
function mostrarEstado(texto: string, tipo: string): void {
  mensajeDeEstado.textContent = texto;
  mensajeDeEstado.className = tipo;
}

async function cargarPalabrasReservadas(): Promise<void> {
  try {
    const palabras = await obtenerPalabrasReservadas();
    mostrarPalabrasReservadas(palabras);

    // Las mismas palabras se usan para pintarlas en el editor
    const lista: string[] = [];
    for (const p of palabras) {
      lista.push(p.palabra);
    }
    ponerPalabrasReservadas(lista);
    repintar();
  } catch (error) {
    // Si falla, la pestaña se queda vacía y el editor sin color en las reservadas
  }
}

// ── Al abrir la página ──────────────────────────────────────────────

iniciarEditor(analizar);
iniciarPestanas();
botonAnalizar.addEventListener('click', analizar);

ponerCodigo(CODIGO_DE_EJEMPLO);
cargarPalabrasReservadas();
analizar();

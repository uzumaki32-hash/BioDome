// ════════════════════════════════════════════════════════════════════
//  api.ts — CONEXIÓN CON EL BACKEND (Java)
// ════════════════════════════════════════════════════════════════════
//
//  Este es el ÚNICO archivo del frontend que habla con el backend.
//
//  1. Las "interface" describen la forma del JSON que manda Java.
//     Son copias de los records de backend/src/main/java/bdl/lexer/ y bdl/parser/.
//     Si cambias un record en Java, cambia aquí también la interfaz.
//
//  2. Las funciones usan fetch() para hacer peticiones HTTP a /api/...
//     Vite (vite.config.ts) reenvía esas peticiones a http://localhost:7070,
//     donde corre el servidor Java.
//
//  Explicación completa: docs/09-conexion-backend-frontend.md
// ════════════════════════════════════════════════════════════════════

// ── Forma de los datos (igual que en Java) ──────────────────────────

/** Igual que bdl.lexer.Token */
export interface Token {
  tipo: string; // "PR_SENSOR", "ID", ...
  categoria: string; // "PALABRA_RESERVADA", "IDENTIFICADOR", "LITERAL", "OPERADOR", "DELIMITADOR", "FIN"
  lexema: string; // el texto tal cual: "sensor"
  linea: number;
  columna: number;
}

/** Igual que bdl.lexer.ErrorLexico */
export interface ErrorLexico {
  codigo: string;
  mensaje: string;
  linea: number;
  columna: number;
}

/** Igual que bdl.lexer.Simbolo */
export interface Simbolo {
  lexema: string; // el texto tal cual: "temp", "sensor", "30C", ";", "#"
  token: string; // "ID", "PR_SENSOR", "LIT_TEMP", ... o "ERROR"
  categoria: string; // "PALABRA_RESERVADA", "IDENTIFICADOR", "LITERAL", "OPERADOR", "DELIMITADOR" o "ERROR"
  linea: number;
  columna: number;
  existe: boolean; // false si ese lexema dio error léxico
}

/** Igual que bdl.lexer.ResultadoLexico — la respuesta de POST /api/lex */
export interface ResultadoLexico {
  tokens: Token[];
  errores: ErrorLexico[];
  simbolos: Simbolo[];
}

/** Igual que bdl.parser.Nodo — un nodo del árbol sintáctico */
export interface Nodo {
  tipo: string; // "dome", "sensor", "if", "comparación", "ID", ...
  valor: string; // nombre, operador o número ("" si no tiene)
  linea: number;
  columna: number;
  hijos: Nodo[]; // los nodos que están dentro de este
}

/** Igual que bdl.parser.ErrorSintactico (misma forma que ErrorLexico, con código SIN-...) */
export interface ErrorSintactico {
  codigo: string;
  mensaje: string;
  linea: number;
  columna: number;
}

/** Igual que bdl.parser.Declaracion — lo que el parser sabe de cada nombre declarado */
export interface Declaracion {
  nombre: string;
  categoria: string; // "domo", "sensor" o "actuador"
  tipo: string; // "temperature", "irrigation", ... ("" para el domo)
  ubicacion: string; // "@A1" ("" para el domo)
  linea: number;
}

/** Igual que bdl.parser.ResultadoSintactico */
export interface ResultadoSintactico {
  arbol: Nodo; // el AST
  derivacion: Nodo | null; // el árbol de derivación (null si hubo errores sintácticos)
  errores: ErrorSintactico[];
  declaraciones: Declaracion[];
}

/** La respuesta de POST /api/analizar: una parte por cada fase */
export interface ResultadoAnalisis {
  lexico: ResultadoLexico;
  sintactico: ResultadoSintactico;
}

/** Cada elemento de la respuesta de GET /api/reservadas */
export interface PalabraReservada {
  palabra: string; // "dome"
  token: string; // "PR_DOME"
  descripcion: string;
}

// ── Peticiones al backend ───────────────────────────────────────────

/**
 * Manda el código al backend para que lo analice.
 *   POST /api/lex   con body  { "codigo": "..." }
 */
export async function analizarLexico(codigo: string): Promise<ResultadoLexico> {
  const respuesta = await fetch('/api/lex', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ codigo: codigo }),
  });

  if (!respuesta.ok) {
    throw new Error(`El backend respondió con error HTTP ${respuesta.status}`);
  }
  return await respuesta.json();
}

/**
 * Manda el código al backend para que haga el análisis léxico Y el sintáctico.
 *   POST /api/analizar   con body  { "codigo": "..." }
 */
export async function analizarCodigo(codigo: string): Promise<ResultadoAnalisis> {
  const respuesta = await fetch('/api/analizar', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ codigo: codigo }),
  });

  if (!respuesta.ok) {
    throw new Error(`El backend respondió con error HTTP ${respuesta.status}`);
  }
  return await respuesta.json();
}

/**
 * Pide al backend la lista de palabras reservadas.
 *   GET /api/reservadas
 */
export async function obtenerPalabrasReservadas(): Promise<PalabraReservada[]> {
  const respuesta = await fetch('/api/reservadas');

  if (!respuesta.ok) {
    throw new Error(`El backend respondió con error HTTP ${respuesta.status}`);
  }
  return await respuesta.json();
}

// ════════════════════════════════════════════════════════════════════
//  tablas.ts — LAS TABLAS DE RESULTADOS (panel derecho)
// ════════════════════════════════════════════════════════════════════
//
//  Recibe los datos que mandó el backend y los escribe en las pestañas:
//  Tokens, Símbolos, Árbol, Derivación, Errores y Palabras reservadas.
// ════════════════════════════════════════════════════════════════════

import { Declaracion, ErrorLexico, ErrorSintactico, Nodo, PalabraReservada, Simbolo, Token } from './api';

// ── Llenar cada tabla ───────────────────────────────────────────────

/**
 * Escribe los tokens en la tabla.
 * Al dar clic en una fila se ejecuta alDarClic con ese token (para ir a su línea).
 */
export function mostrarTokens(tokens: Token[], alDarClic: (token: Token) => void): void {
  const tabla = vaciarTabla('tab-tokens');

  for (let i = 0; i < tokens.length; i++) {
    const token = tokens[i];
    const fila = agregarFila(tabla, [i + 1, token.lexema, token.tipo, token.categoria, token.linea, token.columna]);

    fila.cells[3].className = token.categoria; // la clase CSS da el color según la categoría (style.css)
    fila.onclick = function () {
      alDarClic(token);
    };
  }

  ponerContador('n-tokens', tokens.length);
}

/**
 * Escribe la tabla de símbolos: un renglón por CADA lexema que leyó el léxico
 * (igual que MatrixCore), también los que dieron error (Existe = No).
 * Lexema, token, categoría, línea, columna y existe los llena el léxico (simbolos).
 * "Declarado como", tipo y ubicación los llena el sintáctico (declaraciones),
 * solo para los identificadores. Se juntan por el nombre.
 * Al dar clic en una fila se ejecuta alDarClic (para ir a su línea).
 */
export function mostrarSimbolos(
  simbolos: Simbolo[],
  declaraciones: Declaracion[],
  alDarClic: (simbolo: Simbolo) => void,
): void {
  const tabla = vaciarTabla('tab-simbolos');

  for (let i = 0; i < simbolos.length; i++) {
    const s = simbolos[i];

    // Buscar la declaración de este nombre (si no se declaró, se queda en blanco)
    let declaradoComo = '';
    let tipo = '';
    let ubicacion = '';
    if (s.token === 'ID') {
      for (const d of declaraciones) {
        if (d.nombre === s.lexema) {
          declaradoComo = d.categoria;
          tipo = d.tipo;
          ubicacion = d.ubicacion;
          break;
        }
      }
    }

    let existe = 'Sí';
    if (!s.existe) {
      existe = 'No';
    }

    const fila = agregarFila(tabla, [i + 1, s.lexema, s.token, s.categoria, s.linea, s.columna, existe,
      declaradoComo, tipo, ubicacion]);
    fila.cells[3].className = s.categoria; // mismo color que en la tabla de tokens
    if (!s.existe) {
      fila.cells[6].className = 'SINTACTICO'; // "No" en rojo, como los errores
    }
    fila.onclick = function () {
      alDarClic(s);
    };
  }

  ponerContador('n-simbolos', simbolos.length);
}

/**
 * Escribe los errores de las dos fases en una sola tabla.
 * El código dice de qué fase es: LEX-... léxico, SIN-... sintáctico.
 */
export function mostrarErrores(
  erroresLexicos: ErrorLexico[],
  erroresSintacticos: ErrorSintactico[],
  alDarClic: (error: ErrorLexico) => void,
): void {
  const tabla = vaciarTabla('tab-errores');
  const errores = erroresLexicos.concat(erroresSintacticos);

  for (const error of errores) {
    const fila = agregarFila(tabla, [error.codigo, error.mensaje, error.linea, error.columna]);
    fila.cells[0].className = error.codigo.startsWith('LEX') ? 'LEXICO' : 'SINTACTICO';
    fila.onclick = function () {
      alDarClic(error);
    };
  }

  ponerContador('n-errores', errores.length);
}

export function mostrarPalabrasReservadas(palabras: PalabraReservada[]): void {
  const tabla = vaciarTabla('tab-reservadas');

  for (const p of palabras) {
    agregarFila(tabla, [p.palabra, p.token, p.descripcion]);
  }
}

// ── Árboles (AST y derivación) ──────────────────────────────────────

/**
 * Dibuja un árbol como texto con ramas, un renglón por nodo:
 *
 *     programa
 *     └─ dome Tropical01
 *        ├─ sensor temp
 *        │  ├─ tipo temperature
 *        │  └─ ubicación @A1
 *        └─ every 10min
 *
 * Al dar clic en un renglón se ejecuta alDarClic con ese nodo (para ir a su línea).
 */
export function mostrarArbol(idContenedor: string, arbol: Nodo, alDarClic: (nodo: Nodo) => void): void {
  const contenedor = document.getElementById(idContenedor) as HTMLDivElement;
  contenedor.innerHTML = '';
  dibujarNodo(contenedor, arbol, '', '', alDarClic);
}

/**
 * Dibuja el árbol de derivación. Se ve igual que el AST, pero:
 *   - los nodos de adentro son REGLAS de la gramática (declaracion, bloque, factor...)
 *   - las hojas son TODOS los tokens, en orden: PUNTO_COMA ;  LLAVE_A {  ID temp ...
 * Si hubo errores sintácticos el backend manda null: el programa no se pudo derivar.
 */
export function mostrarDerivacion(derivacion: Nodo | null, alDarClic: (nodo: Nodo) => void): void {
  if (derivacion === null) {
    const contenedor = document.getElementById('derivacion') as HTMLDivElement;
    contenedor.innerHTML = '';
    const aviso = document.createElement('p');
    aviso.className = 'aviso';
    aviso.textContent = 'Hay errores sintácticos: corrígelos para ver el árbol de derivación.';
    contenedor.appendChild(aviso);
    return;
  }
  mostrarArbol('derivacion', derivacion, alDarClic);
}

/**
 * Dibuja un nodo y luego, uno por uno, a sus hijos (es recursiva, como el parser).
 *   ramaPropia:  lo que va antes del nombre de ESTE nodo ("├─ " o "└─ ")
 *   ramaHijos:   lo que va antes de sus hijos ("│  " si hay más hermanos abajo, "   " si no)
 */
function dibujarNodo(
  contenedor: HTMLElement,
  nodo: Nodo,
  ramaPropia: string,
  ramaHijos: string,
  alDarClic: (nodo: Nodo) => void,
): void {
  const renglon = document.createElement('div');
  renglon.className = 'nodo';

  const rama = document.createElement('span');
  rama.className = 'rama';
  rama.textContent = ramaPropia;

  const tipo = document.createElement('b');
  tipo.textContent = nodo.tipo;

  // En el árbol de derivación, cada hoja es un token: se pinta distinto de las reglas.
  if (contenedor.id === 'derivacion' && nodo.hijos.length === 0) {
    tipo.className = 'token';
  }

  const valor = document.createElement('span');
  valor.className = 'valor';
  valor.textContent = nodo.valor === '' ? '' : ' ' + nodo.valor;

  renglon.append(rama, tipo, valor);
  renglon.onclick = function () {
    alDarClic(nodo);
  };
  contenedor.appendChild(renglon);

  for (let i = 0; i < nodo.hijos.length; i++) {
    const esElUltimo = i === nodo.hijos.length - 1;
    if (esElUltimo) {
      dibujarNodo(contenedor, nodo.hijos[i], ramaHijos + '└─ ', ramaHijos + '   ', alDarClic);
    } else {
      dibujarNodo(contenedor, nodo.hijos[i], ramaHijos + '├─ ', ramaHijos + '│  ', alDarClic);
    }
  }
}

// ── Pestañas ────────────────────────────────────────────────────────

/** Al dar clic en una pestaña, se muestra su panel y se ocultan los demás. */
export function iniciarPestanas(): void {
  const botones = document.querySelectorAll('.pestanas button');

  for (const boton of botones) {
    boton.addEventListener('click', function () {
      // 1. Ocultar todo
      for (const elemento of document.querySelectorAll('.pestanas button, .panel')) {
        elemento.classList.remove('activa');
      }
      // 2. Mostrar la pestaña elegida y su panel.
      //    Cada botón tiene data-tab="tokens" y su panel se llama id="tab-tokens".
      boton.classList.add('activa');
      const nombre = boton.getAttribute('data-tab');
      document.getElementById('tab-' + nombre)?.classList.add('activa');
    });
  }
}

// ── Ayudantes ───────────────────────────────────────────────────────

/** Borra las filas de la tabla del panel indicado y devuelve su <tbody> para llenarlo. */
function vaciarTabla(idPanel: string): HTMLTableSectionElement {
  const cuerpo = document.querySelector('#' + idPanel + ' tbody') as HTMLTableSectionElement;
  cuerpo.innerHTML = '';
  return cuerpo;
}

/** Agrega una fila al final de la tabla, con una celda por cada valor. */
function agregarFila(cuerpo: HTMLTableSectionElement, valores: (string | number)[]): HTMLTableRowElement {
  const fila = cuerpo.insertRow();
  for (const valor of valores) {
    const celda = fila.insertCell();
    celda.textContent = String(valor); // textContent: el texto se muestra tal cual, sin interpretarse como HTML
  }
  return fila;
}

/** Cambia el número que aparece junto al nombre de la pestaña. */
function ponerContador(id: string, cantidad: number): void {
  const contador = document.getElementById(id) as HTMLElement;
  contador.textContent = String(cantidad);
}

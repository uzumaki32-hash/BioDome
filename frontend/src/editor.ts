// ------------------------------------------------------------------
//  editor.ts — EL EDITOR DE CÓDIGO (panel izquierdo)
// ------------------------------------------------------------------
//
//  El editor es un <textarea> normal, más:
//    - números de línea a la izquierda,
//    - colores para palabras reservadas, números, textos y comentarios
//      (resaltado.ts),
//    - la tecla Tab escribe 4 espacios,
//    - Ctrl + Enter ejecuta el análisis,
//    - una función para mover el cursor a una línea y columna.
// ------------------------------------------------------------------

import { colorearCodigo } from './resaltado';

const areaDeTexto = document.getElementById('codigo') as HTMLTextAreaElement;
const numerosDeLinea = document.getElementById('lineas') as HTMLPreElement;
const capaDeColores = document.getElementById('resaltado') as HTMLPreElement;

/** Devuelve el código escrito en el editor. */
export function obtenerCodigo(): string {
  return areaDeTexto.value;
}

/** Reemplaza el contenido del editor. */
export function ponerCodigo(texto: string): void {
  areaDeTexto.value = texto;
  actualizar();
}

/** Vuelve a pintar los colores (por ejemplo, cuando llegan las palabras reservadas). */
export function repintar(): void {
  actualizar();
}

/**
 * Prepara el editor.
 * alPresionarCtrlEnter es la función que se ejecuta con Ctrl + Enter (analizar).
 */
export function iniciarEditor(alPresionarCtrlEnter: () => void): void {
  // Al escribir: recalcular los números de línea y los colores
  areaDeTexto.addEventListener('input', actualizar);

  // Al desplazar el texto: desplazar igual los números y la capa de colores
  areaDeTexto.addEventListener('scroll', function () {
    numerosDeLinea.scrollTop = areaDeTexto.scrollTop;
    capaDeColores.scrollTop = areaDeTexto.scrollTop;
    capaDeColores.scrollLeft = areaDeTexto.scrollLeft;
  });

  // Teclas especiales
  areaDeTexto.addEventListener('keydown', function (evento) {
    if (evento.key === 'Tab') {
      evento.preventDefault(); // que no salte a otro botón
      areaDeTexto.setRangeText('    ', areaDeTexto.selectionStart, areaDeTexto.selectionEnd, 'end');
      actualizar();
    }
    if (evento.key === 'Enter' && evento.ctrlKey) {
      alPresionarCtrlEnter();
    }
  });
}

/** Mueve el cursor del editor a una línea y columna (las dos empiezan en 1). */
export function irALinea(linea: number, columna: number): void {
  const lineas = areaDeTexto.value.split('\n');

  // El textarea cuenta posiciones desde el inicio del texto, así que sumamos
  // la longitud de todas las líneas anteriores (+1 por cada salto de línea).
  let posicion = 0;
  for (let i = 0; i < linea - 1; i++) {
    posicion = posicion + lineas[i].length + 1;
  }
  posicion = posicion + (columna - 1);

  areaDeTexto.focus();
  areaDeTexto.setSelectionRange(posicion, posicion);
}

/** Cada vez que cambia el texto: números de línea y colores. */
function actualizar(): void {
  actualizarNumerosDeLinea();
  // innerHTML porque colorearCodigo() devuelve HTML con <span> de colores
  // (el texto ya viene escapado, así que lo que escriba el usuario no se interpreta como HTML)
  capaDeColores.innerHTML = colorearCodigo(areaDeTexto.value);
}

function actualizarNumerosDeLinea(): void {
  const cantidadDeLineas = areaDeTexto.value.split('\n').length;

  let texto = '';
  for (let i = 1; i <= cantidadDeLineas; i++) {
    texto = texto + i + '\n';
  }
  numerosDeLinea.textContent = texto;
}

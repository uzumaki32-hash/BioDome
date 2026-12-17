# BioDome (BDL)

Lenguaje de dominio específico para describir, monitorear y automatizar **ecosistemas artificiales** (domos, invernaderos, biósferas): sensores (temperatura, humedad, suelo, luz, CO₂), actuadores (riego, ventilación, iluminación) y reglas que se evalúan cada cierto intervalo. Extensión de archivo: `.bdl`.

Proyecto de la materia **Lenguajes y Autómatas I**. Este repositorio contiene el compilador (backend en Java) y un IDE web (frontend en TypeScript).

---

## Integrantes

- FLETES MENDEZ JORGE ANTONIO
- CORTES HIDALGO CARLOS DAVID
- GONZALEZ LLANOS JEIKOB XAIVER
- AQUINO MONTAÑO ESAU OSBALDO

---

## 1. Estructura del proyecto

```
BioDome/
├── README.md                 ← este archivo
├── docs/                     ← especificación del lenguaje (ER, autómatas, tokens...)
├── ejemplos/
│   └── Invernadero.bdl       ← programa de prueba
├── backend/                  ← Java 21 + Maven + Javalin (puerto 7070)
│   ├── pom.xml
│   └── src/
│       ├── main/java/bdl/
│       │   ├── lexer/
│       │   │   ├── TipoToken.java           ← enum con todos los tokens (aquí están las palabras reservadas)
│       │   │   ├── PalabrasReservadas.java  ← tabla de búsqueda de reservadas
│       │   │   ├── Lexer.java               ← el analizador léxico
│       │   │   ├── Token.java               ← (tipo, categoría, lexema, línea, columna)
│       │   │   ├── Simbolo.java             ← entrada de la tabla de símbolos
│       │   │   ├── ErrorLexico.java         ← (código, mensaje, línea, columna)
│       │   │   └── ResultadoLexico.java     ← tokens + errores + símbolos
│       │   ├── parser/
│       │   │   ├── Parser.java              ← el analizador sintáctico (un método por regla)
│       │   │   ├── Nodo.java                ← nodo del árbol sintáctico
│       │   │   ├── ErrorSintactico.java     ← (código, mensaje, línea, columna)
│       │   │   ├── Declaracion.java         ← categoría, tipo y ubicación de cada nombre
│       │   │   └── ResultadoSintactico.java ← árbol + errores + declaraciones
│       │   └── api/
│       │       └── Servidor.java            ← API HTTP
│       └── test/java/bdl/
│           ├── lexer/LexerTest.java         ← pruebas JUnit del léxico
│           └── parser/ParserTest.java       ← pruebas JUnit del sintáctico
└── frontend/                 ← Vite + TypeScript (puerto 5173)
    ├── package.json
    ├── vite.config.ts        ← redirige /api → backend :7070
    ├── index.html
    └── src/
        ├── main.ts           ← punto de entrada: qué pasa al pulsar Analizar
        ├── editor.ts         ← editor (números de línea, Tab, Ctrl+Enter)
        ├── resaltado.ts      ← colores del código mientras se escribe (como MatrixCore)
        ├── tablas.ts         ← tablas de resultados y pestañas
        ├── api.ts            ← ÚNICO archivo que habla con el backend
        └── style.css
```

---

## 2. Requisitos

| Herramienta | Versión mínima | Para qué | Descarga |
|---|---|---|---|
| **JDK** | 21 o superior | Compilar y correr el backend | https://adoptium.net (Temurin 21 LTS) |
| **Maven** | 3.9+ | Dependencias, compilar y pruebas del backend | https://maven.apache.org/download.cgi |
| **Node.js** | 18+ (recomendado 20 o 22 LTS) | Frontend (incluye `npm`) | https://nodejs.org |
| **Git** | cualquiera | Descargar el repositorio (opcional si usan ZIP) | https://git-scm.com |
| Navegador | Chrome, Edge o Firefox actual | Usar el IDE | — |

### Verificar que están instalados

Abre una terminal (PowerShell, CMD o Git Bash) y ejecuta:

```bash
java -version
```
```bash
mvn -v
```
```bash
node -v
```
```bash
npm -v
```

Debe salir algo como `java version "21..."` (o mayor), `Apache Maven 3.9...`, `v20...` / `v22...` y un número de versión de npm. Si alguno dice *"no se reconoce como comando"*, ve a [Solución de problemas](#9-solución-de-problemas).

### Instalar Maven en Windows (si no lo tienes)

1. Descarga el **Binary zip archive** de https://maven.apache.org/download.cgi.
2. Descomprímelo, por ejemplo en `C:\Program Files\Maven\apache-maven-3.9.9`.
3. Busca en Windows *"Editar las variables de entorno del sistema"* → **Variables de entorno**.
4. En **Path** agrega `C:\Program Files\Maven\apache-maven-3.9.9\bin`.
5. Verifica que exista `JAVA_HOME` apuntando a tu JDK (por ejemplo `C:\Program Files\Eclipse Adoptium\jdk-21...`). El instalador de Temurin puede crearla si marcas la opción *"Set JAVA_HOME"*.
6. **Cierra y vuelve a abrir** la terminal y prueba `mvn -v`.

---

## 3. Descargar el proyecto

### Opción A — con Git

```bash
git clone https://github.com/Crudecraft9/BioDome.git
```
```bash
cd BioDome
```

### Opción B — como ZIP

1. Entra a https://github.com/Crudecraft9/BioDome → botón **Code → Download ZIP**.
2. Descomprímelo y entra a la carpeta `BioDome`.

> No copien las carpetas `backend/target/`, `frontend/node_modules/` ni `frontend/dist/` entre computadoras: se generan solas y están en `.gitignore`.

---

## 4. Ejecutar

Se necesitan **dos terminales abiertas al mismo tiempo**: una para el backend y otra para el frontend.

### Terminal 1 — Backend (Java)

```bash
cd backend
```
```bash
mvn compile exec:java
```

- La **primera vez** Maven descarga las dependencias (Javalin, Jackson, JUnit); puede tardar 1–2 minutos.
- Está listo cuando aparece una línea como:
  `Javalin started in ...ms \o/` y `Listening on http://localhost:7070/`
- Deja esta terminal abierta. Para detenerlo: `Ctrl + C`.

### Terminal 2 — Frontend (TypeScript)

```bash
cd frontend
```
```bash
npm install
```
(solo la primera vez, o cuando cambie `package.json`)

```bash
npm run dev
```

- Está listo cuando aparece: `Local: http://localhost:5173/`
- Abre **http://localhost:5173** en el navegador.
- Para detenerlo: `Ctrl + C`.

> El frontend redirige todas las peticiones `/api/...` al backend (`vite.config.ts`), por eso **el backend debe estar corriendo** antes de analizar código.

### Atajo desde la app de Claude

El archivo `.claude/launch.json` define dos servidores (`backend` y `frontend`) que se pueden arrancar desde el panel de vista previa de Claude Code.

### Compilar el frontend para entregar (opcional)

```bash
cd frontend
```
```bash
npm run build
```

Revisa los tipos con TypeScript y genera la versión optimizada en `frontend/dist/`.

---
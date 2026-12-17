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
├── README.md                
├── docs/                     
├── ejemplos/
│   └── Invernadero.bdl       
├── backend/                  
│   ├── pom.xml
│   └── src/
│       ├── main/java/bdl/
│       │   ├── lexer/
│       │   │   ├── TipoToken.java           
│       │   │   ├── PalabrasReservadas.java  
│       │   │   ├── Lexer.java               
│       │   │   ├── Token.java               
│       │   │   ├── Simbolo.java             
│       │   │   ├── ErrorLexico.java        
│       │   │   └── ResultadoLexico.java    
│       │   ├── parser/
│       │   │   ├── Parser.java              
│       │   │   ├── Nodo.java                
│       │   │   ├── ErrorSintactico.java     
│       │   │   ├── Declaracion.java         
│       │   │   └── ResultadoSintactico.java 
│       │   └── api/
│       │       └── Servidor.java            
│       └── test/java/bdl/
│           ├── lexer/LexerTest.java          
│           └── parser/ParserTest.java      
└── frontend/                 
    ├── package.json
    ├── vite.config.ts        
    ├── index.html
    └── src/
        ├── main.ts           
        ├── editor.ts         
        ├── resaltado.ts     
        ├── tablas.ts         
        ├── api.ts            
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
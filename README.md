# Gestión de Evaluaciones – TP Desarrollo de Software 2026 (Grupo 01)

Implementación del diseño del TP de Diseño de Sistemas: una API REST en Spring Boot (`/api`) y un
frontend web en Next.js (`/frontend`) sobre PostgreSQL.

| Carpeta | Contenido |
|---|---|
| [`api/`](api) | API REST (Java 21, Spring Boot 3.5, JPA/Hibernate, patrón DAO), scripts de la base y tests |
| [`frontend/`](frontend) | Aplicación web Next.js 16 (React 19, TypeScript) |
| [`diagrama_de_clases/`](diagrama_de_clases) | Diagrama de clases (PlantUML + SVG) |
| [`diagrama_de_secuencia/`](diagrama_de_secuencia) | Diagramas de secuencia de cada CU (PlantUML + SVG) |
| [`diagrama_de_despliegue/`](diagrama_de_despliegue), [`diagrama_entidad_relacion/`](diagrama_entidad_relacion), [`diseño_entradas_salidas/`](diseño_entradas_salidas) | Resto de la documentación de DS |

Casos de uso implementados: **CU001, CU006, CU009, CU013, CU017, CU020, CU021, CU022, CU023, CU024, CU029,
CU025, CU026 y CU028**. CU030, CU031 y CU033 (opcional) se muestran como "en construcción".

---

## 1. Requisitos

- **Java 21** o superior (JDK). Maven no hace falta: se usa el wrapper `mvnw`.
- **Docker Desktop** (para PostgreSQL 16).
- **Node.js 20.9** o superior (incluye npm).

## 2. Base de datos

La base corre en un contenedor de PostgreSQL 16 (`api/docker-compose.yml`, puerto **5434** de la PC).
La primera vez que se crea el contenedor, Docker ejecuta `api/src/main/resources/db/esquema.sql`
(tablas) y `db/seed.sql` (datos de prueba).

```bash
cd api
docker compose up -d
```

### Comando de seed

Recrea todas las tablas y vuelve a cargar los datos de prueba (con el contenedor levantado):

```bash
# Windows (PowerShell)
cd api
.\scripts\seed.ps1

# Linux / macOS / Git Bash
cd api
sh scripts/seed.sh
```

También se puede pedir que la API recargue la base al arrancar con la variable `INICIALIZAR_BD=always`.

## 3. Backend (API REST)

```bash
cd api
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

- API en `http://localhost:8080/api`.
- **Swagger UI**: `http://localhost:8080/swagger-ui.html` (especificación OpenAPI en `http://localhost:8080/api-docs`).
- La conexión a la base y los parámetros del cuestionario (tiempo máximo, preguntas por bloque, accesos,
  plazo, longitud de la clave, instrucciones) están en `api/src/main/resources/application.yml`.
- El LDAP de la organización se simula con un servidor LDAP embebido (`ldap/consultores.ldif`, puerto 8389).

## 4. Frontend (Next.js)

```bash
cd frontend
npm install
npm run dev          # desarrollo, o bien: npm run build && npm start
```

Abrir `http://localhost:3000`. Next.js reenvía las llamadas a `/api` hacia `http://localhost:8080`
(se puede cambiar con la variable `API_URL`), así la cookie de sesión del consultor queda en el mismo origen.

## 5. Tests

```bash
cd api
./mvnw test
```

- **85 tests**: pruebas unitarias con **JUnit 5 + Mockito** de los gestores y pruebas de integración de la
  API (MockMvc) sobre una base H2 en modo PostgreSQL con los mismos scripts y datos de prueba.
- Reporte de cobertura (JaCoCo): `api/target/site/jacoco/index.html`.
- Cobertura de líneas obtenida **solo con las pruebas unitarias con Mockito** (`GestorPreguntasTest`,
  `GestorOpcionesRespuestaTest`, `GestorPuestosTest`, `GestorCandidatosTest`, `GestorAuditoriaTest`):

| Servicio | Líneas | Ramas |
|---|---|---|
| `GestorPreguntas` | 100 % | 91 % |
| `GestorOpcionesRespuesta` | 100 % | 97 % |
| `GestorPuestos` | 100 % | 94 % |
| `GestorCandidatos` | 100 % | 86 % |
| `GestorAuditoria` | 100 % | – |

Para medir solo esas pruebas:
`./mvnw test -Dtest="GestorPreguntasTest*,GestorOpcionesRespuestaTest,GestorPuestosTest,GestorCandidatosTest,GestorAuditoriaTest"`.

## 6. Usuarios y datos de prueba

**Consultores (LDAP):**

| Usuario | Contraseña |
|---|---|
| `LFERRARI` | `Ferrari2026` |
| `TBIANCHI` | `Bianchi.2026` |
| `CROSSI` | `Rossi#2026` |

**Candidatos para CU026** (tipo de documento DNI):

| Documento | Clave | Situación |
|---|---|---|
| 42111001 | `ACTIVA27` | Cuestionario ACTIVO vigente: instrucciones y cuestionario completo |
| 42111002 | `VENCID38` | ACTIVO creado hace 10 días: "Tiempo de espera alcanzado." |
| 42111003 | `PROCES49` | EN_PROCESO: retoma en el bloque 2 |
| 42111004 | `TIEMPO52` | EN_PROCESO iniciado hace 30 minutos: "Tiempo máximo alcanzado." |
| 42111005 | `ACCESO63` | EN_PROCESO con 3 accesos: "Cantidad máxima de accesos alcanzada." |

Otros datos útiles:

- **CU006**: `api/ejemplos/candidatos.csv` crea 3 candidatos, actualiza 1, elimina 1 e informa 2 líneas con error.
- **CU025**: los candidatos 16 a 20 (GARCÍA, MOLINA, CASTRO, ORTIZ, SILVA) se pueden evaluar; el puesto 3030
  (DISEÑADOR UX) tiene una competencia no evaluable.
- **CU028**: 1515 PROGRAMADOR tiene dos evaluaciones con todos los estados; 7845 SOPORTE TÉCNICO no tiene evaluaciones.

## 7. Endpoints por caso de uso

Todos los servicios, salvo los de CU001 y CU026, requieren la sesión del consultor (cookie `SESION_GE`);
sin ella responden **401**. Los errores de validación responden **400** con todos los errores juntos:

```json
{ "tipo": "ERROR", "titulo": "Datos incompletos o inválidos", "descripcion": null,
  "errores": ["Falta ingresar el código.", "Falta ingresar la descripción."], "campoConFoco": null }
```

Los textos se convierten a mayúsculas en el servidor (salvo la contraseña). En los ejemplos con `curl`,
`-c`/`-b cookies.txt` guarda y reenvía la cookie de sesión. En la consola de Windows, si el JSON tiene tildes,
conviene guardarlo en un archivo UTF-8 y enviarlo con `--data-binary @datos.json` (la consola no pasa los
argumentos en UTF-8).

### CU001 – Autenticar usuario

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/autenticacion/consultor` | Inicia la sesión del consultor (LDAP) |
| GET | `/api/autenticacion/sesion` | Consultor de la sesión, o 401 |
| POST | `/api/autenticacion/candidato` | Valida documento y clave del candidato y habilita CU026 |
| POST | `/api/autenticacion/cerrar-sesion` | Cierra la sesión |

```bash
curl -c cookies.txt -H "Content-Type: application/json" \
  -d '{"usuario":"LFERRARI","contrasena":"Ferrari2026"}' http://localhost:8080/api/autenticacion/consultor
# 200 {"nombreUsuario":"LFERRARI","nombre":"LUCIA","apellido":"FERRARI","valido":true}
```

### CU006 – Importar candidatos

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/candidatos/importacion` | Archivo .csv (multipart, campo `archivo`); devuelve la estadística |

```bash
curl -b cookies.txt -F "archivo=@api/ejemplos/candidatos.csv" http://localhost:8080/api/candidatos/importacion
# 200 {"candidatosCreados":3,"candidatosActualizados":1,"candidatosEliminados":1,
#      "errores":["Línea 7: falta el nombre.","Línea 8: el tipo de documento (DNI, LE, LC o PP) no es válido: XX."]}
```

### CU009 – Dar de alta puesto

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/puestos/empresas` | Empresas |
| GET | `/api/puestos/competencias` | Competencias vigentes |
| POST | `/api/puestos` | Registra el puesto (201) o devuelve los errores (400) |

```bash
curl -b cookies.txt -H "Content-Type: application/json" http://localhost:8080/api/puestos -d '{
  "codigo":"5050","nombre":"ANALISTA QA","descripcion":"PRUEBAS DE SOFTWARE","idEmpresa":1,
  "competencias":[{"codigoCompetencia":"C02","ponderacionMinima":6},{"codigoCompetencia":"C03","ponderacionMinima":4}]}'
# 201 {"tipo":"EXITO","descripcion":"El puesto ANALISTA QA se ha creado correctamente. ¿Desea cargar otro?",...}
```

### CU013 – Dar de alta competencia

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/competencias` | Registra la competencia (201) o devuelve los errores (400) |

```bash
curl -b cookies.txt -H "Content-Type: application/json" http://localhost:8080/api/competencias \
  -d '{"codigo":"C50","nombre":"ESCUCHA ACTIVA","descripcion":"CAPACIDAD DE ESCUCHAR"}'
```

### CU017 – Dar de alta factor

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/factores/competencias` | Competencias vigentes |
| GET | `/api/factores?codigoCompetencia=C01` | Factores de la competencia, ordenados por nro de orden |
| GET | `/api/factores/ordenes-disponibles?codigoCompetencia=C01` | Números de orden libres, por ejemplo `[3]` |
| POST | `/api/factores` | Registra el factor (201) o devuelve los errores (400) |

```bash
curl -b cookies.txt -H "Content-Type: application/json" http://localhost:8080/api/factores \
  -d '{"codigo":"F50","nombre":"DELEGACIÓN","descripcion":"DELEGA TAREAS","codigoCompetencia":"C01","nroOrden":3}'
```

### CU020 – Gestionar preguntas

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/preguntas/competencias` | Competencias para el filtro |
| GET | `/api/preguntas/factores?codigoCompetencia=C01` | Factores de la competencia |
| GET | `/api/preguntas?codigoCompetencia=C01&codigoFactor=F01&nombre=DEC` | Búsqueda (sin filtros: todas) |

### CU021 – Dar de alta pregunta

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/preguntas/opciones-respuesta` | Opciones de respuesta |
| GET | `/api/preguntas/opciones-respuesta/FRECUENCIA` | Ítems de la opción (grilla de ponderaciones) |
| POST | `/api/preguntas` | Registra la pregunta (201) o devuelve los errores (400) |

```bash
curl -b cookies.txt -H "Content-Type: application/json" http://localhost:8080/api/preguntas -d '{
  "nombre":"DELEGAR TAREAS","enunciado":"¿DELEGA TAREAS EN SU EQUIPO?","codigoFactor":"F01",
  "nombreOpcionRespuesta":"FRECUENCIA","ponderaciones":[{"ordenItem":1,"ponderacion":0},
  {"ordenItem":2,"ponderacion":1},{"ordenItem":3,"ponderacion":2},{"ordenItem":4,"ponderacion":3},{"ordenItem":5,"ponderacion":4}]}'
```

### CU022 – Modificar pregunta

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/preguntas/P001` | Datos de la pregunta con la ponderación de cada ítem |
| PUT | `/api/preguntas/P001` | Modifica (200, "La operación ha culminado con éxito") y registra la auditoría; si la pregunta ya existe en el factor responde 400 con `"campoConFoco":"nombre"` |

### CU023 – Dar de baja pregunta

| Método | Ruta | Descripción |
|---|---|---|
| DELETE | `/api/preguntas/P002` | Baja lógica y registro de auditoría (usuario, fecha y hora) |

```bash
curl -b cookies.txt -X DELETE http://localhost:8080/api/preguntas/P002
# 200 {"tipo":"EXITO","descripcion":"Los datos de la pregunta ASUMIR RESPONSABILIDAD han sido eliminados del sistema.",...}
```

### CU024 – Gestionar opciones de respuesta

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/opciones-respuesta?nombre=FREC` | Búsqueda por nombre con criterio "contiene" (sin nombre: todas) |

### CU029 – Dar de alta opción de respuesta

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/opciones-respuesta` | Registra la opción (201) o devuelve los errores (400) |

```bash
curl -b cookies.txt -H "Content-Type: application/json" http://localhost:8080/api/opciones-respuesta \
  -d '{"nombre":"SÍ O NO","descripcion":"RESPUESTA BINARIA","items":[{"orden":1,"descripcion":"SÍ"},{"orden":2,"descripcion":"NO"}]}'
```

### CU025 – Evaluar candidatos

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/evaluaciones/candidatos?apellido=GAR` | Búsqueda de candidatos |
| POST | `/api/evaluaciones/verificacion` | Candidatos que ya tienen un cuestionario activo o en proceso (6.A) |
| GET | `/api/evaluaciones/funciones` | Funciones o puestos |
| GET | `/api/evaluaciones/funciones/1515/competencias` | Competencias requeridas y si son evaluables (9.A) |
| POST | `/api/evaluaciones/claves` | Genera las claves de ingreso |
| POST | `/api/evaluaciones` | Registra la evaluación (201) con las claves generadas |
| GET | `/api/evaluaciones/{id}/exportacion?nombreArchivo=...` | Descarga el .xls con candidatos y claves |

```bash
curl -b cookies.txt -H "Content-Type: application/json" http://localhost:8080/api/evaluaciones/claves \
  -d '{"codigoPuesto":"1515","nrosCandidatos":[16,17]}'
curl -b cookies.txt -X POST http://localhost:8080/api/evaluaciones
# 201 {"idEvaluacion":100,"nombreArchivo":"2026-12-02-10-44-PROGRAMADOR.xls"}
curl -b cookies.txt -o claves.xls http://localhost:8080/api/evaluaciones/100/exportacion
```

### CU026 – Completar cuestionario

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/cuestionario/ingreso` | Registra el acceso del candidato autenticado y devuelve el paso (INSTRUCCIONES, BLOQUE o FIN) |
| GET | `/api/cuestionario/instrucciones` | Instrucciones y tiempo total |
| POST | `/api/cuestionario/aceptar` | Comienza el cuestionario |
| GET | `/api/cuestionario/bloque` | Bloque actual con preguntas, opciones y segundos restantes |
| POST | `/api/cuestionario/bloque` | Guarda las respuestas del bloque y avanza (o informa las preguntas sin responder) |
| POST | `/api/cuestionario/salir` | Sale; lo respondido queda guardado |

```bash
curl -c cand.txt -H "Content-Type: application/json" http://localhost:8080/api/autenticacion/candidato \
  -d '{"tipoDocumento":"DNI","nroDocumento":"42111001","claveIngreso":"ACTIVA27"}'
curl -b cand.txt -X POST http://localhost:8080/api/cuestionario/ingreso
# 200 {"paso":"INSTRUCCIONES","nombreCandidato":"VEGA, LAURA","estado":"ACTIVO",...}
curl -b cand.txt -H "Content-Type: application/json" http://localhost:8080/api/cuestionario/bloque \
  -d '{"respuestas":[{"codigoPregunta":"<código de una pregunta del bloque>","ordenItemSeleccionado":3}]}'
```

### CU028 – Emitir orden de mérito

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/orden-merito/lista-puestos` y `/lista-empresas` | Listas de los filtros |
| GET | `/api/orden-merito/puestos?codigo=15` | Puestos con candidatos y evaluaciones completas |
| GET | `/api/orden-merito/puestos/1515/evaluaciones` | Evaluaciones del puesto (404 "El puesto seleccionado no posee evaluaciones.") |
| POST | `/api/orden-merito` | Orden de mérito de las evaluaciones elegidas o de TODAS |

```bash
curl -b cookies.txt -H "Content-Type: application/json" http://localhost:8080/api/orden-merito \
  -d '{"codigoPuesto":"1515","todasLasEvaluaciones":true}'
```

## 8. Diseño

### Capas

- **boundary** (`api/.../boundary`): controladores REST, uno por pantalla del diseño (`PantallaAltaPuesto`,
  `PantallaModifPregunta`, ...). Solo reciben y devuelven DTOs. La parte visual de cada pantalla está en `frontend/app`.
- **control**: gestores (`@Service`) con la lógica de negocio, independientes de la presentación.
- **dao**: un DAO por entidad sobre JPA (`EntityManager`), todos implementan `IDAO<T, ID>`; un gestor solo usa
  el DAO de su entidad y pide las demás a otros gestores.
- **entity** y **dto**.

### Patrones de diseño

| Patrón | Tipo | Dónde | Para qué |
|---|---|---|---|
| **Template Method** | Comportamiento | `dao/DAOGenerico` | `eliminarLogico` define el algoritmo de la baja lógica (buscar, marcar, guardar); cada DAO implementa el paso `marcarEliminado` |
| **Strategy** | Comportamiento | `control/importacion/EstrategiaImportacion` | CU006: `GestorCandidatos` elige crear, actualizar o eliminar según cada fila del archivo |
| **Builder** | Creacional | `dto/salida/MensajeSalidaBuilder` | Acumula todos los errores de validación y arma el `MensajeSalidaDTO` |
| **Facade** | Estructural | `control/GestorAuditoria` | Punto único para registrar la auditoría (CU022 y CU023) sin que los gestores conozcan cómo se arma y persiste el registro |

### Diagramas

- [Diagrama de clases](diagrama_de_clases/diagrama_de_clases.svg)
- Diagramas de secuencia: [CU001](diagrama_de_secuencia/CU001_Autenticar_Usuario.svg),
  [CU006](diagrama_de_secuencia/CU006_Importar_Candidatos.svg), [CU009](diagrama_de_secuencia/CU009_Dar_de_alta_Puesto.svg),
  [CU013](diagrama_de_secuencia/CU013_Dar_de_alta_Competencia.svg), [CU017](diagrama_de_secuencia/CU017_Dar_de_alta_Factor.svg),
  [CU020](diagrama_de_secuencia/CU020_Gestionar_Preguntas.svg), [CU021](diagrama_de_secuencia/CU021_Dar_de_alta_Pregunta.svg),
  [CU022](diagrama_de_secuencia/CU022_Modificar_Pregunta.svg), [CU023](diagrama_de_secuencia/CU023_Dar_de_baja_Pregunta.svg),
  [CU024](diagrama_de_secuencia/CU024_Gestionar_Opciones_de_Respuesta.svg),
  [CU025](diagrama_de_secuencia/CU025_Evaluar_Candidatos.svg), [CU026](diagrama_de_secuencia/CU026_Completar_Cuestionario.svg),
  [CU028](diagrama_de_secuencia/CU028_Emitir_Orden_de_Merito.svg), [CU029](diagrama_de_secuencia/CU029_Dar_de_alta_Opcion_de_Respuesta.svg)

### Requerimientos especiales de las pantallas

- Los datos literales se escriben siempre en mayúsculas (y el servidor los normaliza).
- Enter sobre un campo presiona el botón principal; Shift+Tab retrocede un campo.
- Los errores se listan todos juntos en un panel que no tapa campos ni botones, con alerta auditiva.
- Las altas terminan con "¿Desea cargar otro/a?" y los botones SI / NO.

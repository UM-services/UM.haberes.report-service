# Changelog

Todos los cambios notables en este proyecto serán documentados en este archivo.

El formato está basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.0.0/),
y este proyecto adhiere a [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.11.4] - 2026-12-27

### Changed
- Pipeline CI/CD y construcción de la imagen Docker: el `Dockerfile` pasa a ser una imagen
  runtime-only (`eclipse-temurin:25-jre-alpine`) que copia el JAR ya compilado desde
  `target/um.haberes.report-service.jar`; ya no compila con Maven dentro de Docker.
- Los workflows `maven.yml`, `deploy-develop.yml` y `deploy-staging.yml` ejecutan
  `mvn -B -Dsurefire.forkCount=2 verify`, publican el JAR como artefacto
  `haberes-report-jar` y el job `build-image` lo descarga antes de construir la imagen. En
  `maven.yml`, `build-image` ahora depende de `build-and-analyze`. Se agrega `.dockerignore`
  para acotar el contexto de build.
- `pom.xml` expone la propiedad `surefire.forkCount` (valor por defecto `1` en local; CI la
  sobrescribe a `2`) con `reuseForks=true` en `maven-surefire-plugin`.

### Tests
- Los tests de integración derivados de `AbstractReportIntegrationTest` usan una carpeta de
  salida propia por fork de Surefire (`target/test-output-it-<pid>`) registrada en `path.files`
  mediante `@DynamicPropertySource`, evitando carreras entre JVMs al paralelizar la suite.

No hay cambios en el contrato público del servicio ni en la salida de los reportes.

## [0.11.3] - 2026-12-16

### Fixed
- Comparación de Remuneraciones (y la pantalla **Comparación entre Meses Consecutivos**):
  vuelve a usar el criterio del legacy (`SheetService.comparaConsecutivos`), consultando
  `GET /liquidacion/periodo/{anho}/{mes}/0` en lugar de `GET /liquidacion/acreditado/{anho}/{mes}`.
  Así incluye liquidaciones generadas de períodos aún no acreditados (por ejemplo, el mes en curso);
  antes esos períodos devolvían todas las dependencias vacías. Se renombraron el puerto y el
  adaptador internos del slice a `LiquidacionPeriodoCatalogPort` / `FeignLiquidacionPeriodoCatalogAdapter`
  y se agregó un test de regresión que verifica que no se consulte el endpoint de acreditadas.

### Changed
- El workflow `Generate Documentation` actualiza `actions/upload-pages-artifact` de `v3` a `v5`.

## [0.11.2] - 2026-12-13

### Changed
- Actualización de Spring Boot a versión 4.2.0 y de Spring Cloud a versión 2026.0.0
  (esta última vía `spring-cloud.version`), con las dependencias gestionadas por el BOM
  del padre.
- Actualización de OpenPDF a versión 4.0.0 (render de PDF), SpringDoc OpenAPI a versión
  3.3.0, ZXing (`core` y `javase`) a versión 3.5.4 y `jacoco-maven-plugin` a versión 0.8.16.
- Se dejan de fijar versiones que ya administra Spring Boot: se elimina la propiedad
  `lombok.version` (el `pom` sigue usando `${lombok.version}` heredado del padre), la
  versión explícita de `maven-compiler-plugin` y las entradas de `dependencyManagement`
  de `commons-lang3` y `commons-fileupload`, que no tenían dependencias declaradas ni usos
  en el código.
- Sin cambios en el contrato público del servicio: no se modifican endpoints, DTOs,
  propiedades de configuración ni la salida de los reportes.

### Tests
- Los tests que usaban el `ObjectMapper` de Jackson 2 (`com.fasterxml.jackson.databind`) pasan
  al de Jackson 3 (`tools.jackson.databind`), el que ya usa el servicio desde Spring Boot 4.1:
  `JsonNode.asText()` pasa a `asString()` y los `ObjectMapper`/`JsonMapper` de test se construyen
  con `JsonMapper.builder()` y `findAndAddModules()`.
- Los mappers de test deshabilitan `DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES` para
  seguir aceptando fixtures con primitivos nulos (el mismo comportamiento de Jackson 3 que
  documenta el fix 0.10.2), y los fixtures de `cargoTipo` usan la propiedad `aCargo` tal como la
  expone Jackson 3.

### Documentation
- `README.md`: se actualizan los badges y el stack tecnológico a Spring Boot 4.2.0,
  Spring Cloud 2026.0.0, SpringDoc OpenAPI 3.3.0, OpenPDF 4.0.0 y ZXing 3.5.4.

## [0.11.1] - 2026-12-08

### Removed
- Se elimina el método Feign `ItemClient.onlyETEC(...)` y el campo `incluidoEtec` de
  `CodigoDto`: restos de la lógica ETEC que ya no tenían ninguna referencia en el código
  principal, los tests ni los fixtures. No cambia el comportamiento de ningún reporte ni el
  contrato público del servicio.

## [0.11.0] - 2026-12-08

### Added
- Nuevo slice `recibo`: imprime en PDF el recibo de haberes a partir del snapshot inmutable que
  devuelve `haberes-core` (`GET /recibo/{reciboId}`). El documento arma cuatro secciones —
  identificación del trabajador y del período, contribuciones y costo del empleador con gráfico
  de torta por rubro, remunerativos/no remunerativos/deducciones y sueldo neto en números y
  letras— y cierra con el hash SHA-256 del contenido, el código de verificación y un QR que
  apunta a `app.recibo.verificacion-url` (`APP_RECIBO_VERIFICACION_URL`, por defecto
  `https://haberes.um.edu.ar/verificar-recibo`). El gráfico y el QR se generan como PNG en
  memoria (`PieChart`, `QrCode`) con la nueva dependencia ZXing 3.5.3 (`core` y `javase`).
- Endpoints del recibo: `GET /api/haberes/report/ui/recibo/pdf/{reciboId}` (PDF inline),
  `GET /api/haberes/report/ui/recibo/zip/{jobId}` (ZIP con un PDF por recibo del lote, nombres
  `recibo-<numero>-<reciboId>.pdf`) y `GET /api/haberes/report/publico/recibo/pdf/{codigo}`.
  La ruta pública queda fuera de `/ui/**`, así que `ApiKeyFilter` no la intercepta y el código
  de verificación funciona como token de capacidad; el servicio registra el evento `PORTAL` en
  `haberes-core` con la IP del trabajador y no bloquea la descarga si ese registro falla.
- `ReciboClient` (Feign) consume `/recibo/{reciboId}`, `/recibo/lote/{jobId}/recibos`,
  `/recibo/publico/{codigo}/recibo` y `/recibo/publico/{codigo}/evento`; se habilita su paquete
  en `@EnableFeignClients`.
- `ReciboPdfRendererImplTest` verifica que el PDF se genera en una página con las cuatro
  secciones y sus totales. La matriz de formatos (`UiFormatMatrixTest`) y los contratos
  `endpoints.txt`/`coverage.txt` incorporan el reporte `recibo` con `pdf` y `zip`, y la ruta
  pública.

### Changed
- README: se documentan el slice `recibo`, el namespace `/ui/recibo` y la ruta pública, la
  variable `APP_RECIBO_VERIFICACION_URL` y la dependencia ZXing; el conteo de endpoints `/ui/**`
  pasa a 67 y el de endpoints internos de `haberes-core` a 10.

## [0.10.4] - 2026-12-03

### Fixed
- El reporte «Cargos con Clase por Facultad» toma la descripción, el período y las horas de la
  vigencia propia de cada detalle (`cargoClasePeriodo` anidado que devuelve
  `/cargoclasedetalle/facultad/{facultadId}/{anho}/{mes}`), en lugar de un mapa indexado por
  `cargoClaseId` que repetía en todas las filas la primera vigencia del cargo (por ejemplo,
  «Odontología» en todos los cargos de la Facultad de Ciencias de la Salud). El detalle ahora
  transporta su `CargoClasePeriodoVigencia`, por lo que el caso de uso no vuelve a unir dos
  colecciones. Se eliminan `CargoClasePeriodoCatalogPort`, su adapter Feign y
  `CargoClasePeriodoClient` (también del plan de refactor); el reporte hace una sola consulta
  de detalles por facultad/período.
- `BuildCargosClasePeriodoContentUseCaseTest` incorpora un caso de regresión con dos legajos que
  comparten `cargoClaseId` pero tienen distinta vigencia, verificando descripción, desde, hasta y
  horas de cada fila. Los fixtures `cargosclaseperiodo/normal` y `vacio` reflejan el detalle con
  su período anidado. Suite completa: 250 tests verdes.

## [0.10.3] - 2026-11-25

### Fixed
- Las llamadas Feign a haberes-core propagan el token de servicio: el nuevo
  `FeignServiceTokenConfig` agrega `Authorization: Bearer <token>` a cada request que no traiga
  su propio header, tomando el valor de `HABERES_SERVICE_TOKEN` (el mismo que core declara en
  `HABERES_SERVICE_TOKENS` como `report:<token>`). Cubre el caso en que core corre con
  `app.seguridad.token-required=true`. Si la variable no está definida, el interceptor no
  modifica las requests y el comportamiento previo se mantiene.

## [0.10.2] - 2026-11-24

### Fixed
- La impresión del bono individual y por dependencia vuelve a generar el PDF: `PersonaDto` ya
  no declara `directivoEtec`, atributo que haberes-core no envía en
  `/antiguedad/unique`. Con Jackson 3 (Spring Boot 4.1) un primitivo faltante abortaba la
  deserialización (`Cannot map null into type byte`) y el endpoint respondía `502`. Se elimina
  también de `PersonaResumen`, `PersonaMapper`, los fixtures de bono y el plan de refactor.
  Nuevo `PersonaDtoTest` fija la deserialización del payload real de core (sin
  `directivoEtec`, con `created`/`updated` y `apellidoNombre`) usando el mapper por defecto de
  Jackson 3 (basado en `PersonaDto.java`, `PersonaResumen.java`, `PersonaMapper.java`,
  `fixtures/bono/*.json` y `PersonaDtoTest.java`).

## [0.10.1] - 2026-11-23

### Changed
- La tabla de cursos del recibo de bono imprime la columna «Hr» y las horas semanales sólo en
  los cursos de la Escuela Técnica (facultad 15). Si ninguno de los cursos del recibo es ETEC,
  la tabla se arma con seis columnas y sin «Hr». El detalle de cargos (`DetalleCargosContent`)
  mantiene las horas de todas las facultades. `BonoFuente.CursoCargo` y `BonoLoteDto.CursoCargo`
  incorporan `facultadId`, que `FeignBonoDataAdapter` toma del curso del core.

### Added
- `BonoContentAssemblerTest` cubre la regla de facultad 15, el caso de otra facultad, el curso
  sin `facultadId` y el detalle de cargos. Se agrega el fixture `fixtures/bono/etec.json` con un
  recibo que mezcla un curso ETEC y uno de otra facultad, junto con su golden
  `golden/bono/ui-generatePdf-etec.txt`.

### Fixed
- Los goldens `generatePdf`, `generatePdf-letra-nueva`, `ui-generatePdf` y `dependencia` de bono
  dejan de mostrar la columna «Hr» para cursos de facultades distintas de 15; las diferencias
  aprobadas se documentan en `src/test/resources/golden/expected-fixes.yml`.

## [0.10.0] - 2026-11-17

### Added
- Nuevo slice `reports/excluidos` con el listado de legajos excluidos de la acreditación del período
  (legacy `rptExcluidos`): `GET /api/haberes/report/ui/excluidos/data|pdf|xlsx/{anho}/{mes}`.
  Ordena por legajo, agrega el apellido y nombre de la persona y el importe del código 99 con
  formato es-AR, e incluye observaciones y fecha de alta. El PDF es provisorio porque el diseño del
  `.rpt` original no está en el repositorio. Se agrega `ExcluidoClient` (Feign) y sus DTO/mapper.
- `EndpointContractManifestTest`, `EndpointCoverageTest` y `UiFormatMatrixTest` incorporan los
  endpoints de excluidos; `ExcluidosUiTest` cubre data, período vacío, PDF y XLSX con goldens
  nuevos (`golden/excluidos/**`).

### Changed
- El recibo de bono deja de desglosar el concepto 29 (DOCENTE ETEC) en cuatro líneas calculadas
  con `hora_referencia_etec`: ahora imprime la línea real del concepto con su importe y el
  «Básico» muestra sólo el ítem 1. El total del recibo no cambia. Se elimina
  `horaReferenciaEtec` de `ControlDto`, `BonoLoteDto.Control` y `BonoFuente.Control`, y
  `directivoEtec` de `BonoLoteDto.Persona`/`BonoFuente.Persona`; también se quita
  `porcentajeAntiguedadEtec` del legajo y la llamada a
  `liquidacionEtecClient.calcularPorcentajeAntiguedad`.
### Fixed
- `BonosDependenciaUiTest` y el fixture `fixtures/bono/normal.json` se ajustan al contrato sin
  `horaReferenciaEtec`; suite completa en 236 tests verdes.

## [0.9.1] - 2026-11-12

### Added
- `ControlDto` incorpora el campo `valorPuntoEtec` con valor por defecto `BigDecimal.ZERO`, para
  reflejar el atributo homónimo que expone el control de haberes-core
  (`shared/infrastructure/client/haberes/core/dto/ControlDto.java`). Ningún reporte consume
  todavía el valor, por lo que no cambia el comportamiento de los PDF/XLSX generados.

## [0.9.0] - 2026-11-08

### Added
- **Bonos por Dependencia con generación asincrónica.** El PDF consolidado ya no se arma dentro
  de la request: `POST /ui/bonoDependencia/pdf/{anho}/{mes}/{dependenciaId}/{salida}` encola el
  trabajo y devuelve un `jobId`; `GET /ui/bonoDependencia/pdf/job/{jobId}` informa estado y
  avance (`procesados`/`total`, fallidos por legajo) y `GET /ui/bonoDependencia/pdf/job/{jobId}/file`
  entrega el PDF terminado. La descarga directa por `GET /ui/bonoDependencia/pdf/...` se mantiene
  para los consumidores existentes. Los temporales de cada job se borran al terminar, los jobs
  vencen a los 30 minutos y dos corridas simultáneas no comparten archivos
  (`reports/bono/infrastructure/job/**`, `GenerateBonosDependenciaLoteUseCaseImpl`).

### Changed
- El lote se lee del core con una sola llamada (`POST /bono/dependencia/.../lote`), que devuelve
  los catálogos una vez y trae todos los legajos juntos: para Ingeniería Sede Mendoza (230
  legajos) la lectura pasa de minutos a ~15 s y el PDF completo a ~30 s, con tolerancia a legajos
  fallidos en lugar de abortar todo el lote.

## [0.8.1] - 2026-10-29

### Fixed
- Se elimina una línea sobrante con un `_|` residual del banner ASCII de arranque
  (`src/main/resources/banner.txt`), que además queda con salto de línea final, para que el
  banner del servicio se imprima sin caracteres sueltos.

## [0.8.0] - 2026-10-25

### Added
- **F4 — especiales del menú Consultas.**
  - `bonosDependencia` (C1): grilla de legajos de una dependencia (`FormularioImprimirClient`,
    una sola llamada a `formularioImprimir`), PDF consolidado de los recibos y envío unitario
    para el masivo. Endpoints `GET /ui/bonoDependencia/{data|pdf}/{anho}/{mes}/{dependenciaId}/{salida}`
    y `GET /ui/bonoDependencia/sendBono/{legajoId}/{anho}/{mes}`. Las rutas `/ui/` no auditan ni
    reciben IP: la preparación de actividad y la auditoría las resuelve el core en
    `POST /bono/dependencia/.../print-prepare`.
  - `historicoCargos` (C18): `BuildHistoricoAsignacionCargosContentUseCase` y
    `GET /ui/historicoCargos/{data|pdf}/{categoriaId}`. `data` devuelve el aviso de que el
    reporte no tiene cuerpo implementado; no hay XLSX. Se dejaron de consultar los cuatro
    catálogos que el reporte pedía y no usaba (el PDF es idéntico).
- **Namespace del bono individual unificado**: `/api/haberes/report/bono/ui/{generatePdf,sendBono}`
  pasó a `/api/haberes/report/ui/bono/...` (`BonoUiController`), de modo que queda detrás de
  `ApiKeyFilter`. Las rutas legacy con `{ipAddress}` siguen en `BonoController` sin cambios para
  `bonos.vb6`.
- Namespace nuevo para el frontend bajo `/api/haberes/report/ui/{reporte}/{data|pdf|xlsx}/...`,
  con parámetros por path. Las rutas legacy que consume `bonos.vb6` quedan intactas.
- `totalesGenerales`: `BuildTotalesGeneralesContentUseCase` (contenido compartido), DTO
  `TotalesGeneralesResponse` + mapper, export XLSX (`TotalesGeneralesXlsxRendererImpl`) y los
  endpoints `/ui/totalesGenerales/data|pdf|xlsx/{anho}/{mes}`. La tabla, el PDF y el XLSX salen
  del mismo contenido.
- `totalesCodigo`, `comparacionCodigos` y `comparacionRemuneraciones`: mismo patrón (builder +
  `Response` + mapper + renderer XLSX) y endpoints `/ui/*/{data,pdf,xlsx}/...`. En comparación de
  remuneraciones los parámetros incluyen el período anterior.
- `designacionesdocente`, `cursodocente`, `fusiondocente`, `docentessede` y
  `cargosclaseperiodo`: mismo patrón (contenido compartido + `Response` + mapper + XLSX) y
  endpoints `/ui/*/{data,pdf,xlsx}/...`.
- Eficiencia con core: `cursodocente` y `fusiondocente` consultan el período completo en lugar de
  legajo por legajo (nuevo `GET /cursofusion/periodo/{anho}/{mes}` en core);
  `cargosclaseperiodo` usa `cargoclaseperiodo/facultad/{id}` y `cargoclasedetalle/facultad/...` en
  lugar de iterar por legajo, y memoiza la definición por cargoClaseId.
- Caché Caffeine de catálogos casi estáticos (facultades, geográficas, dependencias, categorías,
  clases, cargos, cursos y códigos) con TTL 30 min, desactivada en los tests
  (`spring.cache.type=none`).
- `infrastructure/render/xlsx/XlsxCells`: helpers compartidos para escribir celdas con estilo en
  los XLSX nuevos.
- Planillas de F3 (un contenido por reporte, con `data` + PDF + XLSX): `liquidables`,
  `cantidadcargos`, `detallecodigo`, `cargosperiodo`, `basicosperiodo`, `librosueldos` y
  `cursoscontratado` (7 slices nuevos), más la slice `sheet` extendida para `cursosPeriodo`
  (contenido extraído a `BuildSheetCursosContentUseCase`, PDF nuevo y `SheetCursosUiController`;
  el XLSX y la ruta legacy `/sheet/generatecursos` quedan iguales).
  - `liquidables`: sin filtro de período (sale del flag vigente) y `Sin datos.` como leyenda;
    `/ui/liquidables/{data,pdf,xlsx}`.
  - `cantidadcargos`: vista `vw_legajo_curso_cantidad` + bruto del código 96;
    `/ui/cantidadCargos/{data,pdf,xlsx}/{anho}/{mes}`.
  - `detallecodigo`: importe liquidado y acumulado de novedades del código, con el código en el
    título; `/ui/detalleCodigo/{data,pdf,xlsx}/{codigoId}/{anho}/{mes}`.
  - `cargosperiodo`: cargos activos del período (sólo lectura, **no** replica el borrado de
    cargos no liquidados del sistema previo); `/ui/cargosPeriodo/...`.
  - `cursosperiodo`: `/ui/cursosPeriodo/{data,pdf,xlsx}/{anho}/{mes}`.
  - `librosueldos`: tabla, PDF propio y XLSX (sin el PDF legal del Crystal, no migrado) más
    `POST /ui/libroSueldos/lsd/{anho}/{mes}` que devuelve el ZIP del Libro de Sueldos Digital de
    haberes-core para los legajos visibles.
  - `basicosperiodo`: mezcla cargos, cargos con clase y adicionales del período;
    `/ui/basicosPeriodo/...`.
  - `cursoscontratado`: cursos de contratados del período (una consulta a tesoreria-core en lugar
    del N+1 por contratado); `/ui/cursosContratado/...`.
- `shared/domain/model/Importes`: formato único de importes de las planillas (dos decimales
  fijos) y `ReportFile.Format.ZIP` para el archivo del LSD.
- Puertos y adaptadores nuevos del kernel: `ItemCatalogPort`, `NovedadAcumuladoCatalogPort`,
  `LegajoCursoCantidadCatalogPort`, `CargoClaseDetalleCatalogPort`,
  `LiquidacionAdicionalCatalogPort`, `ContratadoPersonaCatalogPort`,
  `CursoCargoContratadoCatalogPort` y `LibroSueldosZipPort`, más las consultas por período de
  `CargoLiquidacionCatalogPort` y `LiquidacionCatalogPort`.

### Fixed
- Los errores de negocio de los reportes se devuelven como **400** con `ProblemDetail` en lugar
  de 500 genérico (`ReportBusinessException` + `ReportExceptionHandler`), de modo que el frontend
  muestre el mensaje real (p. ej. «No hay liquidaciones para la dependencia…»). Además, un 404
  del servicio de origen (facultad/sede inexistente) se traduce a **404** y el resto de las
  fallas de Feign a **502**, en vez de 500 sin detalle.

### Security
- `ApiKeyFilter`: la API key que inyecta el gateway se exige **sólo** en
  `/api/haberes/report/ui/**`; actuator, springdoc y todo el namespace legacy quedan fuera del
  filtro (mismo esquema que `compras-service`, sin romper la funcionalidad previa).
- `app.api-key` en `bootstrap.yml` (`APP_API_KEY`, default `default-secret-key`).

### Tests
- `TotalesGeneralesUiTest` (JSON + PDF + XLSX con goldens nuevos `*-xlsx.txt`),
  `ApiKeyFilterTest` (401 en `/ui/**`, 200 con clave y 200 sin clave en ruta legacy) y
  `BuildTotalesGeneralesContentUseCaseTest`.
- `TotalesCodigoUiTest`, `ComparacionCodigosUiTest` y `ComparacionRemuneracionesUiTest` con
  goldens XLSX por reporte; `BuildComparacionRemuneracionesContentUseCaseTest` (el caso de uso de
  PDF ahora sólo renderiza).
- `DesignacionesDocenteUiTest`, `DocentesSedeUiTest`, `CursoDocenteUiTest`, `FusionDocenteUiTest`
  y `CargosClasePeriodoUiTest` con goldens XLSX; `BuildCargosClasePeriodoContentUseCaseTest` y el
  caso de uso de PDF reducido a render.
- `HexagonalRulesTest`: la regla "una slice no importa controller/DTO de otra" ahora compara
  slices; antes también marcaba los DTOs propios como violación.
- Planillas de F3: `LiquidablesUiTest`, `CantidadCargosUiTest`, `DetalleCodigoUiTest`,
  `CargosPeriodoUiTest`, `SheetCursosUiTest`, `LibroSueldosUiTest` (incluye el ZIP del LSD por
  `POST`), `BasicosPeriodoUiTest` y `CursosContratadoUiTest`, con goldens nuevos
  (`normal.txt`, `normal-xlsx.txt` y los escenarios vacíos). El XLSX de `sheet` conserva su
  golden (`sheet/normal.txt`) y el PDF nuevo usa `cursosperiodo/normal.txt`. Además, los 24
  endpoints nuevos quedaron en `endpoints.txt` y `coverage.txt`.
- F4: `BonosDependenciaUiTest` (grilla, PDF consolidado sin auditar y envío sin auditar) e
  `HistoricoAsignacionCargosUiTest` (aviso + PDF reutilizando el golden legacy).
  `BonoReportTest` actualizado a las rutas `/ui/bono/*` con API key. Los stubs del fixture
  `bono` se movieron a `support/BonoStubs` para compartirlos entre las dos suites.
- F5: `ApiKeyFilterTest` suma un caso parametrizado por endpoint (recorre `endpoints.txt` y exige
  401 sin clave en **todas** las rutas `/ui/**`, incluida la única `POST`) y `UiFormatMatrixTest`
  congela la matriz de formatos por reporte con sus excepciones (C1 y C18 sin XLSX, LSD por POST).
  Los errores de negocio se verifican con 400/404 en `BonosDependenciaUiTest` y `DocentesSedeUiTest`.

### Documentation
- `README.md` documenta el namespace `/ui/**` (los tres formatos salen del mismo `Content`), la
  matriz de formatos congelada por `UiFormatMatrixTest` y el inventario de endpoints y
  consumidores, incluida la deuda de retiro de las rutas legacy.
- `docs/diagrams/arquitectura-general.mmd` incorpora el gateway que inyecta `X-API-Key` y
  `docs/diagrams/flujo-reportes.mmd` refleja los formatos `data`/PDF/XLSX del namespace nuevo.

## [0.7.0] - 2026-10-24

### Changed
- Refactor hexagonal completo del servicio: los 17 reportes viven en
  `um.haberes.report.reports.<reporte>` con `domain/application/infrastructure`, sin
  servicios ni controladores legacy. El detalle está en `REFACTOR_HEXAGONAL_PLAN.md` y
  `REFACTOR_HEXAGONAL_NOTES.md`.
- `shared/` concentra los modelos de referencia, puertos de catálogos y clientes Feign; los
  componentes comunes de PDF quedaron en `infrastructure/render/pdf`.
- `NumerosEnLetras` reemplaza a `Tool.number_2_text` e incorpora cero, negativos y miles de
  millones (C6).
- Se eliminaron `Tool`, `Jsonifier`, `Jsonifyable` y los paquetes legacy de nivel superior
  (`service`, `controller`, `model`, `client` y `util`).

### Fixed
- Se corrigieron C1–C17 y C19–C20 del inventario aprobado (C18 queda documentado sin cambio):
  cierre de documentos y PDF válido sin datos, null-safety, `toMap` con merge, orden
  determinista de sedes, concurrencia en `docentessede`, nombres de archivo internos,
  auditoría condicionada, cabecera duplicada del bono, formato/estado del anotador y
  propagación de errores en `comparacionremuneraciones`.
- Cada diferencia contra el baseline legacy está declarada en
  `src/test/resources/golden/expected-fixes.yml`.

### Tests
- Suite de caracterización de los 26 endpoints (contract tests + goldens PDF/XLSX).
- `HexagonalRulesTest` valida reglas de arquitectura escaneando las fuentes.
- `NumerosEnLetrasTest` congela la tabla de conversión de importes a letras.
- Nueva dependencia de test `spring-boot-starter-webmvc-test` (las anotaciones web de
  MockMvc viven en un módulo propio en Spring Boot 4).

### Documentation
- `README.md` incorpora la sección de arquitectura hexagonal con vertical slicing y el
  inventario de los 17 slices.
- `docs/diagrams/arquitectura-general.mmd` y `docs/diagrams/flujo-reportes.mmd` se
  reescribieron para describir las capas `domain`, `application` e `infrastructure`, los
  puertos y el flujo caso de uso → adaptador → render, en lugar del controlador-servicio
  monolítico anterior.
- Se agregan `REFACTOR_HEXAGONAL_PLAN.md` y `REFACTOR_HEXAGONAL_NOTES.md` con el plan, las
  decisiones y el mapa bug→corrección.

## [0.6.2] - 2026-10-23

### Changed
- Actualización de Spring Boot a versión 4.1.2
- Actualización de Spring Cloud a versión 2025.1.4
- Actualización de Lombok a versión 1.18.48
- Actualización de Apache POI (`poi` y `poi-ooxml`) a versión 6.0.0
- Actualización de SpringDoc OpenAPI a versión 3.1.1
- Actualización de `commons-lang3` a versión 3.21.0
- Actualización de los plugins `maven-compiler-plugin` (3.16.0) y `jacoco-maven-plugin` (0.8.15)
- El discovery de Consul resuelve únicamente instancias con sus checks en `passing` (`query-passing: true`), evitando que Feign/LoadBalancer enruten hacia instancias críticas
- Se exponen explícitamente los grupos de probes de Spring Boot (`management.endpoint.health.probes.enabled`) y el endpoint `health` (`management.endpoints.web.exposure.include`), con `show-details: never`, para que Consul consulte `/actuator/health/readiness`

### Tests
- Nuevo `ConsulReadinessConfigTest`, que congela el contrato de readiness declarado en `bootstrap.yml` (`health-check-path`, `health-check-critical-timeout`, `query-passing`, exposición de probes y `show-details`)

## [0.6.1] - 2026-10-21

### Changed
- El chequeo de salud que registra el servicio en Consul ahora consulta `/actuator/health/readiness` (`health-check-path`), el grupo de probes de disponibilidad de Spring Boot, que sólo refleja el estado de readiness de la aplicación y no el de dependencias externas
- Consul poda la instancia del catálogo si el chequeo permanece crítico durante `5m` (`health-check-critical-timeout`)

### Documentation
- El generador de documentación (`.github/workflows/generate-docs.yml`) escapa el contenido de los diagramas Mermaid antes de insertarlo con `innerHTML`, evitando que anotaciones con `<<`/`>>` corrompan el render publicado en GitHub Pages

## [0.6.0] - 2026-10-18

### Added
- Nuevo entorno de despliegue `staging-new` para el servicio de reportes de haberes

### Changed
- El job `deploy` de `deploy-staging.yml` ahora usa una matriz de GitHub Actions (`fail-fast: false`) sobre los entornos `[staging, staging-new]`; cada ejecución usa el runner y el GitHub Environment del entorno correspondiente (`runs-on: [self-hosted, linux, "<entorno>"]`, `environment.name: ${{ matrix.environment }}`)
- El nombre del job de despliegue de staging se parametriza por entorno: `Deploy staging service (<entorno>)`

### Documentation
- Corregido en `README.md` el comando de construcción local de Docker, que referenciaba un `Dockerfile.local` inexistente en el repositorio

## [0.5.0] - 2026-09-20

### Added
- Nuevos endpoints exclusivos del frontend en `BonoController`: `GET /ui/generatePdf/{legajoId}/{anho}/{mes}` y `GET /ui/sendBono/{legajoId}/{anho}/{mes}`, que generan/envían el bono sin registrar auditoría (la IP real la resuelve el core server-side); el contrato legacy VB6 con `{ipAddress}` en el path se mantiene intacto
- Nuevos workflows de GitHub Actions `deploy-develop.yml` y `deploy-staging.yml` para verificación, build y publicación por rama

### Changed
- Migración completa de Kotlin a Java: los DTOs de `um.haberes.report.kotlin.dto.*` (haberes y tesoreria) se reescribieron como clases Java + Lombok bajo `um.haberes.report.model.*`, sin cambios en el contrato JSON expuesto
- Eliminadas la dependencia Kotlin, `jackson-module-kotlin` y el `kotlin-maven-plugin` del build Maven
- Actualización de Spring Boot a versión 4.1.1
- Actualización de Spring Cloud a versión 2025.1.3
- Actualización de SpringDoc OpenAPI a versión 3.1.0
- Constructores explícitos de `AnotadorController` y `CargosClaseController` reemplazados por `@RequiredArgsConstructor` de Lombok
- `e.printStackTrace()` en `BonoService` reemplazado por logging con `log.error`
- Actualización del banner de arranque (`banner.txt`)

### Fixed
- `sendBono` ahora valida que el nombre del PDF generado no sea nulo o vacío antes de enviar el correo, evitando errores al procesar el adjunto

## [0.4.0] - 2026-07-10

### Added
- Nueva interfaz `Jsonifyable` con método `jsonify()` para serialización JSON simplificada de DTOs
- Implementación de `Jsonifyable` en DTOs `FacultadDto` y `GeograficaDto`

### Changed
- Simplificado logging de DTOs en `DocentesSedeService` usando `jsonify()` en lugar de `JsonMapper` directo

### Fixed
- Corrección de potencial `NullPointerException` al acceder a `designacionTipo.getNombre()` en `DocentesSedeService`

## [0.3.0] - 2026-06-20

### Changed
- Actualización de Spring Boot a versión 4.1.0
- Actualización de Kotlin a versión 2.4.0
- Actualización de Spring Cloud a versión 2025.1.3
- Actualización de OpenPDF a versión 3.0.5
- Actualización de SpringDoc OpenAPI a versión 3.0.3
- Cambio de formato de fecha ISO 8601 en DTOs: `Z` → `XX` para compatibilidad con Java 25

### Added
- Nueva dependencia Commons FileUpload para gestión de archivos

### Infrastructure
- Actualización de GitHub Actions a versiones más recientes
- Actualización de JDK a 25 en workflow de documentación

### Documentation
- Corrección de nombre de proyecto en pipeline de documentación
- Adición de diagramas Mermaid faltantes (arquitectura, flujo, ERD, despliegue)

## [0.2.0] - 2026-02-02

### Changed
- Actualización de Spring Boot a versión 4.0.2
- Actualización de Java a versión 25
- Actualización de Kotlin a versión 2.3.0
- Actualización de Spring Cloud a versión 2025.1.0
- Actualización de Apache POI a versión 5.5.1
- Actualización de SpringDoc OpenAPI a versión 3.0.1
- Actualización de Commons Lang3 a versión 3.20.0
- Actualización de JDK en GitHub Actions workflow a 25
- Actualización de Dockerfile para usar JDK 25

## [0.1.0] - 2025-10-09

### Added
- Nuevo controlador y servicio para docente designación
- Nuevo controlador y servicio para cargos de clase
- Nuevo controlador y servicio para cursos por docente
- Clase utilitaria Jsonifier para serialización JSON mejorada
- Migración de registro de servicios de Eureka a Consul

### Changed
- Actualización de Spring Boot a versión 3.5.6
- Actualización de Kotlin a versión 2.2.20
- Actualización de OpenPDF a versión 3.0.0
- Actualización de SpringDoc OpenAPI a versión 2.8.10
- Migración de biblioteca PDF de lowagie a openpdf
- Refactorización de controladores y servicios para usar @RequiredArgsConstructor de Lombok
- Mejora en el logging de errores y depuración
- Cambio de firma en bonos de sueldo

### Fixed
- Corrección en manejo de excepciones en generación de PDFs

## [0.0.1-SNAPSHOT] - 2024-03-XX

### Added
- Configuración inicial del proyecto
- Estructura básica del servicio
- Integración con el sistema de microservicios UM

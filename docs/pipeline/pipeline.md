# Pipeline CI/CD — Jenkins

[← Volver al README](../../README.md)

Documento basado en el [`Jenkinsfile`](../../Jenkinsfile) integrado en `development` (PR #82). El diagrama general está en la [sección 10 del README](../../README.md#10-pipeline-cicd).

## 1. Configuración general

| Elemento | Valor |
|---|---|
| Tipo | pipeline declarativo versionado en el repositorio |
| Nodo | `agent any` (Windows: comandos `bat` y PowerShell) |
| JDK | herramienta `JDK21` |
| Disparador | `pollSCM('H/5 * * * *')`: revisa GitHub cada 5 minutos; también ejecución manual |
| Opciones | `skipDefaultCheckout(true)`, `disableConcurrentBuilds()`, `timestamps()` |
| Secretos | contraseña de PostgreSQL y secreto JWT del despliegue en **Jenkins Credentials** |

## 2. Etapas

| # | Etapa | Implementación | Condición de fallo |
|---|---|---|---|
| 1 | Código fuente | `checkout scm` | — |
| 2 | Construcción automática | `mvnw.cmd clean compile` en `backend/` | error de compilación |
| 3 | Pruebas unitarias y cobertura | `mvnw.cmd verify`: JUnit 5 + Mockito + JaCoCo | alguna prueba falla |
| 4 | Análisis estático y Quality Gate SonarQube | scanner Maven con versión fijada, `withSonarQubeEnv` y espera del Quality Gate | Quality Gate distinto de *Passed* |
| 5 | Construcción de imágenes Docker | `docker compose -p eshop-ci build` | error de build |
| 6 | Entorno de pruebas Docker | `docker compose -p eshop-ci up -d --no-build` (frontend, backend y PostgreSQL) | contenedores no inician |
| 7 | Verificación de disponibilidad | peticiones HTTP a `http://localhost:8080/api/product` y `http://localhost/api/product` con reintentos | la API no responde |
| 8 | Pruebas API Newman | `npm ci` + colección Postman en `api-tests/` | alguna verificación falla |
| 9 | Pruebas funcionales Selenium | `functional-tests/` con Chrome headless | alguna prueba falla |
| 10 | Pruebas de rendimiento JMeter | `performance-tests/carrito-escritura.jmx` en modo no gráfico; genera JTL, log y dashboard HTML | alguna muestra falla |
| 11 | Pruebas de seguridad OWASP ZAP | `security-tests/`: análisis de API y frontend con ZAP en Docker | ver política |
| 12 | Publicación de artefactos | `archiveArtifacts` del JAR | — |
| 13 | Despliegue final Docker | `docker-compose.release.yml` (proyecto `eshop-release`) con las imágenes ya probadas; aprobación manual si ZAP devolvió advertencias | validaciones previas no aprobadas |
| 14 | Verificación del despliegue final | HTTP a http://localhost:8082 y http://localhost:8083/api, y a la API a través de Nginx | el entorno no responde |

### Post-acciones

- `always`: publica resultados JUnit del backend y de Selenium; archiva JaCoCo, reportes de Selenium y de JMeter.
- `unstable`: aviso de advertencias pendientes.
- `cleanup`: `docker compose -p eshop-ci down --remove-orphans`, que elimina **solo** el entorno temporal. El entorno `eshop-release` sigue funcionando.

## 3. Política de seguridad

| Código ZAP | Significado | Resultado en Jenkins |
|---|---|---|
| 0 | sin alertas relevantes | continúa y despliega automáticamente |
| 1 | alertas bloqueantes | `error`: no se despliega |
| 2 | advertencias pendientes | `unstable` (amarillo); el despliegue requiere aprobación manual (`input`) |
| 3 | error de ejecución | `error`: no se despliega |

En la ejecución validada ZAP devolvió código 2 (0 altas, 2 medias, 2 bajas, 5 informativas). Por eso el build termina **UNSTABLE**: no indica fallas en las pruebas ni en el despliegue, sino advertencias de seguridad documentadas y visibles.

## 4. Entornos Docker

| | `eshop-ci` | `eshop-release` |
|---|---|---|
| Uso | pruebas de las etapas 6 a 11 | entorno definitivo |
| Puertos | frontend 80, backend 8080 | frontend 8082, backend 8083 |
| Volumen | `eshop-ci_db-data` | `eshop-release_db-data` |
| Esquema | `ddl-auto: create` | `ddl-auto: update` + `deployment/initialize-release.sql` (datos de ejemplo una sola vez) |
| Ciclo de vida | se borra en el `cleanup` | permanece y conserva los datos |

Validaciones manuales del despliegue: registro de usuario nuevo, productos en el carrito, persistencia tras otra ejecución de Jenkins y tras reiniciar el contenedor backend, y disponibilidad después del `cleanup`.

## 5. Relación con la rúbrica

| Criterio | Etapas |
|---|---|
| Pipeline disparado por eventos | Poll SCM + etapas 1–14 |
| Construcción automática | 2, 3, 12 |
| Análisis estático | 4 |
| Pruebas unitarias con mocking | 3 |
| Pruebas funcionales | 9 |
| Pruebas de API | 8 |
| Pruebas de rendimiento | 10 |
| Pruebas de seguridad | 11 |
| Despliegue automático con Docker | 5, 6, 13, 14 |

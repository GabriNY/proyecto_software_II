# Evidencias del proyecto final

[← Volver al README](../../README.md)

Las evidencias se organizan según los criterios de la rúbrica. Los reportes que ya existen en el repositorio **se enlazan, no se duplican**. Las capturas nuevas se guardan en esta carpeta con el nombre `NN-descripcion.png`.

> Las capturas no deben mostrar contraseñas, secretos JWT ni credenciales de Jenkins.

## 1. Repositorio y gestión de cambios

| Evidencia | Ubicación |
|---|---|
| Ramas `main`, `development`, `feature/*`, `fix/*`, `refactor/*` | `01-ramas.png` ⏳ |
| Historial de merges y Pull Requests | `02-pull-requests.png` ⏳ |
| Tablero GitHub Projects con sus 5 columnas | `03-github-project.png` ⏳ |
| Issue con etiqueta, responsable, checklist y PR vinculado | `04-issue-trazabilidad.png` ⏳ |
| Release `v1.0.0` | `05-release.png` ⏳ |

## 2. Pipeline CI/CD

| Evidencia | Ubicación |
|---|---|
| Vista de las 14 etapas en Jenkins | `10-jenkins-etapas.png` ⏳ |
| Historial de builds y tendencia de pruebas (377 aprobadas) | `11-jenkins-tendencia.png` ⏳ |
| Ejecución disparada por Poll SCM | `12-jenkins-pollscm.png` ⏳ |
| Aprobación manual del despliegue ante advertencias | `13-jenkins-aprobacion.png` ⏳ |
| Artefactos publicados (JAR y reportes) | `14-jenkins-artefactos.png` ⏳ |

## 3. Calidad y pruebas

| Criterio | Evidencia | Ubicación |
|---|---|---|
| Análisis estático | Quality Gate *Passed* en SonarQube (análisis actual) | `20-sonarqube.png` ⏳ |
| Pruebas unitarias | 127 pruebas en el reporte JUnit de Jenkins | `21-junit.png` ⏳ |
| Cobertura | reporte JaCoCo | `22-jacoco.png` ⏳ |
| Pruebas de API | reportes Newman antes y después de las correcciones | [api-tests/evidencias](../../api-tests/evidencias) |
| | guía y resultados (64 solicitudes, 235 verificaciones) | [api-tests/README.md](../../api-tests/README.md) |
| Pruebas funcionales | 15 pruebas Selenium aprobadas | `23-selenium.png` ⏳ |
| Rendimiento | dashboard HTML de JMeter del pipeline | `24-jmeter.png` ⏳ |
| | reportes de escenarios complementarios (hasta 100 usuarios) | [performance-tests/reportes](../../performance-tests/reportes) y [performance-tests/readme.md](../../performance-tests/readme.md) |
| Seguridad | reportes ZAP iniciales y posteriores a las correcciones | [security-tests/evidencias](../../security-tests/evidencias) |
| | análisis y política | [security-tests/README.md](../../security-tests/README.md) |

## 4. Documentación de la API

| Evidencia | Ubicación |
|---|---|
| Swagger UI, endpoint documentado, login, carrito con y sin JWT, inventario de endpoints | [docs/api/evidencias](../api/evidencias) |
| Contrato OpenAPI | [docs/api/openapi.json](../api/openapi.json) |

## 5. Despliegue

| Evidencia | Ubicación |
|---|---|
| Contenedores de `eshop-release` en ejecución (`docker ps`) | `30-docker-release.png` ⏳ |
| Volumen persistente `eshop-release_db-data` (`docker volume ls`) | `31-volumen.png` ⏳ |
| Etapa 14: verificación del despliegue final | `32-verificacion-despliegue.png` ⏳ |

## Aplicación web

| Evidencia | Ubicación |
|---|---|
| Catálogo en http://localhost:8082 | `40-catalogo.png` ⏳ |
| Carrito con productos | `41-carrito.png` ⏳ |
| Pedidos del cliente | `42-pedidos.png` ⏳ |
| Administración de productos (empleado o gerente) | `43-admin-productos.png` ⏳ |

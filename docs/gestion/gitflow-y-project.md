# Gestión del proyecto: GitFlow, GitHub Projects e Issues

[← Volver al README](../../README.md)

## 1. GitFlow aplicado

| Paso del enunciado | Cómo se aplicó |
|---|---|
| Crear ramas `master → desarrollo → feature` | `main` (estable), `development` (integración) y ramas `feature/*`, `refactor/*`, `fix/*`, `docs/*` creadas desde `development` |
| Integrar `feature → desarrollo → master` | Pull Requests revisados hacia `development`; `development` se integra en `main` para cada entrega |
| Sincronizar `master → desarrollo → feature` | `git merge origin/development` dentro de la rama de trabajo antes de abrir el PR (ej. `Merge remote-tracking branch 'origin/development' into feature/tests-order`) |

### Ramas del repositorio

| Tipo | Ramas |
|---|---|
| Pruebas unitarias | `feature/setup-testing`, `feature/setup-test-database`, `feature/tests-cart`, `feature/test-cart-repository`, `feature/test-cart-service`, `feature/tests-order`, `feature/tests-product` |
| Pruebas funcionales | `feature/functional-tests-login`, `feature/functional-tests-catalog`, `feature/functional-tests-cart` |
| Pruebas de rendimiento | `performance-tests-cart` |
| Refactorización (Clean Code / TDD) | `refactor/cart`, `refactor/pedidos`, `refactor/productos` |
| Correcciones | `fix/cart-json-deserialization`, `fix/angular-change-detection` |
| API y seguridad | `feature/api-documentation`, `feature/api-tests`, `feature/security-tests`, `fix/user-password-exposure`, `fix/frontend-security`, `fix/category-error-handling` |
| CI/CD y despliegue | `feature/jenkins-ci`, `feature/final-ci-cd`, `feature/final-deployment` |
| Documentación | `feature/final-documentation` |

### Pull Requests integrados en `development` (muestra)

| PR | Rama | Contenido |
|---|---|---|
| #2, #5 | `feature/setup-testing`, `feature/setup-test-database` | configuración de pruebas y base de datos de prueba |
| #7, #11, #17 | pruebas del carrito | repositorio y servicio del carrito |
| #14 | `feature/tests-order` | pruebas de `OrderMain`, `OrderRepository` y `OrderServiceImpl` |
| #16 | `feature/tests-product` | pruebas de productos |
| #20, #26 | `fix/*` | deserialización JSON del carrito y detección de cambios en Angular |
| #21, #27, #31 | `feature/functional-tests-*` | pruebas Selenium de carrito, catálogo y login |
| #32 | `performance-tests-cart` | planes JMeter del carrito |
| #53, #54, #55 | `refactor/productos`, `refactor/pedidos`, `refactor/cart` | Clean Code, TDD e inyección por constructor |
| #56 | `feature/jenkins-ci` | primer pipeline Jenkins |
| #65 | `feature/api-documentation` | Swagger/OpenAPI y guía de la API |
| #66 | `feature/final-ci-cd` | pipeline con Docker, Selenium, JMeter y DTO de productos |
| #69 | `feature/api-tests` | pruebas automatizadas de API con Postman y Newman |
| #70 | `fix/user-password-exposure` | la contraseña deja de aparecer en las respuestas |
| #74 | `feature/security-tests` | análisis OWASP ZAP y política de seguridad |
| #75 | `fix/frontend-security` | Nginx actualizado y cabeceras de seguridad |
| #79 | `fix/category-error-handling` | 404 en categorías inexistentes |
| #82 | `feature/final-deployment` | Newman y ZAP en Jenkins, Quality Gate, despliegue release con persistencia |

## 2. Tablero en GitHub Projects

Tablero: https://github.com/users/GabriNY/projects/6

![Tablero en GitHub Projects](../evidencias/03-github-project.png)

Columnas exigidas por el curso y su uso:

| Columna | Significado |
|---|---|
| TO-DO | tareas identificadas, aún no planificadas |
| CURRENT ITERATION | tareas comprometidas para la práctica o semana actual |
| IN PROGRESS | tarea asignada con rama creada |
| FIX VALIDATION | PR abierto, en revisión o con correcciones pendientes |
| DONE | PR integrado en `development` |

Tipos de tarea (etiquetas): **Nuevo requisito** (historia de usuario o tarea técnica), **Mejora** (refactorización / *smell*) y **Corrección** (bug, vulnerabilidad o defecto).

### Lista de verificación del tablero

- [ ] Existen las 5 columnas con los nombres exigidos
- [ ] Cada issue tiene etiqueta de tipo
- [ ] Cada issue tiene responsable asignado
- [ ] Cada issue tiene checklist
- [ ] Los commits referencian el issue (`refs #N` / `Fix #N`)
- [ ] Cada issue cerrado tiene un PR vinculado
- [ ] No quedan issues terminados fuera de DONE

## 3. Trazabilidad issue → commit → PR

Ejemplos reales del historial de `development`:

| Issue | Commit | Integrante |
|---|---|---|
| #9 | `test: add OrderMain domain tests. Fix #9` | @Mathortas |
| #10 | `fix: use Long as OrderRepository id type to match OrderMain. Fix #10` | @Mathortas |
| #12 | `test: cover OrderServiceImpl searches, findOne and stock restitution with Mockito. Fix #12` | @Mathortas |
| #18 | `test: add ProductInfoRepository persistence tests (Refs #18)` | @GabriNY |
| #24 | `test: add catalog functional tests CP-02 to CP-05 (Refs #24)` | @Mathortas |
| #25 | `fix: enable zone change detection in AppModule (Fix #25)` | @Mathortas |
| #30 | `test: add login functional tests (Refs #30)` | @GabriNY |
| #33–#36 | `refactor: simplificar ProductServiceImpl. Fix #33, Fix #34, Fix #35, Fix #36` | @GabriNY |
| #57 | `fix(build): remove duplicate Maven dependencies (refs #57)` | @RodrigoAndre1321 |
| #58 | `feat(ci): automate packaging, unit tests and coverage reports (refs #58)` | @RodrigoAndre1321 |
| #59 | `feat(ci): integrate SonarQube static analysis (refs #59)` | @RodrigoAndre1321 |
| #61 | `fix(security): prevent mass assignment using ProductRequest DTO (refs #61)` | @RodrigoAndre1321 |
| #62 | `feat(api): configure Swagger and OpenAPI (#62)` | @GabriNY |
| #67 | `test(api): automate REST API tests with Postman and Newman (#67)` | @GabriNY |
| #68 | `fix(security): prevent password exposure in user responses (#68)` | @GabriNY |
| #72 | `fix(security): upgrade Nginx and harden frontend HTTP headers (#72)` | @GabriNY |
| #73 | `fix(api): return HTTP 404 for nonexistent categories (#73)` | @GabriNY |
| #76 | `feat(ci): integrate Newman API tests and restore test reports (refs #76)` | @RodrigoAndre1321 |
| #78 | `feat(ci): enforce SonarQube quality gate and pin scanner version (refs #78)` | @RodrigoAndre1321 |
| #80 | `fix: resolve SonarQube maintainability and security issues (refs #80)` | @RodrigoAndre1321 |
| #81 | `feat(cd): implement Docker release deployment with persistent database (refs #81)` | @RodrigoAndre1321 |

## 4. Aportes por integrante

Commits propios (sin merges) en `development` al 09/12/2026, antes de integrar la documentación final (`git shortlog -sn --no-merges origin/development`):

| Integrante | Commits | Módulo principal | Otros aportes |
|---|---:|---|---|
| @RodrigoAndre1321 | 26 | Carrito | pruebas del carrito, JMeter, Jenkins de 14 etapas, Docker, Quality Gate, despliegue release |
| @GabriNY | 23 | Productos y catálogo | pruebas de productos, Swagger/OpenAPI, Postman/Newman, OWASP ZAP y correcciones de seguridad |
| @Mathortas | 12 + documentación | Pedidos | pruebas de pedidos, pruebas funcionales del catálogo, fix de Angular, README, diagramas, evidencias y release |

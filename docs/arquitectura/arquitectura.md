# Arquitectura de E-Shop

[← Volver al README](../../README.md)

Este documento amplía la [sección 5 del README](../../README.md#5-visión-general-de-la-arquitectura). Los diagramas de arquitectura, paquetes y clases están en el README para que se vean directamente en GitHub.

## 1. Estructura del repositorio

```text
proyecto_software_II/
├── backend/              API REST Spring Boot (Maven, Dockerfile)
├── frontend/             SPA Angular (Dockerfile + configuración Nginx)
├── api-tests/            Colección Postman, entorno y ejecución con Newman
├── functional-tests/     Pruebas funcionales Selenium (proyecto Maven independiente)
├── performance-tests/    Planes JMeter (.jmx) y reportes HTML
├── security-tests/       Scripts y reglas de OWASP ZAP, reportes
├── deployment/           initialize-release.sql (datos iniciales del entorno definitivo)
├── scripts/              Scripts de construcción de la Práctica 03
├── docs/                 Documentación: API/OpenAPI, arquitectura, pipeline, gestión y evidencias
├── .github/workflows/    Build Maven en GitHub Actions (Práctica 03)
├── Jenkinsfile                   Pipeline CI/CD de 14 etapas
├── docker-compose.yml            Entorno de pruebas eshop-ci
└── docker-compose.release.yml    Entorno definitivo eshop-release
```

## 2. Backend: capas y responsabilidades

Paquete raíz: `me.zhulin.shopapi`.

| Capa | Paquete | Contenido | Responsabilidad |
|---|---|---|---|
| Presentación | `api` | `CartController`, `CategoryController`, `OrderController`, `ProductController`, `UserController` | Recibir peticiones HTTP, validar entrada, verificar dueño del recurso y devolver `ResponseEntity` |
| | `form`, `vo.request`, `vo.response` | `ItemForm`, `LoginForm`, `ProductRequest`, `UserRequest`, `JwtResponse`, `CategoryPage` | Objetos de entrada y salida; los de escritura evitan recibir entidades JPA directamente |
| Seguridad | `security`, `security.JWT` | `SpringSecurityConfig`, `JwtFilter`, `JwtProvider`, `JwtEntryPoint` | Reglas de acceso por rol, filtro JWT y API sin sesión |
| Configuración | `config` | `OpenApiConfig` | Metadatos y esquema de seguridad JWT para Swagger/OpenAPI |
| Servicios | `service` | 6 interfaces | Contrato de la lógica de negocio |
| | `service.impl` | 6 implementaciones | Reglas de negocio y transacciones (`@Transactional`) |
| Persistencia | `repository` | 6 repositorios Spring Data JPA | Consultas derivadas, por ejemplo `findAllByBuyerEmailOrderByOrderStatusAscCreateTimeDesc` |
| Dominio | `entity` | `User`, `Cart`, `ProductInOrder`, `OrderMain`, `ProductInfo`, `ProductCategory` | Entidades JPA con algo de comportamiento propio |
| | `enums`, `exception` | `OrderStatusEnum`, `ProductStatusEnum`, `ResultEnum`, `MyException` | Estados y errores de negocio |

### Reglas de dependencia observadas

- Los controladores solo conocen **interfaces** de servicio; ninguno importa `repository` ni `service.impl`.
- Las implementaciones de servicio son las únicas que usan los repositorios.
- `entity` solo depende de `enums` (y de JPA).

## 3. Frontend: estructura Angular

| Carpeta (`frontend/src/app`) | Contenido |
|---|---|
| `pages/` | `card` (catálogo), `product-detail`, `cart`, `login`, `signup`, `order`, `order-detail`, `product-list` y `product-edit` (vendedor), `user-edit` |
| `parts/` | `navigation`, `pagination` |
| `services/` | `cart.service`, `order.service`, `product.service`, `user.service` (llamadas HTTP a `/api`) |
| `models/`, `response/`, `enum/` | Modelos TypeScript equivalentes a las entidades y DTOs del backend |
| `_guards/` | `AuthGuard`: exige sesión y, si la ruta lo indica, un rol |
| `_interceptors/` | `JwtInterceptor` (agrega el token) y `ErrorInterceptor` (manejo de errores HTTP) |

El carrito del visitante se guarda en una cookie (`ngx-cookie-service`) y se envía a `POST /api/cart` al iniciar sesión para fusionarlo con el carrito persistente.

## 4. Despliegue con contenedores

| Servicio | Imagen | Puerto `eshop-ci` | Puerto `eshop-release` | Detalle |
|---|---|---|---|---|
| `db` | `postgres:17-alpine` | interno | interno | volumen persistente y *healthcheck* `pg_isready` |
| `backend` | build de `backend/Dockerfile` | 8080 | 8083 | multi-etapa: `maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre-alpine`, usuario no root |
| `frontend` | build de `frontend/Dockerfile` | 80 | 8082 | multi-etapa: `node:22-alpine` → `nginx:1.30.8-alpine`; sirve la SPA, agrega cabeceras de seguridad y reenvía `/api/` |

- El backend espera a que la base de datos esté sana (`depends_on: condition: service_healthy`).
- El entorno definitivo **no reconstruye** imágenes: usa `eshop-ci-backend:latest` y `eshop-ci-frontend:latest`, las mismas que pasaron las pruebas.
- En `eshop-release` los puertos se publican solo en `127.0.0.1`, Hibernate usa `ddl-auto: update` y las credenciales llegan por variables de entorno desde Jenkins.

## 5. Relación con DDD y Clean Architecture

El enunciado del curso menciona DDD o Clean Architecture como prácticas de referencia. En este proyecto:

**Lo que sí se aplica**

- Separación en capas con dependencias en una sola dirección (presentación → servicios → persistencia → dominio).
- Servicios como interfaces, con implementaciones intercambiables y fáciles de simular con Mockito.
- Comportamiento dentro de las entidades: `Cart.buscarProducto(productId)` y el cálculo del total en el constructor de `OrderMain`.
- Lenguaje del negocio en los métodos refactorizados: `buscarPedidoNuevo`, `restaurarStock`, `moverProductoAlPedido`.

**Lo que no se aplica (y por qué no lo afirmamos)**

- No hay agregados con raíz explícita ni *value objects* de dominio: las entidades son también entidades JPA.
- El dominio depende del framework (anotaciones JPA y Jackson), algo que Clean Architecture evita.
- No existen puertos ni adaptadores; los repositorios son interfaces de Spring Data.

Por eso describimos la arquitectura como **MVC en capas organizada por módulos**, que es lo que el código demuestra.

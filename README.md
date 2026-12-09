# E-Shop — Tienda en línea con pipeline CI/CD

[![License](https://img.shields.io/badge/license-MIT-green)](./LICENSE)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F)
![Angular](https://img.shields.io/badge/Angular-21-DD0031)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-336791)
![Jenkins](https://img.shields.io/badge/Jenkins-14%20etapas-D24939)

Proyecto final del curso **Ingeniería de Software II** (Universidad Católica San Pablo, 2026-II).
Docente: **Edgar Sarmiento Calisaya**.

E-Shop es una aplicación web de comercio electrónico (SPA en Angular + API REST en Spring Boot + PostgreSQL) que el equipo **evolucionó** durante el semestre a partir de un proyecto open source. Sobre ella se aplicaron GitFlow, gestión de tareas con GitHub Projects, pruebas automatizadas de varios niveles y un pipeline Jenkins de 14 etapas que construye, prueba, analiza y despliega la aplicación en contenedores Docker.

---

## Índice

1. [Equipo de trabajo](#1-equipo-de-trabajo)
2. [Propósito y alcance](#2-propósito-y-alcance)
3. [Funcionalidades](#3-funcionalidades)
4. [Modelo de dominio](#4-modelo-de-dominio)
5. [Visión general de la arquitectura](#5-visión-general-de-la-arquitectura)
6. [Módulos y servicios REST](#6-módulos-y-servicios-rest)
7. [Tecnologías utilizadas](#7-tecnologías-utilizadas)
8. [Prácticas de desarrollo aplicadas](#8-prácticas-de-desarrollo-aplicadas)
9. [Gestión del proyecto: GitFlow, GitHub Projects e Issues](#9-gestión-del-proyecto-gitflow-github-projects-e-issues)
10. [Pipeline CI/CD](#10-pipeline-cicd)
11. [Instalación y ejecución](#11-instalación-y-ejecución)
12. [Resultados y evidencias](#12-resultados-y-evidencias)
13. [Limitaciones actuales](#13-limitaciones-actuales)
14. [Conclusiones](#14-conclusiones)
15. [Créditos y licencia](#15-créditos-y-licencia)

---

## 1. Equipo de trabajo

**Nombre del equipo:** Noditos

| Integrante | GitHub | Responsabilidad en el proyecto final | Módulo evolucionado |
|---|---|---|---|
| Rodrigo André Ccallo Apaza | [@RodrigoAndre1321](https://github.com/RodrigoAndre1321) | Jenkins y CI/CD, Docker, SonarQube, integración de Selenium, Newman, JMeter y ZAP en el pipeline, despliegue final | Carrito (`cart`) |
| Gabriel Noguera Yauri | [@GabriNY](https://github.com/GabriNY) | Swagger/OpenAPI, pruebas automatizadas de API (Postman/Newman), análisis OWASP ZAP y correcciones de seguridad | Productos y catálogo (`product`, `category`) |
| Mathias Hector Ayllon Pareja | [@Mathortas](https://github.com/Mathortas) | README, arquitectura, diagramas UML, evidencias, revisión del GitHub Project, release y presentación | Pedidos (`order`) |

El detalle de ramas, issues, PRs y commits por integrante está en [docs/gestion/gitflow-y-project.md](docs/gestion/gitflow-y-project.md).

---

## 2. Propósito y alcance

**Propósito.** Construir y evolucionar una tienda en línea funcional en la que:

- un **visitante** explora el catálogo por categorías y arma un carrito sin registrarse,
- un **cliente** compra (carrito persistente, checkout y seguimiento de sus pedidos), y
- el **personal de la tienda** (empleados y gerente) administra productos y atiende pedidos,

todo bajo un proceso de ingeniería de software con integración y entrega continua: cada cambio entra por una rama, se revisa en un Pull Request, se valida con pruebas automatizadas y se construye, analiza y despliega desde Jenkins.

**Alcance.**

- Incluye: catálogo, categorías, carrito, pedidos, registro, autenticación JWT con tres roles, documentación OpenAPI, pipeline CI/CD completo y despliegue local con Docker Compose y persistencia de datos.
- No incluye: pasarela de pagos, envío de correos, HTTPS ni despliegue público en la nube. El despliegue es local y con fines académicos (ver [Limitaciones](#13-limitaciones-actuales)).

---

## 3. Funcionalidades

### 3.1 Actores y roles

Los actores salen de los roles de `User.role` y de las reglas de `SpringSecurityConfig`:

| Actor | Rol | Cómo se obtiene | Puede hacer |
|---|---|---|---|
| Visitante | sin autenticación | acceso libre | ver catálogo, categorías y detalle; armar carrito local; registrarse; iniciar sesión |
| Cliente | `CUSTOMER` | rol por defecto al registrarse | carrito persistente, checkout, ver y cancelar **sus** pedidos, editar su perfil |
| Empleado | `EMPLOYEE` | cuenta creada en la base de datos | ver todos los pedidos, finalizarlos o cancelarlos, listar y editar productos |
| Gerente | `MANAGER` | cuenta creada en la base de datos | todo lo del empleado, además de crear y eliminar productos |

### 3.2 Diagrama de casos de uso

```mermaid
flowchart LR
    V["Visitante"]
    C["Cliente<br/>CUSTOMER"]
    E["Empleado<br/>EMPLOYEE"]
    G["Gerente<br/>MANAGER"]

    subgraph ESHOP["Sistema E-Shop"]
        direction TB
        subgraph PUB["Catálogo y acceso"]
            UC1(["Ver catálogo paginado"])
            UC2(["Ver productos por categoría"])
            UC3(["Ver detalle de producto"])
            UC4(["Armar carrito local - cookie"])
            UC5(["Registrarse"])
            UC6(["Iniciar sesión con JWT"])
        end
        subgraph COMPRA["Compras"]
            UC7(["Gestionar carrito: agregar, cambiar cantidad, eliminar"])
            UC8(["Realizar pedido - checkout"])
            UC9(["Consultar sus pedidos y su detalle"])
        end
        subgraph COMUN["Usuario autenticado"]
            UC10(["Cancelar pedido"])
            UC11(["Ver y editar su perfil"])
        end
        subgraph ADMIN["Administración de la tienda"]
            UC12(["Consultar todos los pedidos"])
            UC13(["Finalizar pedido"])
            UC14(["Listar y editar productos"])
            UC15(["Crear producto"])
            UC16(["Eliminar producto"])
        end
    end

    V --- UC1
    V --- UC2
    V --- UC3
    V --- UC4
    V --- UC5
    V --- UC6

    C --- UC7
    C --- UC8
    C --- UC9
    C --- UC10
    C --- UC11

    E --- UC10
    E --- UC11
    E --- UC12
    E --- UC13
    E --- UC14

    G --- UC15
    G --- UC16
    G -. hereda de .-> E

    UC8 -. include .-> UC7
```

Cliente, Empleado y Gerente también pueden realizar los casos de uso del Visitante (catálogo y detalle de productos).

Reglas verificadas en el código:

- `/cart/**` solo es accesible para `CUSTOMER`. Al iniciar sesión, el carrito local (cookie) se fusiona con el persistente mediante `POST /cart`.
- Un cliente solo ve o cancela **sus propios** pedidos; empleados y gerente acceden a todos.
- Solo los pedidos en estado `NEW` se pueden finalizar o cancelar; al cancelar se restituye el stock.
- Crear y eliminar productos es exclusivo de `MANAGER`; editar productos y finalizar pedidos lo hacen `EMPLOYEE` y `MANAGER`.
- Las respuestas de usuario no exponen la contraseña (corrección del issue #68).

### 3.3 Interfaz (rutas del frontend)

| Ruta Angular | Página | Protección |
|---|---|---|
| `/product`, `/category/:id` | Catálogo paginado y por categoría | pública |
| `/product/:id` | Detalle de producto | pública |
| `/login`, `/register` | Inicio de sesión y registro | pública |
| `/cart` | Carrito | pública (local) / sincronizado con sesión |
| `/order`, `/order/:id` | Pedidos y detalle | `AuthGuard` |
| `/profile` | Edición de perfil | `AuthGuard` |
| `/seller/product`, `/seller/product/:id/edit` | Administración de productos | `AuthGuard` + rol Employee/Manager |

Captura de la aplicación desplegada:

![Catálogo de E-Shop en localhost:8082](docs/evidencias/33-catalogo.png)

---

## 4. Modelo de dominio

### 4.1 Diagrama de clases (entidades JPA)

```mermaid
classDiagram
    direction LR

    class User {
        -Long id
        -String email
        -String password
        -String name
        -String phone
        -String address
        -boolean active
        -String role
    }

    class Cart {
        -long cartId
        +buscarProducto(productId) Optional~ProductInOrder~
    }

    class ProductInOrder {
        -Long id
        -String productId
        -String productName
        -String productDescription
        -String productIcon
        -Integer categoryType
        -BigDecimal productPrice
        -Integer productStock
        -Integer count
    }

    class OrderMain {
        -Long orderId
        -String buyerEmail
        -String buyerName
        -String buyerPhone
        -String buyerAddress
        -BigDecimal orderAmount
        -Integer orderStatus
        -LocalDateTime createTime
        -LocalDateTime updateTime
        +OrderMain(User buyer)
    }

    class ProductInfo {
        -String productId
        -String productName
        -BigDecimal productPrice
        -Integer productStock
        -String productDescription
        -String productIcon
        -Integer productStatus
        -Integer categoryType
        -Date createTime
        -Date updateTime
    }

    class ProductCategory {
        -Integer categoryId
        -String categoryName
        -Integer categoryType
        -Date createTime
        -Date updateTime
    }

    class OrderStatusEnum {
        <<enumeration>>
        NEW
        FINISHED
        CANCELED
    }

    class ProductStatusEnum {
        <<enumeration>>
        UP
        DOWN
    }

    User "1" -- "1" Cart : OneToOne
    Cart "0..1" o-- "0..*" ProductInOrder : OneToMany mappedBy cart
    OrderMain "1" *-- "1..*" ProductInOrder : OneToMany mappedBy orderMain
    OrderMain ..> User : copia datos del comprador
    ProductInOrder ..> ProductInfo : copia datos por productId
    ProductInfo ..> ProductCategory : categoryType sin FK
    OrderMain ..> OrderStatusEnum
    ProductInfo ..> ProductStatusEnum
```

Cómo leer el diagrama (decisiones reales del código):

- **User – Cart (1 a 1):** `@OneToOne(mappedBy = "user")`. Al registrarse, `UserServiceImpl.save` crea el carrito del usuario.
- **Cart – ProductInOrder (agregación):** `@OneToMany(mappedBy = "cart", orphanRemoval = true)`. Es agregación porque en el checkout el ítem **no se destruye**: sale del carrito y pasa al pedido.
- **OrderMain – ProductInOrder (composición):** `@OneToMany(cascade = ALL, mappedBy = "orderMain")`. Las líneas existen solo como parte del pedido.
- **ProductInOrder → ProductInfo:** sin relación JPA. El ítem guarda una **copia** del nombre, precio, ícono y categoría, para que el pedido no cambie si luego se edita el producto.
- **ProductInfo → ProductCategory:** sin relación JPA; se vinculan por el entero `categoryType` (0 Books, 1 Food, 2 Clothes, 3 Drink en los datos iniciales).
- **OrderMain → User:** el constructor `OrderMain(User buyer)` copia los datos del comprador y calcula `orderAmount` como la suma de precio × cantidad.

### 4.2 Módulos del sistema

| Módulo | Entidades | Controlador | Servicio |
|---|---|---|---|
| Usuarios y autenticación | `User` | `UserController` | `UserService` / `UserServiceImpl` + `JwtProvider` |
| Catálogo de productos | `ProductInfo` | `ProductController` | `ProductService` / `ProductServiceImpl` |
| Categorías | `ProductCategory` | `CategoryController` | `CategoryService` / `CategoryServiceImpl` |
| Carrito | `Cart`, `ProductInOrder` | `CartController` | `CartService`, `ProductInOrderService` |
| Pedidos | `OrderMain`, `ProductInOrder` | `OrderController` | `OrderService` / `OrderServiceImpl` |

---

## 5. Visión general de la arquitectura

### 5.1 Estilo arquitectónico

La aplicación sigue el patrón pedido por el curso **MVC + Módulos + Capas**:

- **Frontend (Vista):** SPA en Angular con páginas, servicios HTTP, modelos, guards e interceptores, servida por Nginx.
- **Backend en capas:** Controladores REST → Servicios (interfaz + implementación) → Repositorios Spring Data JPA → Entidades JPA → PostgreSQL.

> **Sobre DDD y Clean Architecture:** el proyecto **no** aplica DDD completo ni Clean Architecture estricta. Las entidades JPA hacen de modelo de dominio y tienen algo de comportamiento (`Cart.buscarProducto`, cálculo del total en `OrderMain`); los servicios son **interfaces** con implementaciones separadas y los controladores dependen de ellas; las entradas de escritura usan DTO (`ProductRequest`, `UserRequest`) en lugar de entidades. Pero el dominio depende de JPA y no hay agregados, puertos ni adaptadores formales. Detalle en [docs/arquitectura/arquitectura.md](docs/arquitectura/arquitectura.md).

### 5.2 Diagrama de arquitectura

```mermaid
flowchart LR
    U["Usuario<br/>navegador web"]

    subgraph DC["Docker Compose"]
        subgraph FE["Contenedor frontend - Nginx 1.30"]
            NG["Nginx<br/>sirve la SPA, cabeceras de seguridad<br/>y proxy de /api/"]
            SPA["Angular 21 SPA<br/>pages, services, models<br/>AuthGuard, JwtInterceptor, ErrorInterceptor"]
        end

        subgraph BE["Contenedor backend - Spring Boot 4.1.1 - Java 21 - contexto /api"]
            SEC["Spring Security<br/>JwtFilter + SecurityFilterChain"]
            CTRL["Controladores REST<br/>paquete api + Swagger/OpenAPI"]
            SRV["Servicios<br/>service + service.impl"]
            REPO["Repositorios<br/>Spring Data JPA"]
            ENT["Entidades JPA<br/>Hibernate"]
            JWT["JwtProvider<br/>genera y valida tokens"]
        end

        DB[("PostgreSQL 17<br/>volumen db-data")]
    end

    U -->|"HTTP"| NG
    NG -->|"index.html y JS"| SPA
    SPA -->|"JSON + Authorization: Bearer token"| NG
    NG -->|"proxy_pass /api/"| SEC
    SEC --> CTRL
    SEC -.-> JWT
    CTRL -->|"POST /login"| JWT
    CTRL --> SRV
    SRV --> REPO
    REPO --> ENT
    ENT -->|"JDBC"| DB
```

Flujo de autenticación: `POST /api/login` → `UserController` autentica con el `AuthenticationManager` → `JwtProvider` devuelve el token. El `JwtInterceptor` de Angular lo adjunta en cada petición y el `JwtFilter` lo valida antes de llegar a los controladores. La API es *stateless*.

### 5.3 Diagrama de paquetes (backend)

Dependencias obtenidas de los `import` reales entre paquetes de `me.zhulin.shopapi`:

```mermaid
flowchart TB
    subgraph SEG["Seguridad y configuración"]
        SECP["security<br/>SpringSecurityConfig"]
        JWTP["security.JWT<br/>JwtFilter, JwtProvider, JwtEntryPoint"]
        CFG["config<br/>OpenApiConfig"]
    end

    subgraph PRES["Capa de presentación"]
        API["api<br/>5 controladores REST"]
        DTO["form, vo.request, vo.response<br/>ItemForm, LoginForm, ProductRequest,<br/>UserRequest, JwtResponse, CategoryPage"]
    end

    subgraph NEG["Capa de servicios"]
        SVC["service<br/>6 interfaces"]
        IMPL["service.impl<br/>6 implementaciones"]
    end

    subgraph PER["Capa de persistencia"]
        REP["repository<br/>6 repositorios Spring Data JPA"]
    end

    subgraph DOM["Dominio"]
        ENT["entity<br/>6 entidades JPA"]
        EXC["exception<br/>MyException"]
        ENU["enums"]
    end

    SECP --> JWTP
    API --> JWTP
    JWTP --> SVC
    API --> DTO
    API --> SVC
    IMPL -. implementa .-> SVC
    IMPL --> REP
    REP --> ENT
    SVC --> ENT
    IMPL --> EXC
    API --> EXC
    ENT --> ENU
    EXC --> ENU
```

No se dibujan, para mantener el diagrama legible, las dependencias de `api`, `vo.response`, `security.JWT` y `service.impl` hacia `entity`, ni la de `service.impl` hacia `enums`. El paquete `api` **no** depende de `repository` ni de `service.impl`.

### 5.4 Entornos de despliegue

```mermaid
flowchart LR
    J["Jenkins"] -->|"etapas 5 a 11"| CI
    J -->|"etapas 13 y 14<br/>reutiliza imágenes probadas"| REL

    subgraph CI["Entorno temporal eshop-ci - docker-compose.yml"]
        F1["frontend :80"] --> B1["backend :8080"] --> D1[("PostgreSQL<br/>eshop-ci_db-data")]
    end

    subgraph REL["Entorno definitivo eshop-release - docker-compose.release.yml"]
        F2["frontend :8082"] --> B2["backend :8083"] --> D2[("PostgreSQL<br/>eshop-release_db-data")]
    end

    CI -. "se elimina en el cleanup" .-> X["fin del pipeline"]
```

| | Entorno de pruebas `eshop-ci` | Entorno definitivo `eshop-release` |
|---|---|---|
| Archivo | `docker-compose.yml` | `docker-compose.release.yml` |
| Frontend | http://localhost | http://localhost:8082 |
| Backend | http://localhost:8080/api | http://localhost:8083/api |
| Esquema | `ddl-auto: create` + `import.sql` | `ddl-auto: update`; datos iniciales una sola vez con `deployment/initialize-release.sql` |
| Vida útil | se crea en el pipeline y se borra en el `cleanup` | permanece después de Jenkins; los datos persisten en el volumen |
| Credenciales | valores de desarrollo | `RELEASE_DB_PASSWORD` y `RELEASE_JWT_SECRET` desde Jenkins Credentials |

---

## 6. Módulos y servicios REST

URL base: `http://localhost:8080/api` (local / entorno de pruebas) o `http://localhost:8083/api` (entorno definitivo).

| Módulo | Propósito | Operaciones |
|---|---|---|
| Usuarios | Registro, login con JWT y perfil | `POST /login`, `POST /register`, `GET /profile/{email}`, `PUT /profile` |
| Productos | Catálogo público y administración | `GET /product`, `GET /product/{productId}`, `POST /seller/product/new`, `PUT /seller/product/{id}/edit`, `DELETE /seller/product/{id}/delete` |
| Categorías | Productos de una categoría | `GET /category/{type}` (404 si no existe) |
| Carrito | Carrito persistente del cliente | `GET /cart`, `POST /cart`, `POST /cart/add`, `PUT /cart/{itemId}`, `DELETE /cart/{itemId}`, `POST /cart/checkout` |
| Pedidos | Consulta y cambio de estado | `GET /order`, `GET /order/{id}`, `PATCH /order/cancel/{id}`, `PATCH /order/finish/{id}` |

### 6.1 Documentación Swagger / OpenAPI

La API se documenta con **springdoc-openapi** (`OpenApiConfig` + anotaciones en los controladores).

| Recurso | Ubicación |
|---|---|
| Swagger UI | http://localhost:8080/api/swagger-ui/index.html |
| Contrato OpenAPI (JSON) | http://localhost:8080/api/v3/api-docs |
| Contrato exportado | [docs/api/openapi.json](docs/api/openapi.json) |
| **Guía completa de la API** | **[docs/api/README.md](docs/api/README.md)**: los 20 endpoints con método, URL, parámetros, cuerpo, rol, códigos de respuesta y modelos |

### 6.2 Entidades y modelos relevantes

| Modelo | Tipo | Uso |
|---|---|---|
| `ProductInfo`, `ProductCategory` | Entidades | producto y categoría |
| `Cart`, `ProductInOrder` | Entidades | carrito e ítems del carrito o del pedido |
| `OrderMain` | Entidad | pedido con estado `NEW`, `FINISHED` o `CANCELED` |
| `User` | Entidad | cuenta y rol (la contraseña no se devuelve en las respuestas) |
| `ProductRequest`, `UserRequest` | DTO de entrada | evitan recibir entidades persistentes directamente (*mass assignment*) |
| `LoginForm`, `ItemForm` | DTO de entrada | credenciales; producto y cantidad para el carrito |
| `JwtResponse`, `CategoryPage` | DTO de salida | token y datos de sesión; categoría con su página de productos |

---

## 7. Tecnologías utilizadas

| Área | Tecnología | Propósito |
|---|---|---|
| Frontend | Angular 21, TypeScript, Bootstrap | SPA de la tienda |
| | Nginx 1.30 | servir la SPA, cabeceras de seguridad y proxy hacia la API |
| Backend | Java 21, Spring Boot 4.1.1 | API REST |
| | Spring Data JPA / Hibernate | persistencia |
| | Spring Security + JWT | autenticación y autorización por roles |
| | Maven (wrapper) | dependencias, compilación y empaquetado |
| Base de datos | PostgreSQL 17 | almacenamiento |
| Documentación API | springdoc-openapi (Swagger UI) | contrato y prueba interactiva de la API |
| Pruebas unitarias | JUnit 5 + Mockito | pruebas aisladas con objetos simulados |
| Cobertura | JaCoCo | reporte de cobertura de código |
| Análisis estático | SonarQube | calidad, seguridad y Quality Gate |
| Pruebas funcionales | Selenium WebDriver 4.26 (Chrome headless) | flujos de usuario en el navegador |
| Pruebas de API | Postman + Newman | endpoints, códigos HTTP, tiempos y reglas de negocio |
| Pruebas de rendimiento | Apache JMeter | tiempos de respuesta y errores bajo carga |
| Pruebas de seguridad | OWASP ZAP 2.17.1 (Docker) | análisis pasivo de API y frontend |
| CI/CD | Jenkins (pipeline declarativo) | automatización de las 14 etapas |
| Contenedores | Docker + Docker Compose | entornos de prueba y despliegue |
| Gestión | Git, GitHub, GitFlow, GitHub Projects e Issues | versiones y tareas |

---

## 8. Prácticas de desarrollo aplicadas

| Práctica | Dónde se aplicó |
|---|---|
| **Arquitectura en capas y módulos** | `api` → `service` → `repository` → `entity`; un controlador y un servicio por módulo |
| **SOLID: inversión de dependencias** | controladores dependen de interfaces; implementaciones en `service.impl` |
| **Inyección por constructor** | refactorización de `OrderController`, `CartController`, `ProductController` y `CategoryController` |
| **Clean Code** | métodos pequeños y expresivos: `buscarPedidoNuevo`, `restaurarStock`, `moverProductoAlPedido`, `esDueno` |
| **TDD** | refactorización del carrito guiada por pruebas |
| **DTO en lugar de entidades** | `ProductRequest` y `UserRequest` (issues #61 y #80) |
| **Pruebas en varios niveles** | unitarias, API, funcionales, rendimiento y seguridad, todas dentro del pipeline |
| **Quality Gate** | Jenkins detiene el pipeline si SonarQube no aprueba |
| **Convenciones de commits** | `feat`, `fix`, `test`, `refactor`, `ci`, `docs` + referencia al issue (`refs #N`) |
| **Contenedores seguros** | imágenes multi-etapa; backend con usuario no root; credenciales en Jenkins Credentials |

---

## 9. Gestión del proyecto: GitFlow, GitHub Projects e Issues

### 9.1 Estrategia de ramificación GitFlow

```mermaid
gitGraph
    commit id: "base modernizada"
    branch development
    checkout development
    branch feature/tests-order
    commit id: "test: pedidos"
    checkout development
    merge feature/tests-order id: "PR #14"
    branch refactor/pedidos
    commit id: "refactor: pedidos"
    checkout development
    merge refactor/pedidos id: "PR #54"
    branch fix/category-error-handling
    commit id: "fix: 404 categorías"
    checkout development
    merge fix/category-error-handling id: "PR #79"
    branch feature/final-deployment
    commit id: "feat: despliegue"
    checkout development
    merge feature/final-deployment id: "PR #82"
    checkout main
    merge development id: "v1.0.0"
```

| Rama | Propósito |
|---|---|
| `main` | versión estable; recibe `development` en cada entrega (Release `v1.0.0`) |
| `development` | integración de todas las ramas de trabajo |
| `feature/*` | funcionalidades, pruebas y CI/CD |
| `refactor/*` | mejoras de calidad (Clean Code / TDD) |
| `fix/*` | correcciones de defectos y vulnerabilidades |

Flujo: `main → development → feature` para crear; `feature → development → main` para integrar, siempre con Pull Request.

### 9.2 Gestión de tareas

Tablero Kanban en GitHub Projects con las columnas **TO-DO, CURRENT ITERATION, IN PROGRESS, FIX VALIDATION y DONE**. Cada tarea es un issue con etiqueta, responsable y checklist; los commits lo referencian (`refs #N`) y el PR lo cierra.

Ejemplos de trazabilidad, ramas y aportes: [docs/gestion/gitflow-y-project.md](docs/gestion/gitflow-y-project.md).

---

## 10. Pipeline CI/CD

El pipeline está definido en el [`Jenkinsfile`](Jenkinsfile), se dispara con **Poll SCM** (`H/5 * * * *`, revisa GitHub cada 5 minutos) y también puede ejecutarse manualmente.

### 10.1 Diagrama del pipeline

```mermaid
flowchart TB
    GH["GitHub<br/>commit en la rama configurada"] -->|"Poll SCM cada 5 min"| S1

    subgraph BUILD["Construcción y calidad"]
        S1["1. Código fuente"] --> S2["2. Construcción automática<br/>Maven"]
        S2 --> S3["3. Pruebas unitarias y cobertura<br/>JUnit + Mockito + JaCoCo"]
        S3 --> S4{"4. SonarQube<br/>Quality Gate"}
    end

    subgraph TEST["Pruebas sobre el entorno Docker eshop-ci"]
        S5["5. Construcción de imágenes Docker"] --> S6["6. Entorno de pruebas Docker"]
        S6 --> S7["7. Verificación de disponibilidad"]
        S7 --> S8["8. Pruebas API<br/>Newman"]
        S8 --> S9["9. Pruebas funcionales<br/>Selenium headless"]
        S9 --> S10["10. Pruebas de rendimiento<br/>JMeter"]
        S10 --> S11{"11. Pruebas de seguridad<br/>OWASP ZAP"}
    end

    subgraph DEPLOY["Entrega"]
        S12["12. Publicación de artefactos<br/>JAR"] --> S13["13. Despliegue final Docker<br/>eshop-release"]
        S13 --> S14["14. Verificación del despliegue"]
    end

    S4 -->|"Passed"| S5
    S4 -->|"Failed"| STOP1["Pipeline detenido"]
    S11 -->|"código 0"| S12
    S11 -->|"código 2: advertencias<br/>UNSTABLE + aprobación manual"| S12
    S11 -->|"código 1 o 3"| STOP2["Despliegue bloqueado"]
    S14 --> POST["post: reportes JUnit, JaCoCo, Selenium y JMeter<br/>cleanup del entorno eshop-ci"]
```

### 10.2 Etapas

| # | Etapa | Herramienta | Qué hace |
|---|---|---|---|
| 1 | Código fuente | Git / GitHub | descarga la revisión que disparó el pipeline |
| 2 | Construcción automática | Maven | descarga dependencias y compila |
| 3 | Pruebas unitarias y cobertura | JUnit 5, Mockito, JaCoCo | ejecuta 127 pruebas y genera el reporte de cobertura |
| 4 | Análisis estático y Quality Gate | SonarQube | analiza el código; si el Quality Gate falla, detiene el pipeline |
| 5 | Construcción de imágenes Docker | Docker Compose | construye las imágenes de frontend y backend |
| 6 | Entorno de pruebas Docker | Docker Compose (`eshop-ci`) | levanta frontend, backend y PostgreSQL temporales |
| 7 | Verificación de disponibilidad | HTTP | espera a que la API responda directamente y a través de Nginx |
| 8 | Pruebas API | Postman + Newman | 64 solicitudes y 235 verificaciones: códigos HTTP, tiempos y reglas de negocio |
| 9 | Pruebas funcionales | Selenium (Chrome headless) | 15 pruebas de carrito, catálogo y autenticación |
| 10 | Pruebas de rendimiento | JMeter (`carrito-escritura.jmx`) | escenario del carrito; falla si alguna muestra falla |
| 11 | Pruebas de seguridad | OWASP ZAP | analiza API y frontend y aplica la política de seguridad |
| 12 | Publicación de artefactos | Jenkins | archiva el JAR del backend |
| 13 | Despliegue final Docker | Docker Compose (`eshop-release`) | reutiliza las imágenes probadas y despliega el entorno definitivo |
| 14 | Verificación del despliegue final | HTTP | comprueba frontend (8082), backend (8083) y la comunicación por Nginx |

**Post-acciones:** publicación de resultados JUnit (backend y Selenium), archivo de reportes JaCoCo, Selenium y JMeter, y `cleanup` que elimina **solo** los contenedores del entorno `eshop-ci`.

### 10.3 Política de seguridad (OWASP ZAP)

| Código | Significado | Acción del pipeline |
|---|---|---|
| 0 | sin alertas relevantes | despliegue automático |
| 1 | alertas críticas | bloquea el despliegue |
| 2 | advertencias pendientes | build **UNSTABLE** y despliegue con autorización manual |
| 3 | error de ejecución | bloquea el despliegue |

Las advertencias no se ocultan ni se desactivan reglas de ZAP: quedan visibles en los reportes y el build termina en amarillo. Detalle en [docs/pipeline/pipeline.md](docs/pipeline/pipeline.md) y [security-tests/README.md](security-tests/README.md).

---

## 11. Instalación y ejecución

### 11.1 Requisitos

- JDK 21 y Docker con Docker Compose
- Node.js 22 y npm (frontend sin Docker y pruebas Newman)
- Google Chrome (Selenium), Apache JMeter (rendimiento)
- Jenkins con JDK `JDK21`, servidor SonarQube `SonarQube` y credenciales del despliegue (para el pipeline)

### 11.2 Ejecutar con Docker (entorno de pruebas)

```bash
git clone https://github.com/GabriNY/proyecto_software_II.git
cd proyecto_software_II
docker compose -p eshop-ci up -d --build
```

Frontend en http://localhost, API en http://localhost:8080/api y Swagger en http://localhost:8080/api/swagger-ui/index.html. Se cargan 4 categorías, 12 productos y usuarios de prueba de cada rol desde `import.sql`.

### 11.3 Ejecución local sin Docker

```bash
# Backend (PostgreSQL en localhost:5432)
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run

# Frontend
cd frontend
npm install
npm start                       # http://localhost:4200
```

La conexión se configura con `POSTGRES_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD` y `JWT_SECRET`.

### 11.4 Entorno definitivo

Lo despliega Jenkins en las etapas 13 y 14 con `docker-compose.release.yml`. Requiere las variables `RELEASE_DB_PASSWORD` y `RELEASE_JWT_SECRET`, que Jenkins inyecta desde sus credenciales (no se guardan en el repositorio). Aplicación en http://localhost:8082.

### 11.5 Ejecutar las pruebas

```bash
# Unitarias + JaCoCo (backend/target/site/jacoco/index.html)
cd backend && ./mvnw clean verify

# API con Newman (reportes en api-tests/reports/)
cd api-tests && npm ci && npm test

# Funcionales Selenium (aplicación levantada)
cd functional-tests && mvn test

# Rendimiento JMeter
jmeter -n -t performance-tests/carrito-escritura.jmx -l resultados.jtl -e -o reporte/

# Seguridad OWASP ZAP (requiere Docker) — ver security-tests/README.md
powershell -File security-tests/run-zap.ps1
```

### 11.6 Ejecutar el pipeline

1. Crear en Jenkins un job **Pipeline** con *Pipeline script from SCM* apuntando a este repositorio y al `Jenkinsfile`.
2. Configurar la herramienta `JDK21`, el servidor `SonarQube` y las credenciales del despliegue.
3. Hacer un commit en la rama configurada o pulsar **Construir ahora**.

---

## 12. Resultados y evidencias

Resultados de una ejecución completa del pipeline:

| Etapa | Resultado |
|---|---|
| Pruebas unitarias (JUnit + Mockito) | **127 pruebas, 127 aprobadas**, 0 fallos, 0 errores |
| Cobertura (JaCoCo) | **62.4 %** en todo el backend y **83.7 %** en el código nuevo |
| SonarQube | **Quality Gate PASSED**; se corrigieron 22 incidencias (20 de mantenibilidad y 2 de seguridad) |
| Pruebas API (Newman) | **64 solicitudes, 235 verificaciones, 0 fallos** |
| Pruebas funcionales (Selenium) | **15 pruebas aprobadas** (5 carrito, 5 catálogo, 5 autenticación) |
| Rendimiento (JMeter) | **40 muestras, 0 % de errores**; promedio 42.88 ms, mínimo 11 ms, máximo 122 ms (1 usuario, 10 iteraciones) |
| Seguridad (OWASP ZAP) | **0 altas, 2 medias, 2 bajas, 5 informativas** (API + frontend) → build UNSTABLE |
| Despliegue | entorno `eshop-release` en 8082/8083, verificado por la etapa 14 |
| Persistencia | datos conservados tras una nueva ejecución de Jenkins y tras reiniciar el backend |

En total Jenkins registra **377 pruebas aprobadas** por ejecución (127 unitarias + 235 verificaciones API + 15 funcionales).

### 12.1 SonarQube y JaCoCo

| Métrica | Código nuevo | Código general |
|---|---:|---:|
| Cobertura (JaCoCo) | 83.7 % | 62.4 % |
| Duplicación de código | 1.09 % | 1.3 % |
| Incidencias de seguridad | 0 | 7 |
| Incidencias de fiabilidad | 0 | 10 |
| Incidencias de mantenibilidad | 0 | 126 |
| Incidencias aceptadas | 0 | 0 |
| Security Hotspots | 0 | 0 |

**Quality Gate: PASSED.** El código nuevo pasa las condiciones del Quality Gate: cobertura sobre el 80 %, duplicación bajo el 3 % y ninguna incidencia nueva ni aceptada.

Las incidencias del código general son deuda técnica que viene de antes y que todavía no se resolvió. La cobertura total del backend es 62.4 %.

### 12.2 Mejoras de seguridad documentadas

| Análisis ZAP | Inicial | Final |
|---|---|---|
| Frontend | 1 alta, 2 medias, 6 bajas, 2 informativas (11) | 0 altas, 2 medias, 1 baja, 2 informativas (5) |
| API | 0 altas, 0 medias, 4 bajas, 3 informativas (7) | 0 altas, 0 medias, 1 baja, 3 informativas (4) |

Correcciones: actualización de Nginx y cabeceras HTTP de seguridad (#72), respuesta 404 en lugar de 500 para categorías inexistentes (#73), contraseña fuera de las respuestas de usuario (#68) y DTO contra *mass assignment* (#61, #80).

### 12.3 Evidencias

| Pipeline en Jenkins (14 etapas) | Quality Gate en SonarQube |
|---|---|
| ![Etapas del pipeline en Jenkins](docs/evidencias/10-jenkins-etapas.png) | ![Dashboard de SonarQube](docs/evidencias/20-sonarqube.png) |
| **Tablero en GitHub Projects** | **Aprobación manual del despliegue** |
| ![Tablero del proyecto](docs/evidencias/03-github-project.png) | ![Aprobación del despliegue](docs/evidencias/13-jenkins-aprobacion.png) |

Organizadas por criterio de la rúbrica en **[docs/evidencias/README.md](docs/evidencias/README.md)**, con enlaces a los reportes que ya están en el repositorio (`api-tests/evidencias`, `security-tests/evidencias`, `docs/api/evidencias`, `performance-tests/reportes`).

---

## 13. Limitaciones actuales

- **Advertencias residuales de OWASP ZAP** (2 medias y 2 bajas): el pipeline termina en UNSTABLE y el despliegue requiere aprobación manual. La aplicación **no** se declara libre de vulnerabilidades.
- **Dependencias de Newman** con vulnerabilidades reportadas por `npm audit`; afectan a la herramienta de pruebas, no a la aplicación desplegada.
- **Selenium:** advertencias de compatibilidad CDP con la versión de Chrome y un fallo intermitente de navegación observado en ejecuciones anteriores.
- **Despliegue local** con fines académicos: sin HTTPS, sin dominio público ni alta disponibilidad.
- **Análisis ZAP sin autenticación:** cubre sobre todo endpoints públicos.
- **Frontend:** la ruta `/seller/product/:id/new` solo admite el rol Employee, mientras que la API solo permite crear productos al rol Manager; la creación de productos no está disponible desde la interfaz.

---

## 14. Conclusiones

1. Evolucionar un proyecto existente (Java 11 → 21, Spring Boot 2 → 4, Angular 7 → 21) permitió concentrar el esfuerzo del curso en el **proceso de ingeniería**: versiones, pruebas y automatización.
2. GitFlow con Pull Requests hacia `development` permitió que tres integrantes trabajaran en paralelo sobre carrito, productos y pedidos sin romper la versión estable de `main`.
3. Las 127 pruebas unitarias dieron la red de seguridad para refactorizar con Clean Code y para corregir las incidencias de SonarQube sin cambiar el comportamiento.
4. Las pruebas automatizadas de API y el análisis con ZAP encontraron defectos reales (exposición de contraseña, error 500 en categorías, cabeceras faltantes) que luego se corrigieron con issues propios.
5. Un pipeline con Quality Gate y política de seguridad convierte la calidad en una condición para desplegar: solo llegan al entorno definitivo imágenes que pasaron todas las pruebas.

---

## 15. Créditos y licencia

- Proyecto original: [zhulinn/SpringBoot-Angular7-Online-Shopping-Store](https://github.com/zhulinn/SpringBoot-Angular7-Online-Shopping-Store), de Zhu Lin, licencia MIT.
- Evolución, pruebas, pipeline CI/CD, despliegue y documentación: equipo del curso Ingeniería de Software II – UCSP 2026.
- Licencia: [MIT](./LICENSE). Se conserva el aviso de copyright del autor original.

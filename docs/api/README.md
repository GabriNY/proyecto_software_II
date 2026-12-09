# E-Shop REST API — Swagger y OpenAPI

Proyecto final de Ingeniería de Software II — UCSP. Issue [#62](https://github.com/GabriNY/proyecto_software_II/issues/62).

## Índice

- [Configuración y alcance](#configuración-y-alcance)
- [Ejecución local](#ejecución-local)
- [Autenticación JWT](#autenticación-jwt)
- [Operaciones REST](#operaciones-rest)
- [Modelos de datos](#modelos-de-datos)
- [Exportación de OpenAPI](#exportación-de-openapi)
- [Validación y evidencias](#validación-y-evidencias)
- [Limitaciones y seguimiento](#limitaciones-y-seguimiento)
- [Integración posterior con CI](#integración-posterior-con-ci)

## Configuración y alcance

| Elemento | Valor |
|---|---|
| Spring Boot | 4.1.1 |
| Java | 21 |
| Maven Wrapper | 3.9.16 |
| Springdoc OpenAPI | 3.1.1 |
| OpenAPI | 3.1.0 |
| Versión de la API | 1.0 |
| URL base | `http://localhost:8080/api` |
| Operaciones | 20 (18 rutas distintas) |
| Seguridad declarada | 15 operaciones JWT Bearer, 5 públicas |
| Esquemas | 14 |

La referencia principal es el [contrato exportado](openapi.json), obtenido del backend en ejecución. La documentación se genera a partir de los controladores y las anotaciones OpenAPI. El esquema `bearerAuth` se registra mediante `OpenApiConfig.java`; la seguridad efectiva se aplica en `SpringSecurityConfig.java` y el filtro JWT. Declarar un candado en Swagger no concede ni impone por sí mismo permisos.

## Ejecución local

Requisitos: Docker Engine y Docker Compose; Java 21 y Maven Wrapper si se compila o prueba fuera de Docker. Desde la raíz del repositorio:

```bash
docker compose up -d --build db backend
docker compose ps
docker compose logs --tail=80 backend
```

Ejecutar exclusivamente con una base de datos de pruebas: Hibernate puede recrear las tablas al arrancar. No es necesario iniciar Angular para consultar Swagger.

| Recurso | Dirección |
|---|---|
| Swagger UI | <http://localhost:8080/api/swagger-ui/index.html> |
| OpenAPI JSON | <http://localhost:8080/api/v3/api-docs> |
| OpenAPI YAML | <http://localhost:8080/api/v3/api-docs.yaml> |

Para iniciar también el frontend: `docker compose up -d --build` desde la raíz. El frontend se publica en `http://localhost` según la configuración de Docker del proyecto.

## Autenticación JWT

1. Abrir Swagger UI y ejecutar `POST /login` con una cuenta de pruebas existente. El cuerpo contiene `username` y `password`. Usar las credenciales de prueba locales, no datos de producción.
2. En **Server response → Response body**, copiar el valor real de `token` de la respuesta HTTP 200, no el texto `string` de Example Value.
3. Pulsar **Authorize**, pegar solamente el JWT (sin `Bearer`, comillas ni espacios), pulsar **Authorize** y **Close**.
4. Ejecutar una operación privada compatible con el rol, por ejemplo `GET /cart` con `CUSTOMER`.
5. Pulsar **Logout** al finalizar. Si el JWT caduca, iniciar sesión nuevamente.

El cliente envía `Authorization: Bearer <JWT>` en las operaciones protegidas. No publicar tokens ni contraseñas en evidencias o commits.

Ejemplo de comprobación desde Windows PowerShell, desde una instancia local de pruebas:

```powershell
$credentials = Get-Credential -Message "Usuario de pruebas"
$body = @{username=$credentials.UserName; password=$credentials.GetNetworkCredential().Password} | ConvertTo-Json
$login = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/login" -ContentType "application/json" -Body $body
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/cart" -Headers @{Authorization="Bearer $($login.token)"}
Remove-Variable -Name credentials,body,login -ErrorAction SilentlyContinue
```

## Operaciones REST

Todas las rutas de las siguientes tablas son relativas al prefijo `/api`. Los códigos son los **declarados en el OpenAPI exportado**, no una afirmación de que todos los escenarios hayan sido ejecutados. Los cuerpos y respuestas complejos se describen en la sección de modelos y en el JSON.

La paginación de entrada empieza en 1. `page` y `size` son parámetros de consulta opcionales con valores predeterminados. Los identificadores de ruta son obligatorios. Las solicitudes con cuerpo usan JSON.

### Usuarios y autenticación

Registro, inicio de sesión y gestión del perfil.

| Método y ruta | Propósito | Acceso | Parámetros | Cuerpo | Respuesta 200 | Otros códigos |
|---|---|---|---|---|---|---|
| `POST /login` | Iniciar sesión | Público | — | LoginForm | JwtResponse | 401 |
| `POST /register` | Registrar usuario | Público | — | User | User | 400 |
| `PUT /profile` | Actualizar perfil | JWT; perfil propio | — | User | User | 400, 401 |
| `GET /profile/{email}` | Consultar perfil | JWT; perfil propio | `email`: string, path | — | User | 400, 401 |

### Productos

Consulta del catálogo y administración de productos.

| Método y ruta | Propósito | Acceso | Parámetros | Cuerpo | Respuesta 200 | Otros códigos |
|---|---|---|---|---|---|---|
| `GET /product` | Listar productos | Público | `page`: integer (int32), query, pred. 1; `size`: integer (int32), query, pred. 3 | — | PageProductInfo | 400 |
| `GET /product/{productId}` | Consultar producto | Público | `productId`: string, path | — | ProductInfo | — |
| `POST /seller/product/new` | Crear producto | MANAGER | — | ProductRequest | ProductInfo | 400, 401, 403 |
| `PUT /seller/product/{id}/edit` | Editar producto | EMPLOYEE o MANAGER | `id`: string, path | ProductRequest | ProductInfo | 400, 401, 403 |
| `DELETE /seller/product/{id}/delete` | Eliminar producto | MANAGER | `id`: string, path | — | Sin cuerpo | 401, 403 |

### Categorías

Consulta de categorías y sus productos paginados.

| Método y ruta | Propósito | Acceso | Parámetros | Cuerpo | Respuesta 200 | Otros códigos |
|---|---|---|---|---|---|---|
| `GET /category/{type}` | Consultar categoría | Público | `type`: integer (int32), path; `page`: integer (int32), query, pred. 1; `size`: integer (int32), query, pred. 3 | — | CategoryPage | 400 |

### Carrito

Gestión del carrito del cliente autenticado.

| Método y ruta | Propósito | Acceso | Parámetros | Cuerpo | Respuesta 200 | Otros códigos |
|---|---|---|---|---|---|---|
| `GET /cart` | Consultar carrito | CUSTOMER | — | — | Cart | 401, 403 |
| `POST /cart` | Combinar carrito | CUSTOMER | — | ProductInOrder[] | Cart | 400, 401, 403 |
| `POST /cart/add` | Añadir producto al carrito | CUSTOMER | — | ItemForm | boolean | 401, 403 |
| `PUT /cart/{itemId}` | Modificar cantidad | CUSTOMER | `itemId`: string, path | integer (int32) | ProductInOrder | 400, 401, 403 |
| `DELETE /cart/{itemId}` | Eliminar elemento del carrito | CUSTOMER | `itemId`: string, path | — | Sin cuerpo | 401, 403 |
| `POST /cart/checkout` | Confirmar compra | CUSTOMER | — | — | Sin cuerpo | 401, 403 |

### Pedidos

Consulta, cancelación y finalización de pedidos.

| Método y ruta | Propósito | Acceso | Parámetros | Cuerpo | Respuesta 200 | Otros códigos |
|---|---|---|---|---|---|---|
| `GET /order` | Listar pedidos | JWT; cliente: pedidos propios | `page`: integer (int32), query, pred. 1; `size`: integer (int32), query, pred. 10 | — | PageOrderMain | 400, 401 |
| `GET /order/{id}` | Consultar pedido | JWT; cliente: pedido propio | `id`: integer (int64), path | — | OrderMain | 400, 401 |
| `PATCH /order/cancel/{id}` | Cancelar pedido | JWT; cliente: pedido propio | `id`: integer (int64), path | — | OrderMain | 400, 401 |
| `PATCH /order/finish/{id}` | Finalizar pedido | EMPLOYEE o MANAGER | `id`: integer (int64), path | — | OrderMain | 400, 401, 403 |

### Significado de los códigos de respuesta

| Código | Interpretación en el contrato |
|---|---|
| 200 | Operación exitosa a nivel HTTP. `POST /cart/add` puede retornar `false` aun con HTTP 200; validar el valor de negocio. |
| 400 | Datos inválidos, error de registro/actualización, perfil ajeno, ID de producto diferente o error de combinación, según la operación. |
| 401 | Credenciales rechazadas, autenticación requerida o rechazo explícito del controlador en consultas/cancelaciones de pedidos ajenos. |
| 403 | Rol insuficiente declarado en las operaciones con restricciones específicas. Pendiente de comprobación HTTP con un rol distinto. |

Los detalles por operación y sus esquemas se encuentran en [openapi.json](openapi.json). Los endpoints de creación devuelven 200, no 201, y los de eliminación descritos sin cuerpo devuelven 200, no 204.

## Modelos de datos

Los siguientes 14 esquemas se extraen del contrato generado. Los campos requeridos y restricciones se presentan tal como aparecen en el JSON; esto no implica que todas las restricciones hayan sido probadas ni que cada campo sea obligatorio en todos los contextos.

### `ProductRequest`

Modelo de entrada incorporado por el PR #66 para crear y editar productos. La respuesta sigue siendo `ProductInfo`.

| Campo | Tipo | Requerido en OpenAPI | Restricción |
|---|---|---|---|
| `productId` | string | No | El ID de edición debe coincidir con la ruta. |
| `productName` | string | Sí | — |
| `productPrice` | number | Sí | — |
| `productStock` | integer (int32) | Sí | mínimo 0 |
| `productDescription` | string | No | — |
| `productIcon` | string | No | — |
| `productStatus` | integer (int32) | No | El servicio valida el estado. |
| `categoryType` | integer (int32) | No | El servicio comprueba que exista la categoría. |

### `ProductInfo`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `productId` | string | No | — |
| `productName` | string | Sí | — |
| `productPrice` | number | Sí | — |
| `productStock` | integer (int32) | Sí | mínimo: 0 |
| `productDescription` | string | No | — |
| `productIcon` | string | No | — |
| `productStatus` | integer (int32) | No | — |
| `categoryType` | integer (int32) | No | — |
| `createTime` | string (date-time) | No | — |
| `updateTime` | string (date-time) | No | — |

### `User`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `id` | integer (int64) | No | — |
| `email` | string | Sí | longitud mínima: 1 |
| `password` | string | Sí | longitud mínima: 3; longitud máxima: 2147483647 |
| `name` | string | Sí | longitud mínima: 1 |
| `phone` | string | Sí | longitud mínima: 1 |
| `address` | string | Sí | longitud mínima: 1 |
| `active` | boolean | Sí | — |
| `role` | string | Sí | longitud mínima: 1 |

### `ProductInOrder`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `id` | integer (int64) | No | — |
| `productId` | string | Sí | longitud mínima: 1 |
| `productName` | string | Sí | longitud mínima: 1 |
| `productDescription` | string | Sí | — |
| `productIcon` | string | No | — |
| `categoryType` | integer (int32) | Sí | — |
| `productPrice` | number | Sí | — |
| `productStock` | integer (int32) | No | mínimo: 0 |
| `count` | integer (int32) | No | mínimo: 1 |

### `LoginForm`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `username` | string | Sí | longitud mínima: 1 |
| `password` | string | Sí | longitud mínima: 1 |

### `JwtResponse`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `token` | string | No | — |
| `type` | string | No | — |
| `account` | string | No | — |
| `name` | string | No | — |
| `role` | string | No | — |

### `Cart`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `cartId` | integer (int64) | Sí | — |
| `products` | ProductInOrder[] | No | elementos únicos: True |

### `ItemForm`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `quantity` | integer (int32) | No | mínimo: 1 |
| `productId` | string | Sí | longitud mínima: 1 |

### `OrderMain`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `orderId` | integer (int64) | Sí | — |
| `products` | ProductInOrder[] | No | elementos únicos: True |
| `buyerEmail` | string | Sí | longitud mínima: 1 |
| `buyerName` | string | Sí | longitud mínima: 1 |
| `buyerPhone` | string | Sí | longitud mínima: 1 |
| `buyerAddress` | string | Sí | longitud mínima: 1 |
| `orderAmount` | number | Sí | — |
| `orderStatus` | integer (int32) | Sí | — |
| `createTime` | string (date-time) | No | — |
| `updateTime` | string (date-time) | No | — |

### `PageProductInfo`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `totalPages` | integer (int32) | No | — |
| `totalElements` | integer (int64) | No | — |
| `size` | integer (int32) | No | — |
| `content` | ProductInfo[] | No | — |
| `number` | integer (int32) | No | — |
| `sort` | SortObject | No | — |
| `pageable` | PageableObject | No | — |
| `numberOfElements` | integer (int32) | No | — |
| `first` | boolean | No | — |
| `last` | boolean | No | — |
| `empty` | boolean | No | — |

### `PageableObject`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `offset` | integer (int64) | No | — |
| `paged` | boolean | No | — |
| `pageNumber` | integer (int32) | No | — |
| `pageSize` | integer (int32) | No | — |
| `sort` | SortObject | No | — |
| `unpaged` | boolean | No | — |

### `SortObject`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `empty` | boolean | No | — |
| `sorted` | boolean | No | — |
| `unsorted` | boolean | No | — |

### `PageOrderMain`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `totalPages` | integer (int32) | No | — |
| `totalElements` | integer (int64) | No | — |
| `size` | integer (int32) | No | — |
| `content` | OrderMain[] | No | — |
| `number` | integer (int32) | No | — |
| `sort` | SortObject | No | — |
| `pageable` | PageableObject | No | — |
| `numberOfElements` | integer (int32) | No | — |
| `first` | boolean | No | — |
| `last` | boolean | No | — |
| `empty` | boolean | No | — |

### `CategoryPage`

| Campo | Tipo | Requerido según esquema | Restricciones declaradas |
|---|---|---|---|
| `category` | string | No | — |
| `page` | PageProductInfo | No | — |

## Exportación de OpenAPI

Con el backend en ejecución, desde la raíz del repositorio, en Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force docs/api
Invoke-WebRequest -UseBasicParsing -Uri "http://localhost:8080/api/v3/api-docs" -OutFile "docs/api/openapi.json"
$spec = Get-Content docs/api/openapi.json -Raw -Encoding UTF8 | ConvertFrom-Json
$operations = foreach ($path in $spec.paths.PSObject.Properties) { foreach ($method in $path.Value.PSObject.Properties) { if ($method.Name -in @('get','post','put','delete','patch')) { [PSCustomObject]@{Method=$method.Name;Path=$path.Name;JWT=[bool]($method.Value.security | Where-Object { $_.PSObject.Properties.Name -contains 'bearerAuth' })} } } }
$spec.openapi
$operations.Count
($operations | Where-Object { $_.JWT }).Count
```

Resultados de referencia: `3.1.0`, `20`, `15`. En Linux/macOS puede usarse `curl --fail --silent --show-error http://localhost:8080/api/v3/api-docs -o docs/api/openapi.json`. Regenerar el archivo después de modificar el contrato; no editar manualmente el JSON para simular un comportamiento que no existe.

## Validación y evidencias

La implementación se verificó localmente el 8 de diciembre de 2026 (hora de Perú).

| Validación | Resultado observado |
|---|---|
| `mvnw.cmd clean verify` después de documentar los controladores | 124 pruebas, 0 fallos, 0 errores, 0 omitidas; BUILD SUCCESS |
| Swagger UI y contrato JSON | Accesibles en Docker |
| Inventario OpenAPI | 20 operaciones; 15 con requisito JWT |
| `GET /product?page=1&size=3` sin JWT | HTTP 200 |
| `POST /login` con credenciales incorrectas | HTTP 401 |
| `POST /login` con cuenta de cliente de pruebas | HTTP 200 |
| `GET /cart` sin JWT | HTTP 401, sin cuerpo |
| `GET /cart` con token inválido | HTTP 401 |
| `GET /cart` con JWT válido desde PowerShell | Carrito devuelto correctamente |
| `GET /cart` con JWT válido desde Swagger | HTTP 200, carrito devuelto |

Evidencias reales, con información de autenticación y rutas locales ocultadas cuando correspondía:

| Archivo | Evidencia |
|---|---|
| [01-swagger-ui.png](evidencias/01-swagger-ui.png) | Interfaz de Swagger y módulos documentados |
| [02-endpoint-documentado.png](evidencias/02-endpoint-documentado.png) | Descripción y parámetros de GET /product |
| [03-login-exitoso.png](evidencias/03-login-exitoso.png) | Inicio de sesión HTTP 200; credenciales y cuerpo de autenticación censurados |
| [04-carrito-sin-jwt.png](evidencias/04-carrito-sin-jwt.png) | Acceso privado rechazado con HTTP 401 |
| [05-carrito-con-jwt.png](evidencias/05-carrito-con-jwt.png) | Acceso autenticado HTTP 200; encabezado de autorización censurado |
| [06-maven-tests.png](evidencias/06-maven-tests.png) | 124 pruebas y BUILD SUCCESS; rutas locales ocultadas |
| [07-inventario-endpoints.png](evidencias/07-inventario-endpoints.png) | Tabla de las 20 operaciones y sus requisitos de JWT (recorte) |

Las imágenes reflejan las pruebas realizadas; no se consideran resultados de Newman ni OWASP ZAP.

## Limitaciones y seguimiento

- La documentación no equivale a pruebas exhaustivas. Faltan comprobar los casos negativos de negocio, roles distintos y propiedad de pedidos, tiempos de respuesta y esquemas sobre HTTP.
- Algunos errores 401/403 declaran un cuerpo genérico de texto en el contrato. En la prueba de `GET /cart` sin JWT se observó HTTP 401 sin cuerpo. Ajustar las anotaciones después de confirmar el comportamiento del manejador de autenticación y acceso denegado; regenerar el JSON.
- El esquema `User`, compartido por solicitudes y respuestas, incluye `password`. Esto no demuestra por sí solo que la API lo exponga. Verificar la serialización real sin imprimir el valor; si existe exposición, registrar un defecto de seguridad y corregirlo en una rama independiente.
- En edición de producto, el controlador puede devolver un `BindingResult` o un texto ante errores 400; el esquema JSON de esa respuesta declara `string`. Verificar la serialización real y ajustar el contrato.
- Los casos de recursos inexistentes y otros errores de servicios no están exhaustivamente representados en el contrato actual. No asumir 404 u otros códigos sin verificar.
- El servidor exportado apunta a localhost; los consumidores de CI o Docker deben utilizar la dirección del backend que sea accesible desde su entorno de ejecución.
- Las cuentas y datos de demostración son exclusivamente para un entorno de pruebas autorizado.

## Integración posterior con CI

El contrato OpenAPI puede importarse como referencia en Postman y en OWASP ZAP. Esta implementación no introduce etapas de Jenkins ni sustituye las pruebas HTTP automatizadas.

Para validar el backend con Maven:

```bash
cd backend
./mvnw clean verify
```

En Windows: `cd backend` y `.\mvnw.cmd clean verify`.

Los pasos de Newman y ZAP se documentarán en sus respectivas tareas, con reportes y comandos reproducibles para el pipeline. Mantener las credenciales fuera del repositorio y ejecutar los análisis únicamente contra la instancia local de pruebas autorizada.

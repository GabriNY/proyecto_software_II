# E-Shop — Pruebas automatizadas de API (Issue #67)

Pruebas HTTP de la aplicación desplegada, independientes de las pruebas JUnit/Mockito del backend. Newman 6.2.1 ejecuta una colección Postman v2.1. No se necesita instalar la aplicación gráfica de Postman. El contrato de referencia es [OpenAPI 3.1](../docs/api/openapi.json), actualizado después del PR #66 (`ProductRequest`).

## Requisitos y alcance

- Node.js 22 (probado el runner con 22.16.0; equipo local 22.23.2), npm 10 y Docker Compose.
- API local de pruebas, `http://localhost:8080/api`. El runner solo acepta hosts loopback y no sigue redirecciones.
- Las cuentas de prueba `customer1@email.com`, `manager1@email.com`, `employee1@email.com` de `import.sql`. Sus contraseñas se suministran mediante entrada oculta o variables de entorno; nunca se incluyen en la colección.
- Base de datos desechable con datos precargados. Hibernate usa `ddl-auto: create`; **no ejecutar contra información importante ni contra producción**. No ejecutar simultáneamente Selenium, JMeter, ZAP u otra suite de escritura contra la misma instancia.
- La suite funcional crea un usuario y producto de identificador aleatorio por ejecución, actualiza su perfil, realiza dos compras, cancela/finaliza los pedidos generados y elimina el producto temporal. Las pruebas de propiedad utilizan pedidos existentes de las cuentas precargadas solo en consultas y en solicitudes que deben rechazarse. No se modifica intencionalmente el stock de los productos precargados. Los usuarios y pedidos temporales permanecen: no existe un endpoint para eliminarlos. Reiniciar el backend de pruebas (solo si la configuración sigue recreando el esquema) antes de repetir o para limpiar completamente; no usar `down -v` sobre una base que deba conservarse.

## Ejecutar en Windows

Desde la raíz, si el backend no está ya disponible:

```powershell
docker compose up -d --build db backend
Invoke-WebRequest -UseBasicParsing 'http://localhost:8080/api/product?page=1&size=3'
```

Esperar HTTP 200 antes de las pruebas. Luego:

```powershell
cd api-tests
npm.cmd ci
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run-tests.ps1 -Suite functional
```

El script pide las tres contraseñas de prueba si no están en el entorno. `Bypass` se aplica solo al proceso hijo que ejecuta el script local, no modifica las políticas permanentes. Leer el script antes de usarlo. Verificar `$LASTEXITCODE` inmediatamente después de ejecutarlo. Para comprobar seguridad por separado (no necesita contraseñas precargadas):

```powershell
npm.cmd run test:security
```

Para ejecutar ambas suites como una única prueba de aceptación:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\run-tests.ps1 -Suite all
```

`npm.cmd test` también ejecuta ambas si las variables de contraseña están suministradas. Para abrir los reportes, por ejemplo:

```powershell
Start-Process .\reports\functional.html
Start-Process .\reports\security.html
```

## Linux/macOS

Desde `api-tests`, ejecutar `npm ci` y `bash run-tests.sh functional`, `npm run test:security` o `bash run-tests.sh all`. El script pide credenciales en terminal interactiva o utiliza el entorno. En CI, usar `npm test` con las variables de entorno provistas por el gestor de credenciales.

## Variables

| Nombre de entorno del proceso | Uso |
|---|---|
| `ESHOP_BASE_URL` | URL local de la API, por defecto `http://localhost:8080/api` |
| `ESHOP_MAX_MS` | Umbral por solicitud, por defecto 2000 ms (entero positivo hasta 60000) |
| `ESHOP_CUSTOMER_PASSWORD` | Contraseña de cliente precargado |
| `ESHOP_MANAGER_PASSWORD` | Contraseña de administrador precargado |
| `ESHOP_EMPLOYEE_PASSWORD` | Contraseña de empleado precargado |

Los JWT se obtienen mediante `/login` en cada ejecución. Las variables `token_*` y las credenciales de usuarios nuevos solo viven en memoria durante Newman. No se exporta el entorno final. El umbral de 2000 ms detecta regresiones groseras en un entorno local, no es un SLA ni una prueba de carga; JMeter cubre rendimiento concurrente. El umbral puede cambiarse explícitamente según el agente Jenkins y debe registrarse con los resultados.

Para usar Postman gráfico, importar los dos JSON, seleccionar el entorno local y rellenar las tres contraseñas solo en valores locales (no sincronizarlos ni exportarlos). Dejar vacías las variables generadas y tokens antes de cada ejecución de una carpeta completa. Ejecutar `Funcional` o `Seguridad` en orden, no las solicitudes individuales que dependan de otras. El runner CLI es el método recomendado para reportes seguros.

## Cobertura

| Grupo | Solicitudes |
|---|---:|
| Usuarios y autenticación | 12 |
| Productos | 11 |
| Categorías | 3 |
| Carrito | 10 |
| Pedidos | 17 |
| Limpieza y eliminación | 6 |
| Seguridad: no exponer contraseñas | 4 |
| **Total** | **63** |

Las 20 operaciones del contrato se ejercitan. Cada solicitud valida HTTP y tiempo; las respuestas de negocio incluyen comprobaciones de estructura/tipos y valores concretos. Se comprueba el perfil propio/ajeno, roles, JWT ausente/inválido, paginación, duplicados, cantidades, precio, total de pedido, stock al cancelar y estados `0` nuevo, `1` finalizado, `2` cancelado. `PUT /cart/{itemId}` usa un entero JSON y `itemId` es el `productId`. Se envía un arreglo de `ProductInOrder` en `POST /cart`. Las comprobaciones de esquema son parciales, enfocadas en campos críticos; no se realiza validación JSON Schema exhaustiva del OpenAPI 3.1. Los códigos 403 y otros casos todavía no verificados en el backend real son expectativas contractuales, no resultados observados.

## Reportes y seguridad

`reports/{all,functional,security}.xml` (JUnit) y `.html` se generan automáticamente. Se registran nombres estáticos de casos, HTTP, tiempos, conteo y fallos sin guardar tokens, contraseñas, cabeceras ni cuerpos HTTP. Newman se utiliza mediante su API programática y se generan reportes minimizados propios; `newman-reporter-htmlextra` se conserva en el lockfile previamente instalado, pero no se invoca, para evitar que un HTML detallado exporte credenciales. No usar `--suppress-exit-code`, ni publicar archivos de entorno o reportes crudos de Newman. `reports/` y `node_modules/` están excluidos de Git. Guardar como evidencias capturas del resumen o copias revisadas de los reportes minimizados.

Códigos de salida: 0 = todas las solicitudes y verificaciones aprobadas; 1 = fallo Newman, aserción o cobertura de ejecución incompleta; 2 = configuración incorrecta. No se ocultan los fallos de seguridad. La suite `Seguridad` comprueba que registro, perfil y actualización no exponen el atributo `password` (ni hash); se espera que detecte un problema en el código actual, pero solo la ejecución real lo confirma. No debe alterarse la aserción para conseguir un resultado verde. Registrar un Issue `bug` si se confirma y corregir en otra rama. También se observa que `UserServiceImpl.save` recibe un `User` con rol definido por el cliente y `CartServiceImpl.mergeLocalCart` acepta datos de producto del cuerpo: revisar autorización de registro e integridad de precios en pruebas de seguridad posteriores. Son observaciones de código, no ataques ejecutados ni vulnerabilidades verificadas.

El contrato de Swagger declara contenido genérico para ciertos 401: `GET /cart` y otros rechazos por falta de JWT se validan sin cuerpo, de acuerdo con `JwtEntryPoint`. El JSON actualizado se conserva tal cual lo generó la aplicación; los ajustes del contrato de error se deben realizar en las anotaciones, regenerar el JSON y vincular al Issue correspondiente. El comportamiento de errores de los servicios y los esquemas genéricos de `BindingResult` no se considera verificado exhaustivamente.

## Jenkins — enviar al responsable del pipeline

El `Jenkinsfile` actual utiliza agente Windows, `bat`, `docker compose -p eshop-ci` y una etapa de disponibilidad. Agregar la siguiente etapa **después de verificar disponibilidad (etapa 7) y antes de Selenium**, sin modificar otras etapas. Node.js y npm deben estar en el PATH del usuario/agente Jenkins; `localhost:8080` debe resolver a la instancia desplegada por ese agente. Crear tres credenciales Jenkins de tipo **Secret text**, con los valores de las contraseñas de las cuentas de prueba (los IDs siguientes son propuestos y deben coincidir con la configuración real). Asegurar que el proyecto Docker local manual no esté ocupando 8080/80 en el mismo host.

```groovy
stage('Pruebas automatizadas de API (Newman)') {
    steps {
        dir('api-tests') {
            bat 'npm.cmd ci'
            withCredentials([
                string(credentialsId: 'eshop-customer-test-password', variable: 'ESHOP_CUSTOMER_PASSWORD'),
                string(credentialsId: 'eshop-manager-test-password', variable: 'ESHOP_MANAGER_PASSWORD'),
                string(credentialsId: 'eshop-employee-test-password', variable: 'ESHOP_EMPLOYEE_PASSWORD')
            ]) {
                bat 'npm.cmd test'
            }
        }
    }
    post {
        always {
            archiveArtifacts artifacts: 'api-tests/reports/all.html', allowEmptyArchive: true
            junit testResults: 'api-tests/reports/all.xml', allowEmptyResults: false
        }
    }
}
```

No se modifica el Jenkinsfile en esta rama. La ejecución completa falla si existen hallazgos o pruebas funcionales fallidas. Los reportes se archivan aun en fallo. Si el equipo decide continuar otras etapas para recopilar evidencias, puede usar `catchError(buildResult: 'FAILURE', stageResult: 'FAILURE')` alrededor de la ejecución, sin convertir el fallo en éxito. No utilizar credenciales de producción. El responsable de CI debe probar el pipeline y conservar la evidencia de ejecución real (consola, JUnit, HTML y resultado). Antes de la corrida final se requiere un entorno limpio y una sola ejecución a la vez; la configuración `disableConcurrentBuilds()` ayuda en Jenkins, pero no evita ejecuciones externas.

## Trazabilidad

Issue #67; rama `feature/api-tests`. El PR #65 aportó Swagger; PR #66 cambió el DTO de productos y la configuración CI. La colección se construyó a partir del ZIP del repositorio y el contrato actualizado. Pruebas estáticas y simulación no equivalen a ejecución real contra E-Shop: conservar resultados efectivos, abrir Issues por defectos y registrar el número de build Jenkins cuando corresponda.

## Corrección de seguridad — Issue #68

Durante la ejecución inicial de las pruebas automatizadas se detectó que los endpoints de registro, consulta de perfil y actualización de perfil exponían el atributo `password` en sus respuestas JSON.

Se registró el defecto en el Issue #68 y se implementó una corrección independiente mediante `@JsonProperty(access = JsonProperty.Access.WRITE_ONLY)` en la entidad User.

También se documentó el atributo como de solo escritura mediante `@Schema(accessMode = Schema.AccessMode.WRITE_ONLY)` y se eliminó la contraseña de la representación textual del usuario.

### Resultados antes y después

| Indicador | Antes | Después |
|---|---:|---:|
| Solicitudes HTTP | 63 | 63 |
| Verificaciones funcionales exitosas | 212/212 | 212/212 |
| Verificaciones de seguridad exitosas | 17/20 | 20/20 |
| Verificaciones totales exitosas | 229/232 | 232/232 |
| Fallos | 3 | 0 |

Después de la corrección también se ejecutaron satisfactoriamente las 126 pruebas existentes del backend mediante Maven.

Las verificaciones Newman se mantuvieron sin modificaciones, demostrando que la corrección elimina el defecto detectado sin introducir regresiones en la suite.

### Evidencias

- [Reporte funcional inicial](evidencias/01-functional.html)
- [Reporte de seguridad antes de la corrección](evidencias/02-security-before-fix.html)
- [Reporte de seguridad después de la corrección](evidencias/03-security-after-fix.html)
- [Reporte funcional después de la corrección](evidencias/04-functional-after-fix.html)

## Prueba de regresión de categorías — Issue #73

Durante el análisis de seguridad con OWASP ZAP se detectó que consultar una categoría inexistente provocaba una respuesta HTTP 500.

Se corrigió el controlador para devolver HTTP 404 y se incorporó una solicitud de regresión en la colección Postman.

La nueva solicitud verifica:

- Código HTTP 404.
- Ausencia de trazas y determinados detalles internos.
- Tiempo de respuesta inferior al umbral configurable de 2000 ms.

### Resultados actualizados

| Suite | Solicitudes | Verificaciones | Fallos |
|---|---:|---:|---:|
| Funcional | 60 | 215 | 0 |
| Seguridad | 4 | 20 | 0 |
| Total | 64 | 235 | 0 |

Las 235 verificaciones se ejecutaron satisfactoriamente contra el backend real.

Adicionalmente, las 127 pruebas Java finalizaron sin fallos, errores ni pruebas omitidas.

### Evidencias

- [Reporte funcional posterior a la corrección](evidencias/05-functional-after-category-fix.html)
- [Reporte de regresión de seguridad](evidencias/06-security-regression.html)
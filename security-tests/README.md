# OWASP ZAP — E-Shop (Issue #71)

## Objetivo y alcance

Análisis DAST automatizado de la instancia Docker local de pruebas, nunca de producción o servicios externos. ZAP 2.17.1 fue la versión observada en el análisis inicial. El runner usa Node.js 22+ (sin dependencias npm), Docker y los scripts oficiales `zap-api-scan.py` y `zap-baseline.py`. No modifica Jenkinsfile ni código de la aplicación. Ejecutar en exclusividad, con datos desechables: incluso la importación OpenAPI en modo `-S` puede emitir POST/PUT/PATCH/DELETE. No ejecutar en paralelo con Newman/Selenium/JMeter ni contra datos reales. El modo activo no está habilitado en esta entrega.

- API: descarga el contrato vivo desde `http://127.0.0.1:8080/api/v3/api-docs`, verifica su título y sustituye el servidor por `http://host.docker.internal:8080/api`; rechaza referencias externas, servidores alternativos y callbacks. Importa una copia local del contrato.
- Frontend: baseline con spider tradicional de un minuto en `http://host.docker.internal`. No se habilita spider moderno ni rastreo activo de terceros. El objetivo es fijo; no hay opción para introducir URL arbitraria. Para aislamiento de red estricto, emplear además un entorno Docker desechable sin salida externa.
- API autenticada opcional: obtiene un JWT de CUSTOMER mediante el login local, verifica una consulta al carrito y añade el header solo al sitio del backend. Importa siete operaciones GET de una copia del contrato con ejemplos de los datos iniciales. No demuestra que todas las operaciones autenticadas hayan devuelto 2xx; revisar los reportes y los 401/403. Las operaciones de escritura autenticadas y otros roles están cubiertos por Newman, no por este scan. No se usa un token de administrador para el escaneo. No se desactiva Spring Security.

## Ejecución en Windows (raíz del repositorio)

```powershell
docker compose up -d --build db backend frontend
docker compose ps
docker pull ghcr.io/zaproxy/zaproxy:stable
node security-tests/run-zap.js --authorized-local
$LASTEXITCODE
```

Comprobar disponibilidad de frontend y contrato antes de ejecutar. Alternativa: `powershell.exe -NoProfile -ExecutionPolicy Bypass -File security-tests/run-zap.ps1 -AuthorizedLocal`.

Para repetir con la misma imagen, fijar el RepoDigest real obtenido mediante `docker image inspect ghcr.io/zaproxy/zaproxy:stable --format '{{index .RepoDigests 0}}'` en `ESHOP_ZAP_IMAGE`. El runner registra el ID y los digests en summary.json y usa ese ID para todos los scans de una ejecución. La imagen debe existir localmente; no se descarga automáticamente.

### JWT opcional

```powershell
$cred = Get-Credential -UserName 'customer1@email.com' -Message 'Cuenta CUSTOMER del entorno local'
$env:ESHOP_CUSTOMER_EMAIL = $cred.UserName
$env:ESHOP_CUSTOMER_PASSWORD = $cred.GetNetworkCredential().Password
try {
    node security-tests/run-zap.js --authorized-local --authenticated
    $zapExit = $LASTEXITCODE
} finally {
    Remove-Item Env:ESHOP_CUSTOMER_PASSWORD,Env:ESHOP_CUSTOMER_EMAIL -ErrorAction SilentlyContinue
    Remove-Variable cred -ErrorAction SilentlyContinue
}
$zapExit
```

No imprimir el JWT ni subir la especificación autenticada ni los reportes crudos. Se pasa el header al contenedor mediante variables de entorno, no mediante argumentos con el valor literal. Un administrador del host Docker puede inspeccionar variables de contenedores activos; usar una cuenta de pruebas y agente confiable. El proceso del scan autenticado no imprime la salida cruda.

## Linux

`bash security-tests/run-zap.sh --authorized-local` (opcional `--authenticated` con variables inyectadas por el gestor de secretos). El runner añade `host.docker.internal:host-gateway` en Linux. Requiere Docker moderno, puertos locales publicados, Node 22+ y permisos de escritura de la carpeta `security-tests/reports` para el usuario `zap` dentro del contenedor (configurar grupo/ACL según UID de la imagen; no abrir permisos globales). Si el agente Docker es remoto o corre dentro de otro contenedor, adaptar la red en una revisión separada; este runner supone Docker local.

## Reportes y política

`reports/` está ignorado por Git. Cada ejecución reemplaza sus reportes previos: conservar evidencias revisadas por separado. Se generan `zap-api.html/json`, `zap-frontend.html/json`, opcionalmente `zap-api-auth.html/json`, y `summary.html/json` minimizados (nombres, IDs, riesgo, confianza y recuentos; sin cuerpos, evidencia, URLs de instancias ni cabeceras). No publicar reportes crudos sin revisión.

Las reglas suministradas se mantienen WARN salvo 20020 (tecnología con vulnerabilidades conocidas), que pasa a FAIL en ambos archivos. No se usa IGNORE, -I ni supresión de códigos de salida. Adicionalmente, cualquier alerta de riesgo alto en el JSON se convierte en fallo de política. Los códigos ZAP individuales se conservan en summary.json. Si falta un reporte válido, aparece otro sitio o Docker falla, el runner devuelve error 3. Precedencia global: 3 > 1 > 2 > 0. Los niveles de riesgo y las decisiones WARN/FAIL son conceptos diferentes.

| Código | Jenkins | Significado |
|---|---|---|
| 0 | SUCCESS | Sin FAIL ni WARN según política |
| 1 | FAILURE | Regla FAIL o riesgo alto |
| 2 | UNSTABLE | Advertencias sin FAIL |
| 3 | FAILURE | Error de ejecución/validación |

## Jenkins (propuesta para el responsable)

Ejecutar tras disponibilidad, preferiblemente al final de las pruebas HTTP (después de Newman/Selenium/JMeter y antes de apagar Docker). No ejecutar en paralelo. El agente Windows necesita Node 22+, Docker local e imagen descargada. Usar el digest registrado para reproducibilidad y ajustar las credenciales al almacén Jenkins. Ejemplo sin JWT, compatible con el Jenkinsfile Windows revisado:

```groovy
stage('Pruebas de seguridad OWASP ZAP') {
    steps {
        bat 'docker pull ghcr.io/zaproxy/zaproxy:stable'
        script {
            int rc = bat(returnStatus: true, script: 'node security-tests/run-zap.js --authorized-local')
            if (rc == 2) {
                unstable('OWASP ZAP: advertencias pendientes')
            } else if (rc != 0) {
                error("OWASP ZAP: código ${rc}")
            }
        }
    }
    post {
        always {
            archiveArtifacts artifacts: 'security-tests/reports/summary.html,security-tests/reports/summary.json', allowEmptyArchive: true
        }
    }
}
```

Para incluir JWT, envolver la invocación `bat` en `withCredentials([string(credentialsId: 'eshop-customer-test-password', variable: 'ESHOP_CUSTOMER_PASSWORD')])` y añadir `--authenticated`. El email por defecto corresponde a la cuenta sembrada; configurar `ESHOP_CUSTOMER_EMAIL` si cambia. Los reportes crudos permanecen locales y deben protegerse/borrarse según política del equipo. Si se necesita publicar el HTML/JSON original, revisar antes su contenido y controlar accesos. No interpretar UNSTABLE como ausencia de vulnerabilidades.

## Resultados iniciales reales, 9 de diciembre de 2026

| Escaneo | Alto | Medio | Bajo | Informativo |
|---|---:|---:|---:|---:|
| API sin JWT | 0 | 0 | 4 | 3 |
| Frontend | 1 | 2 | 6 | 2 |

ZAP contabilizó 21 endpoints en API (incluyendo recursos del contrato) y 8 en frontend. API: 14% 2xx, 80% 4xx, 4% 5xx según estadísticas del reporte. La importación sin JWT limita cobertura privada. El frontend tradicional no recorre todos los flujos Angular. Los números son tipos de alerta por informe, no vulnerabilidades confirmadas. La alerta alta 20020-5 detectó nginx/1.27.5 con 32 CVE asociados y confianza media; verificar versión instalada y parches, actualizar imagen sin ocultar el banner como sustituto de un parche. Las alertas medias corresponden a CSP y anti-clickjacking. Las alertas 100000-2, 90022 y 10023 se concentran en una solicitud de categoría inexistente que devuelve 500; el JSON no prueba exposición de stack trace. Los 401 sin autenticación, detección de login y cacheabilidad pueden ser esperados y no se suprimen. COEP/COOP/CORP se deben evaluar con las imágenes externas y el proxy Angular. Revisar HTTPS y HSTS en producción, no simular HTTPS en este entorno HTTP.

Evidencias: `evidencias/01-api-before-fix.png`, `02-frontend-before-fix.png`, `baseline-initial-summary.json` (resumen derivado de los JSON reales, no reporte original). Los archivos HTML iniciales conservados por el equipo no se sobrescriben. No se han confirmado falsos positivos ni la aplicabilidad de los 32 CVE individualmente. La prueba activa, la cobertura JWT efectiva y la ejecución en Jenkins aún requieren validación real.

## Fuentes

- https://www.zaproxy.org/docs/docker/api-scan/
- https://www.zaproxy.org/docs/docker/baseline-scan/
- https://www.zaproxy.org/docs/desktop/start/features/authentication/
- https://nginx.org/en/security_advisories.html

## Corrección de seguridad del frontend — Issue #72

A partir de las alertas detectadas por OWASP ZAP se actualizó Nginx y se reforzó la configuración de las cabeceras HTTP del frontend.

### Cambios realizados

- Actualización de la imagen Docker de Nginx.
- Configuración de Content Security Policy (CSP).
- Protección contra clickjacking mediante X-Frame-Options y frame-ancestors.
- Incorporación de X-Content-Type-Options, Referrer-Policy y Permissions-Policy.
- Configuración de Cross-Origin-Opener-Policy y Cross-Origin-Resource-Policy.
- Desactivación de la divulgación de la versión de Nginx.
- Adaptación de la optimización de Angular para mantener compatibilidad con la CSP.

### Resultados de OWASP ZAP 2.17.1

| Riesgo | Inicial | Nginx actualizado | Cabeceras configuradas |
|---|---:|---:|---:|
| Alto | 1 | 0 | 0 |
| Medio | 2 | 2 | 2 |
| Bajo | 6 | 6 | 1 |
| Informativo | 2 | 2 | 2 |
| Total | 11 | 10 | 5 |

Se obtuvo una reducción neta del 54.55 % en las categorías de alertas del frontend y dejó de detectarse la alerta de riesgo alto.

La desaparición de la alerta relacionada con la versión de Nginx se verificó antes de desactivar la divulgación de su versión.

### Riesgos residuales

- CSP: Wildcard Directive: pendiente de revisar y restringir los orígenes de imágenes externas sin afectar el catálogo.
- CSP: style-src unsafe-inline: permitido temporalmente para mantener la compatibilidad con los estilos dinámicos de Angular. Como mejora futura se propone evaluar nonces por respuesta.
- Cross-Origin-Embedder-Policy: pendiente de implementación debido a posibles incompatibilidades con recursos externos.
- Modern Web Application: alerta informativa.
- Storable and Cacheable Content: alerta informativa relacionada con recursos almacenables en caché.

Las alertas permanecen visibles en los reportes. No se han desactivado reglas de OWASP ZAP para ocultar resultados.

### Resultado de la política de seguridad

El código global pasó de 1 (alertas bloqueantes) a 2 (advertencias pendientes).

El análisis posterior a la corrección incluyó el frontend y la API sin autenticación. El análisis autenticado deberá repetirse durante la validación final.

### Evidencias

- [Reporte posterior a la corrección](evidencias/04-zap-after-frontend-fix.html)
- [Resumen JSON](evidencias/04-zap-after-frontend-fix.json)
- [Actualización de Nginx](evidencias/04-nginx-upgraded.png)
- [Refuerzo de cabeceras](evidencias/05-frontend-hardened.png)

## Corrección del error HTTP 500 en categorías — Issue #73

OWASP ZAP identificó tres alertas relacionadas con una respuesta HTTP 500 al consultar una categoría inexistente.

Se corrigió el manejo de la excepción en CategoryController para devolver HTTP 404 Not Found.

La corrección fue validada mediante solicitudes HTTP directas, pruebas Java, Newman y un nuevo análisis de OWASP ZAP.

### Resultados del backend

| Riesgo | Antes | Después |
|---|---:|---:|
| Alto | 0 | 0 |
| Medio | 0 | 0 |
| Bajo | 4 | 1 |
| Informativo | 3 | 3 |
| Total | 7 | 4 |

Las siguientes alertas dejaron de detectarse:

- A Server Error response code was returned by the server.
- Application Error Disclosure.
- Information Disclosure - Debug Error Messages.

La reducción de categorías de alertas del backend fue del 42.86 %.

### Evolución general de seguridad

| Riesgo | Inicial | Después de las correcciones |
|---|---:|---:|
| Alto | 1 | 0 |
| Medio | 2 | 2 |
| Bajo | 10 | 2 |
| Informativo | 5 | 5 |
| Total | 18 | 9 |

Se obtuvo una reducción acumulada del 50 % en las categorías de alertas de los análisis pasivos sin autenticación del backend y frontend.

El código global de salida es 2, correspondiente a advertencias pendientes.

Los riesgos residuales permanecen documentados y visibles. No se han desactivado reglas de OWASP ZAP.

Estos resultados no garantizan la ausencia de otras vulnerabilidades. El análisis autenticado deberá repetirse durante la validación final.

### Evidencias

- [Reporte posterior a la corrección](evidencias/06-zap-after-category-fix.html)
- [Resumen JSON](evidencias/06-zap-after-category-fix.json)
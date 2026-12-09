# Evidencias del proyecto final

[← Volver al README](../../README.md)

Capturas de la ejecución final, ordenadas según los criterios de la rúbrica. Los reportes que ya estaban en el repositorio se enlazan al final y no se copian aquí.

> Las capturas no muestran contraseñas, secretos JWT ni credenciales de Jenkins.

## 1. Repositorio y gestión de cambios

**Ramas del repositorio**

![Ramas](01-ramas.png)

**Historial de merges** (salida de `git log --graph` sobre `main`)

![Historial de git](01-historial-git.png)

**Pull Requests integrados**

![Pull Requests cerrados](02-pull-requests.png)

**Tablero en GitHub Projects**

![Tablero del proyecto](03-github-project.png)

**Issue con etiqueta, responsable, checklist y PR vinculado**

![Trazabilidad de un issue](04-issue-trazabilidad.png)

## 2. Pipeline CI/CD en Jenkins

**Las 14 etapas por ejecución** (la etapa 11, ZAP, queda en amarillo por advertencias)

![Etapas del pipeline](10-jenkins-etapas.png)

**Quality Gate y tendencia de pruebas** (377 pruebas aprobadas en el build #22)

![Panel del job en Jenkins](11-jenkins-tendencia.png)

**Ejecución disparada por cambios en el repositorio** (Poll SCM)

![Build disparado por Poll SCM](12-jenkins-pollscm.png)

**Aprobación manual del despliegue por las advertencias de ZAP**

![Aprobación del despliegue](13-jenkins-aprobacion.png)

**Artefactos publicados**

![Artefactos del build #23](14-jenkins-artefactos.png)

## 3. Calidad y pruebas

**SonarQube: Quality Gate Passed**

![Dashboard de SonarQube](20-sonarqube.png)

**Pruebas unitarias en Maven** (127 pruebas, 0 fallos)

![Salida de Maven con JUnit](21-junit-jacoco.png)

**Cobertura con JaCoCo**

![Reporte JaCoCo](22-jacoco.png)

**Pruebas funcionales con Selenium** (15 pruebas, 0 fallos)

![Salida de Selenium](23-selenium.png)

**Pruebas de rendimiento con JMeter** (40 muestras, 0 % de errores)

![Dashboard de JMeter](24-jmeter.png)

## 4. Despliegue

**Contenedores del entorno `eshop-release`** (`docker ps`)

![Contenedores en ejecución](30-docker-release.png)

**Volúmenes de Docker** (`docker volume ls`)

![Volúmenes](31-volumen.png)

**Etapa 14: verificación del despliegue final**

![Verificación del despliegue](32-verificacion-despliegue.png)

**Aplicación en http://localhost:8082**

![Catálogo](33-catalogo.png)

**Persistencia: la base ya inicializada conserva sus datos en un nuevo despliegue**

![Persistencia de datos](34-persistencia.png)

## Reportes que ya están en el repositorio

| Evidencia | Ubicación |
|---|---|
| Swagger UI, login y carrito con y sin JWT | [docs/api/evidencias](../api/evidencias) |
| Reportes Newman antes y después de las correcciones | [api-tests/evidencias](../../api-tests/evidencias) |
| Reportes OWASP ZAP iniciales y finales | [security-tests/evidencias](../../security-tests/evidencias) |
| Reportes JMeter con hasta 100 usuarios | [performance-tests/reportes](../../performance-tests/reportes) y [performance-tests/evidencias](../../performance-tests/evidencias) |
| Contrato OpenAPI | [docs/api/openapi.json](../api/openapi.json) |

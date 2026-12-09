pipeline {
    agent any

    tools {
        jdk 'JDK21'
    }

    triggers {
        pollSCM('H/5 * * * *')
    }

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        timestamps()
    }

    stages {
        stage('1. Codigo Fuente') {
            steps {
                checkout scm
            }
        }

        stage('2. Construccion Automatica') {
            steps {
                dir('backend') {
                    bat 'mvnw.cmd -B clean compile'
                }
            }
        }

        stage('3. Pruebas Unitarias y Cobertura') {
            steps {
                dir('backend') {
                    bat 'mvnw.cmd -B verify'
                }
            }
        }

        stage('4. Analisis Estatico y Quality Gate SonarQube') {
            steps {
                dir('backend') {
                    withSonarQubeEnv('SonarQube') {
                        bat '''
                            mvnw.cmd -B org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar ^
                            -Dsonar.projectKey=proyecto_software_ii ^
                            -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml ^
                            -Dsonar.qualitygate.wait=true ^
                            -Dsonar.qualitygate.timeout=300
                        '''
                    }
                }
            }
        }
        stage('5. Construccion de Imagenes Docker') {
            steps {
                bat 'docker info'
                bat 'docker compose -p eshop-ci build'
            }
        }
        stage('6. Entorno de Pruebas Docker') {
            steps {
                bat 'docker compose -p eshop-ci down --remove-orphans'
                bat 'docker compose -p eshop-ci up -d --no-build'
                bat 'docker compose -p eshop-ci ps'
            }
        }
        stage('7. Verificacion de Disponibilidad') {
            steps {
                timeout(time: 3, unit: 'MINUTES') {
                    powershell '''
                        $urls = @(
                            "http://localhost:8080/api/product?page=1&size=3",
                            "http://localhost/api/product?page=1&size=3"
                        )

                        foreach ($url in $urls) {
                            $disponible = $false

                            for ($i = 1; $i -le 30; $i++) {
                                try {
                                    $response = Invoke-WebRequest `
                                        -Uri $url `
                                        -UseBasicParsing `
                                        -TimeoutSec 5

                                    if ($response.StatusCode -eq 200) {
                                        Write-Host "Disponible: $url"
                                        $disponible = $true
                                        break
                                    }
                                }
                                catch {
                                    Write-Host "Intento $i - Aplicacion no disponible"
                                }

                                Start-Sleep -Seconds 3
                            }

                            if (-not $disponible) {
                                throw "No se pudo acceder a $url"
                            }
                        }

                        Write-Host "Entorno de pruebas disponible correctamente"
                    '''
                }
            }
        }
        stage('8. Pruebas Automatizadas API Newman') {
            environment {
                ESHOP_BASE_URL = 'http://localhost:8080/api'
            }

            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    dir('api-tests') {
                        bat 'if exist reports rmdir /s /q reports'
                        bat 'npm.cmd ci'

                        withCredentials([
                            string(
                                credentialsId: 'eshop-customer-test-password',
                                variable: 'ESHOP_CUSTOMER_PASSWORD'
                            ),
                            string(
                                credentialsId: 'eshop-manager-test-password',
                                variable: 'ESHOP_MANAGER_PASSWORD'
                            ),
                            string(
                                credentialsId: 'eshop-employee-test-password',
                                variable: 'ESHOP_EMPLOYEE_PASSWORD'
                            )
                        ]) {
                            bat 'npm.cmd test'
                        }
                    }
                }
            }

            post {
                always {
                    archiveArtifacts(
                        artifacts: 'api-tests/reports/all.html,api-tests/reports/all.xml',
                        allowEmptyArchive: true
                    )

                    junit(
                        testResults: 'api-tests/reports/all.xml',
                        allowEmptyResults: false
                    )
                }
            }
        }
        stage('9. Pruebas Funcionales Selenium') {
            steps {
                timeout(time: 15, unit: 'MINUTES') {
                    dir('backend') {
                        bat 'mvnw.cmd -B -f ../functional-tests/pom.xml -Dheadless=true clean test'
                    }
                }
            }
        }
        stage('10. Pruebas de Rendimiento JMeter') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    powershell '''
                        $salida = "performance-tests/target/build-$env:BUILD_NUMBER"

                        New-Item -ItemType Directory -Force -Path $salida |
                            Out-Null

                        & "$env:JMETER_HOME/bin/jmeter.bat" `
                            -n `
                            -t "performance-tests/carrito-escritura.jmx" `
                            -l "$salida/resultados.jtl" `
                            -j "$salida/jmeter.log" `
                            -e `
                            -o "$salida/html"

                        if ($LASTEXITCODE -ne 0) {
                            throw "Error durante la ejecucion de JMeter"
                        }

                        $resultados = @(
                            Import-Csv "$salida/resultados.jtl"
                        )

                        if ($resultados.Count -eq 0) {
                            throw "JMeter no genero muestras"
                        }

                        $errores = @(
                            $resultados |
                            Where-Object { $_.success -ne "true" }
                        )

                        $total = $resultados.Count
                        $fallidas = $errores.Count
                        $exitosas = $total - $fallidas

                        $porcentaje = [Math]::Round(
                            100.0 * $fallidas / $total, 2
                        )

                        $promedio = (
                            $resultados |
                            Measure-Object -Property elapsed -Average
                        ).Average

                        Write-Host "===== RESULTADOS JMETER ====="
                        Write-Host "Total de muestras: $total"
                        Write-Host "Muestras exitosas: $exitosas"
                        Write-Host "Muestras fallidas: $fallidas"
                        Write-Host "Porcentaje de error: $porcentaje %"
                        Write-Host "Tiempo promedio: $promedio ms"

                        if ($fallidas -gt 0) {
                            $errores |
                                Select-Object label, responseCode, failureMessage |
                                Format-Table

                            throw "Se detectaron errores en las pruebas de rendimiento"
                        }

                        Write-Host "Pruebas de rendimiento aprobadas"
                    '''
                }
            }
        }
        stage('11. Pruebas de Seguridad OWASP ZAP') {
            environment {
                ESHOP_ZAP_IMAGE = 'ghcr.io/zaproxy/zaproxy@sha256:d0fa70b1d435b883ed66ab97f8b50a5406dc75e9fbaeef80a8884293c8f9437c'
            }

            steps {
                timeout(time: 20, unit: 'MINUTES') {

                    bat 'if exist security-tests\\reports rmdir /s /q security-tests\\reports'

                    bat 'docker image inspect %ESHOP_ZAP_IMAGE%'

                    script {
                        env.PRE_ZAP_RESULT = currentBuild.currentResult

                        int rc = bat(
                            returnStatus: true,
                            script: 'node security-tests/run-zap.js --authorized-local'
                        )

                        env.ZAP_EXIT_CODE = rc.toString()

                        echo "Codigo de salida OWASP ZAP: ${rc}"

                        if (rc == 0) {
                            echo 'Analisis de seguridad aprobado.'
                        } else if (rc == 2) {
                            unstable('OWASP ZAP: advertencias de seguridad pendientes.')
                        } else if (rc == 1) {
                            error('OWASP ZAP: alertas de seguridad bloqueantes.')
                        } else {
                            error("OWASP ZAP: error de ejecucion (${rc}).")
                        }
                    }
                }
            }

            post {
                always {
                    archiveArtifacts(
                        artifacts: 'security-tests/reports/summary.html,security-tests/reports/summary.json',
                        allowEmptyArchive: true
                    )
                }
            }
        }
        stage('12. Publicacion de Artefactos') {
            steps {
                archiveArtifacts(
                    artifacts: 'backend/target/*.jar',
                    fingerprint: true
                )
            }
        }
        stage('13. Despliegue Final Docker') {
            steps {
                script {
                    if (env.PRE_ZAP_RESULT != 'SUCCESS') {
                        error('Existen validaciones anteriores no aprobadas.')
                    }

                    if (env.ZAP_EXIT_CODE == '2') {
                        timeout(time: 10, unit: 'MINUTES') {
                            input(
                                message: 'ZAP detecto advertencias. Revisar reportes y autorizar despliegue academico.',
                                ok: 'Autorizar despliegue'
                            )
                        }
                    } else if (env.ZAP_EXIT_CODE != '0') {
                        error('Resultado de seguridad no permitido.')
                    }
                }

                withCredentials([
                    string(
                        credentialsId: 'eshop-release-db-password',
                        variable: 'RELEASE_DB_PASSWORD'
                    ),
                    string(
                        credentialsId: 'eshop-release-jwt-secret',
                        variable: 'RELEASE_JWT_SECRET'
                    )
                ]) {
                    bat 'docker compose -p eshop-release -f docker-compose.release.yml up -d --no-build --pull never'

                    timeout(time: 3, unit: 'MINUTES') {
                        powershell '''
                            $url = "http://localhost:8083/api/product?page=1&size=3"
                            $disponible = $false

                            for ($i = 1; $i -le 30; $i++) {
                                try {
                                    $response = Invoke-WebRequest `
                                        -Uri $url `
                                        -UseBasicParsing `
                                        -TimeoutSec 5

                                    if ($response.StatusCode -eq 200) {
                                        $disponible = $true
                                        break
                                    }
                                } catch {
                                    Write-Host "Esperando backend: intento $i"
                                }

                                Start-Sleep -Seconds 3
                            }

                            if (-not $disponible) {
                                throw "Backend de despliegue no disponible"
                            }
                        '''
                    }

                    bat '''
                        docker compose -p eshop-release -f docker-compose.release.yml cp backend/src/main/resources/import.sql db:/tmp/import.sql
                    '''

                    bat '''
                        docker compose -p eshop-release -f docker-compose.release.yml cp deployment/initialize-release.sql db:/tmp/initialize-release.sql
                    '''

                    bat '''
                        docker compose -p eshop-release -f docker-compose.release.yml exec -T db psql -U postgres -d postgres -v ON_ERROR_STOP=1 -f /tmp/initialize-release.sql
                    '''

                    bat 'docker compose -p eshop-release -f docker-compose.release.yml ps'
                }

                echo 'Despliegue final realizado correctamente.'
            }
        }
        stage('14. Verificacion del Despliegue Final') {
            steps {
                timeout(time: 3, unit: 'MINUTES') {
                    powershell '''
                        $urls = @(
                            "http://localhost:8083/api/product?page=1&size=3",
                            "http://localhost:8082/api/product?page=1&size=3",
                            "http://localhost:8082/"
                        )

                        foreach ($url in $urls) {
                            $disponible = $false

                            for ($i = 1; $i -le 30; $i++) {
                                try {
                                    $response = Invoke-WebRequest `
                                        -Uri $url `
                                        -UseBasicParsing `
                                        -TimeoutSec 5

                                    if ($response.StatusCode -eq 200) {
                                        Write-Host "Disponible: $url"
                                        $disponible = $true
                                        break
                                    }
                                } catch {
                                    Write-Host "Intento $i - Esperando servicio"
                                }

                                Start-Sleep -Seconds 3
                            }

                            if (-not $disponible) {
                                throw "No se pudo acceder a $url"
                            }
                        }

                        Write-Host "DESPLIEGUE FINAL VERIFICADO"
                    '''
                }

                echo 'Frontend: http://localhost:8082'
                echo 'Backend: http://localhost:8083/api'
            }
        }
    }

    post {
        always {
            junit(
                testResults: 'backend/target/surefire-reports/TEST-*.xml',
                allowEmptyResults: true
            )

            junit(
                testResults: 'functional-tests/target/surefire-reports/TEST-*.xml',
                allowEmptyResults: true
            )

            archiveArtifacts(
                artifacts: 'backend/target/site/jacoco/**/*',
                allowEmptyArchive: true
            )

            archiveArtifacts(
                artifacts: 'functional-tests/target/surefire-reports/**/*',
                allowEmptyArchive: true
            )

            archiveArtifacts(
                artifacts: "performance-tests/target/build-${env.BUILD_NUMBER}/**/*",
                allowEmptyArchive: true
            )
        }
        unstable {
            echo 'Pipeline ejecutado con advertencias. Revisar los reportes.'
        }

        cleanup {
            bat(
                script: 'docker compose -p eshop-ci down --remove-orphans',
                returnStatus: true
            )
        }
        success {
            echo 'Pipeline completado correctamente.'
        }

        failure {
            echo 'El pipeline ha fallado.'

            bat(
                script: 'docker compose -p eshop-ci ps',
                returnStatus: true
            )

            bat(
                script: 'docker compose -p eshop-ci logs --tail=80',
                returnStatus: true
            )
        }
    }
}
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

        stage('4. Analisis Estatico SonarQube') {
            steps {
                dir('backend') {
                    withSonarQubeEnv('SonarQube') {
                        bat '''
                            mvnw.cmd -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar ^
                            -Dsonar.projectKey=proyecto_software_ii ^
                            -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
                        '''
                    }
                }
            }
        }
        stage('5. Construccion de Imagenes Docker') {
            steps {
                bat 'docker compose -p eshop-ci build'
            }
        }
        stage('6. Entorno de Pruebas Docker') {
            steps {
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
        stage('8. Pruebas Funcionales Selenium') {
            steps {
                timeout(time: 15, unit: 'MINUTES') {
                    dir('backend') {
                        bat 'mvnw.cmd -B -f ../functional-tests/pom.xml -Dheadless=true clean test'
                    }
                }
            }
        }
        stage('9. Publicacion de Artefactos') {
                steps {
                    archiveArtifacts(
                        artifacts: 'backend/target/*.jar',
                        fingerprint: true
                    )
                }
            }
    }

    post {
        always {
            junit(
                testResults: 'backend/target/surefire-reports/TEST-*.xml',
                allowEmptyResults: true
            )

            archiveArtifacts(
                artifacts: 'backend/target/site/jacoco/**/*',
                allowEmptyArchive: true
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
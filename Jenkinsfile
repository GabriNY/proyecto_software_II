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

        stage('4. Publicacion de Artefactos') {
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
        }
    }
}
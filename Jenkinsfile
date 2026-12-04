pipeline {
    agent any

    parameters {
        choice(
            name: 'ENV_NAME',
            choices: ['dev', 'test'],
            description: 'Окружение для проверки конфигурации'
        )
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build') {
            steps {
                dir('D:\\BSTU\\Java\\lab2\\university') {
                    bat 'mvn compile'
                }
            }
        }

        stage('Static Analysis') {
            steps {
                dir('D:\\BSTU\\Java\\lab2\\university') {
                    bat 'mvn checkstyle:check'
                }
            }
        }

        stage('Test') {
            steps {
                dir('D:\\BSTU\\Java\\lab2\\university') {
                    bat 'mvn test'
                }
            }
            post {
                always {
                    dir('D:\\BSTU\\Java\\lab2\\university') {
                        junit 'target/surefire-reports/*.xml'
                    }
                }
            }
        }

        stage('Package') {
            steps {
                dir('D:\\BSTU\\Java\\lab2\\university') {
                    bat 'mvn package -DskipTests'
                }
            }
        }

        stage('Config Validation') {
            steps {
                dir('D:\\BSTU\\Java\\lab2\\university') {
                    script {
                        def configFile = "config\\${params.ENV_NAME}.properties"
                        withCredentials([string(
                            credentialsId: 'university-record-secret',
                            variable: 'RECORD_SECRET'
                        )]) {
                            bat """
                                mvn -q dependency:copy-dependencies -DoutputDirectory=target\\lib
                                set APP_CONFIG=${configFile}
                                set UNIVERSITY_RECORD_SECRET=%RECORD_SECRET%
                                java -Dapp.config=${configFile} -cp "target\\classes;target\\lib\\*" university.config.ConfigValidatorCli
                            """
                        }
                    }
                }
            }
        }
    }

    post {
        success {
            echo 'Пайплайн успешно завершен!'
        }
        failure {
            echo 'Пайплайн завершился с ошибкой!'
        }
    }
}


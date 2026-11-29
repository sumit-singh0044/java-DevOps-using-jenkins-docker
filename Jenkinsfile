
pipeline {
    agent any

    stages {

        stage('Checkout') {
            steps {
                echo 'Starting source code checkout from Git repository...'
                checkout scm
                echo 'Source code checkout completed successfully!'
            }
        }

        stage('Build & Test') {
            steps {
                echo 'Starting Maven build and test execution...'
                sh 'mvn -B clean verify'
                echo 'Maven build and tests completed successfully!'
            }
        }

        stage('Docker images') {
            steps {
                echo 'Starting Docker image build using Docker Compose...'
                sh 'docker compose build'
                echo 'Docker images built successfully!'
            }
        }
    }

    post {
        success {
            echo 'Pipeline completed successfully!'
        }

        failure {
            echo 'Pipeline failed! Please check the Jenkins console logs.'
        }
    }
}

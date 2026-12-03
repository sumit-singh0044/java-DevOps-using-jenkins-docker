pipeline {
    agent any

    options {
        skipDefaultCheckout(true)   // avoid the duplicate checkout
    }

    environment {
        // pin the project name so Jenkins always updates the same stack,
        // whatever the job is called
        COMPOSE_PROJECT_NAME = 'microservices-demo'
    }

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

        stage('Deploy') {
            steps {
                echo 'Starting containers with the new images...'
                sh 'docker compose up -d'
                sh 'docker compose ps'
                echo 'Deployment completed!'
            }
        }
    }

    post {
        success { echo 'Pipeline completed successfully!' }
        failure { echo 'Pipeline failed! Please check the Jenkins console logs.' }
    }
}
def commiter = 'initial_value'
pipeline {
    agent {
        label 'docker-agent || x64_docker'
    }
    options {
        disableConcurrentBuilds()
        // This is required if you want to clean before build
        skipDefaultCheckout(true)
    }

    stages {
        stage('scm clean & checkout') {
            steps {
                echo 'Cleaning Workspace and checking out project...'
                cleanWs()
                checkout scm
            }
        }

        stage('Set last commit author') {
            steps {
                script {
                    //nct-jenkins
                    commiter = sh(script: 'git show -s --pretty=%an', returnStdout: true).trim()
                }

            }
        }

        stage('Prepare gradle enviroment file') {
            steps {
                echo 'Saving gradle.properties file...'
                script {
                    withCredentials([file(credentialsId: 'gradle.properties', variable: 'gradleProperties')]) {
                        writeFile file: '../../.gradle/gradle.properties', text: readFile(gradleProperties)
                    }
                }
            }
        }
        stage('Linter') {
            when {
                expression { commiter != 'nct-jenkins' }
            }
            steps {
                echo 'Linter checking...'
                script {
                    sh './gradlew clean ktlintCheck'
                }
            }
        }
        stage('Tests') {
            when {
                expression { commiter != 'nct-jenkins' }
            }
            steps {
                echo 'Testing application...'
                script {
                    sh './gradlew test'
                }
            }
        }
        stage('Application Build') {
            when {
                expression { env.BRANCH_NAME == 'develop' || env.BRANCH_NAME == 'master' && commiter != 'nct-jenkins' }
            }
            steps {
                echo 'Building application...'
                script {
                    sh './gradlew bootJar'
                }
            }
        }
        
        stage('Docker build and publish dev') {
            when {
                expression { env.BRANCH_NAME == 'develop' && commiter != 'nct-jenkins' }
            }
            environment {
                JENKINS_NEXUS_CREDS = credentials('jenkins')
            }
            steps {
                echo 'Publish to docker...'
                script {
                    sh "docker run --rm --privileged multiarch/qemu-user-static --reset -p yes"
                    sh "docker buildx inspect --bootstrap"
                    sh "docker buildx create --use"
                    sh 'docker login -u $JENKINS_NEXUS_CREDS_USR -p $JENKINS_NEXUS_CREDS_PSW registry.dev.noctuai.com'

                    sh "docker buildx build -t registry.dev.noctuai.com/nct/nct-standalone-integrator:\$(cat ./gradle.properties | grep version | cut -d'=' -f2 | tr -d '\n')-dev --push --platform linux/amd64,linux/arm64 integration/standalone/webapp"
                }
            }
        }

        stage('Docker build and publish prod') {
            when {
                expression { env.BRANCH_NAME == 'master' && commiter != 'nct-jenkins' }
            }
            environment {
                JENKINS_NEXUS_CREDS = credentials('jenkins')
            }
            steps {
                echo 'Publish to docker...'
                script {
                    sh "docker run --rm --privileged multiarch/qemu-user-static --reset -p yes"
                    sh "docker buildx inspect --bootstrap"
                    sh "docker buildx create --use"
                    sh 'docker login -u $JENKINS_NEXUS_CREDS_USR -p $JENKINS_NEXUS_CREDS_PSW registry.noctuai.com'

                    sh "docker buildx build -t registry.noctuai.com/nct/nct-standalone-integrator:\$(cat ./gradle.properties | grep version | cut -d'=' -f2 | tr -d '\n') --push --platform linux/amd64,linux/arm64 integration/standalone/webapp -f integration/standalone/webapp/Dockerfile.prod"
                }
            }
        }
        stage('Update version') {
            when {
                expression { env.BRANCH_NAME == 'develop' && commiter != 'nct-jenkins' }
            }
            steps {
                script {
                    withCredentials([gitUsernamePassword(credentialsId: 'jenkins-bitbucket-user', gitToolName: 'git-tool')]) {
                        sh """
git checkout ${BRANCH_NAME}
git pull
git config user.email "\${GIT_AUTHOR_EMAIL:-ci@example.invalid}"
git config user.name "nct-jenkins"
./gradlew patchChangelog
git add ./CHANGELOG.md
git commit -m "patch changelog"
git push origin ${BRANCH_NAME}
./gradlew release -Prelease.useAutomaticVersion=true
"""
                    }
                }
            }
        }
    }
    post {
        success {
            slackSend(color: "good", message: "✓ [ ${env.JOB_NAME} ] z branchem [ ${env.BRANCH_NAME} ].")
        }
        failure {
            slackSend(color: "danger", message: "↯ [ ${env.JOB_NAME} ] z branchem [ ${env.BRANCH_NAME} ].")
        }
    }
}

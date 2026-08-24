#!/bin/bash
APP_HOME="$(cd "$(dirname "$0")" && pwd)"
java -Dorg.gradle.appname=gradlew -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"

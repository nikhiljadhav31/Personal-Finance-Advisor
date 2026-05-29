@echo off
set SCRIPT_DIR=%~dp0
set MAVEN_WRAPPER_JAR=%SCRIPT_DIR%.mvn\wrapper\maven-wrapper.jar
if not exist "%MAVEN_WRAPPER_JAR%" (
  echo Maven wrapper jar not found: %MAVEN_WRAPPER_JAR%
  exit /b 1
)
java -cp "%MAVEN_WRAPPER_JAR%" org.apache.maven.wrapper.MavenWrapperMain %*

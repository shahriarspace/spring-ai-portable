@echo off
set MAVEN_VERSION=3.9.11
set BASE=%USERPROFILE%\.m2\wrapper\distspache-maven-%MAVEN_VERSION%
set MVN=%BASE%pache-maven-%MAVEN_VERSION%in\mvn.cmd
if not exist "%MVN%" (
  if not exist "%BASE%" mkdir "%BASE%"
  powershell -NoProfile -Command "Invoke-WebRequest -Uri https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION-bin.zip -OutFile '%BASE%\maven.zip'; Expand-Archive -Path '%BASE%\maven.zip' -DestinationPath '%BASE%'; Remove-Item '%BASE%\maven.zip'"
)
call "%MVN%" %*

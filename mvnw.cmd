@echo off
setlocal
set "MAVEN_VERSION=3.9.11"
set "BASE=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%"
set "MVN=%BASE%\apache-maven-%MAVEN_VERSION%\bin\mvn.cmd"
if exist "%MVN%" goto run
if not exist "%BASE%" mkdir "%BASE%"
powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip' -OutFile '%BASE%\maven.zip'; Expand-Archive -Path '%BASE%\maven.zip' -DestinationPath '%BASE%' -Force; Remove-Item '%BASE%\maven.zip'"
:run
call "%MVN%" %*
exit /b %ERRORLEVEL%

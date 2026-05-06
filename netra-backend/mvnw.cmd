@echo off
SET "MAVEN_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.6-bin\apache-maven-3.9.6"
"%MAVEN_HOME%\bin\mvn.cmd" %*

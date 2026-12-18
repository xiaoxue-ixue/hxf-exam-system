@echo off
cd /d "%~dp0"
if not defined EXAM_DB_PASSWORD (
  echo Please set EXAM_DB_PASSWORD first.
  exit /b 1
)
if not defined EXAM_JWT_SECRET (
  echo Please set EXAM_JWT_SECRET first.
  exit /b 1
)
if not exist "logs" mkdir "logs"
java -jar exam-backend.jar --spring.config.additional-location=file:./config/ --spring.profiles.active=prod %*
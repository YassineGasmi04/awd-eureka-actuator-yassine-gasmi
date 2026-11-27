@echo off
title NOTIFICATION - port 8084
cd /d "%~dp0..\backend\microservices\notification"
set PORT=8084
venv\Scripts\python -m app.main
pause

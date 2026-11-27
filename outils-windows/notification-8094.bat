@echo off
title NOTIFICATION - port 8094
cd /d "%~dp0..\backend\microservices\notification"
set PORT=8094
venv\Scripts\python -m app.main
pause

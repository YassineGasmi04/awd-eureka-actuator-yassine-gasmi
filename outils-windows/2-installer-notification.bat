@echo off
title Installation Notification
cd /d "%~dp0..\backend\microservices\notification"
where python >nul 2>nul && (python -m venv venv) || (py -3 -m venv venv)
call venv\Scripts\python -m pip install -r requirements.txt
echo.
echo Installation de Notification terminee.
pause

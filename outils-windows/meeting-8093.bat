@echo off
title MEETING - port 8093
cd /d "%~dp0..\backend\microservices\meeting"
set PORT=8093
call npm start
pause

@echo off
title MEETING - port 8083
cd /d "%~dp0..\backend\microservices\meeting"
set PORT=8083
call npm start
pause

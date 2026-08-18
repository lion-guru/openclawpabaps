@echo off
title Lynk Bridge Server
cd /d "E:\android software\sip server serverless ai voice agent\lynk\pc"
call npx tsx --env-file-if-exists=.env.local src/bridge/server.ts

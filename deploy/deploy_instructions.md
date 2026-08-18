# Live Server Deployment Guide (Hostinger / DigitalOcean)

Abhi tak aap `XAMPP` aur `ngrok` se local PC pe apna system chala rahe the. Agar aap isko hamesha ke liye 24/7 internet par live karna chahte hain (apne domain se connect karke), toh aapko in steps ko follow karna hoga:

## Prerequisites
1. Ek VPS (Virtual Private Server) khareedein (e.g., Hostinger, DigitalOcean). OS **Ubuntu 22.04 / 24.04** select karein.
2. Apna Domain (e.g., `apsdreamhome.com`) VPS ke IP address se point karein (DNS A Record).
3. VPS me SSH login karein.

## Step 1: Install Docker
Run these commands on your VPS to install Docker and Docker Compose:
```bash
sudo apt update
sudo apt install -y docker.io docker-compose
sudo systemctl enable docker
sudo systemctl start docker
```

## Step 2: Upload Files to VPS
Aap apne PC se project files ko VPS me bhejein (using FileZilla ya SCP):
- `apsdreamhome/` folder (PHP Website + Database SQL)
- `ai_bridge_v3.js` aur package.json (Node.js AI Bridge)
- `docker-compose.yml` (Jo humne is folder me banaya hai)

Upload it to a folder on VPS, for example `/var/www/apsdreamhome/`.

## Step 3: Run the Server
VPS me us folder ke andar jaayein aur ye command run karein:
```bash
cd /var/www/apsdreamhome
docker-compose up -d
```
Ye command aapki PHP website (Port 80), MySQL Database (Port 3306), aur AI Bridge (Port 3000) ko start kar degi!

## Step 4: Import MySQL Database
Agar aapke paas pichla database hai, toh use import karein:
```bash
docker exec -i apsdreamhome_db mysql -u aps_user -paps_pass apsdreamhome < apsdreamhome_backup.sql
```

## Step 5: Update Android App API URLs
Ab aap Android App ki Settings me jaakar `ngrok` URL hata kar apna naya domain URL daalein:
- Business API URL: `http://apsdreamhome.com/api`
- AI Bridge WebSocket URL: `ws://apsdreamhome.com:3000`

Bas! Ab aapka OpenClaw AI aur APS Dream Home system 100% cloud pe live hai bina aapke PC ki zaroorat ke!

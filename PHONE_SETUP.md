# 📱 Phone Setup Guide (Hindi)

## Step 1: Lynk App Install Karo

### Play Store Se (Sabse Easy)
1. Google Play Store open karo
2. Search karo: **"Lynk"**
3. Install pe click karo
4. Open karo

### GitHub Se APK Build Karo (Advanced)
Agar Play Store pe nahi mil raha:

```bash
# Computer pe ye commands chalao
git clone https://github.com/am-will/lynk.git
cd lynk
git submodule update --init --recursive

# Android Studio open karo
# File → Open → lynk/android folder select karo
# Build → Build APK
```

APK file: `lynk/android/app/build/outputs/apk/debug/app-debug.apk`

Phone pe transfer karo aur install karo.

---

## Step 2: Phone Settings

### Developer Options ON
1. **Settings** → **About Phone**
2. **Build Number** pe **7 baar tap** karo
3. "You are now a developer!" message dikhega
4. Wapas **Settings** mein jao
5. **Developer Options** dikh jayega

### USB Debugging ON
1. **Settings** → **Developer Options**
2. **USB Debugging** enable karo
3. **OK** pe click karo

### Microphone Permission
1. **Settings** → **Apps** → **Lynk**
2. **Permissions** → **Microphone** → **Allow**

---

## Step 3: Computer Se Connect Karo

### USB Connection (Recommended)
```bash
# Phone ko USB cable se computer se connect karo

# ADB check karo
adb devices

# Port forward karo
adb reverse tcp:8788 tcp:8788

# Server start karo
npm start
```

### WiFi Connection
```bash
# Same WiFi network pe hona zaroori hai

# Computer ka IP address pata karo
ipconfig

# Server start karo
npm start

# Phone pe Lynk app mein daalo:
# ws://192.168.x.x:8788/phone
```

### Tailscale Se (Best - Anywhere)
```bash
# Tailscale install karo (free hai)
# https://tailscale.com/download

# Computer pe:
tailscale up

# Phone pe:
# Tailscale app install karo
# Login karo

# Ab kahin se bhi connect ho sakta hai
```

---

## Step 4: QR Code Se Pair Karo

```bash
# Computer pe ye command chalao
npm run phone:pairing

# Ek QR code dikhega
# Phone ke Lynk app se scan karo
```

---

## Step 5: Test Karo!

1. Phone pe Lynk app open karo
2. **"Start"** button pe click karo
3. Apne phone se **doosre phone** pe call karo
4. AI se baat karo! 🎉

---

## 🎯 Use Cases Setup

### 1. AI Receptionist
`server.js` mein ye daalo:

```javascript
const SYSTEM_PROMPT = `Aap ek professional receptionist ho.
Company: Aapka Business Name
Timings: Subah 9 se Sham 6
Services: Web Development, Mobile Apps, AI Solutions
Appointments: Calendar check karke book karo
Escalation: Manager se baat karni ho to transfer karo`;
```

### 2. Personal Assistant
```javascript
const SYSTEM_PROMPT = `Aap ek personal assistant ho.
Owner: [Aapka Naam]
Tasks: Calls handle karo, reminders do, appointments manage karo
Style: Friendly aur helpful
Language: Hinglish mein baat karo`;
```

### 3. Customer Support Bot
```javascript
const SYSTEM_PROMPT = `Aap customer support agent ho.
Company: [Company Name]
Products: [Products ka naam]
FAQs: Common questions ke jawab do
Escalation: Complaint ho to ticket banao aur manager ko bolo
Tone: Professional aur patient`;
```

---

## 🐛 Common Problems

### Problem: Phone connect nahi ho raha
```bash
# Solution 1: ADB restart karo
adb kill-server
adb start-server
adb devices

# Solution 2: USB cable check karo
# - Data cable honi chahiye (sirf charging nahi chalegi)
# - Doosra cable try karo

# Solution 3: Phone restart karo
```

### Problem: AI jawab nahi de raha
```bash
# Solution 1: API key check karo
cat .env

# Solution 2: Internet check karo
ping google.com

# Solution 3: Console mein errors dekho
# Terminal mein红色文字 dikhe toh copy karo
```

### Problem: Call disconnect ho jaata hai
```bash
# Solution 1: Permissions check karo
# - Microphone: ON
# - Phone: ON
# - Background: ON

# Solution 2: Battery optimization OFF karo
# Settings → Battery → Lynk → No restrictions
```

### Problem: Awaaz clear nahi aa rahi
```bash
# Solution 1: Noise cancellation ON karo
# Lynk app settings mein

# Solution 2: Earphone use karo
# Speaker se kam hota hai
```

---

## 📊 Monitoring

### Server Logs Dekho
```bash
# Real-time logs
npm run dev

# Sirf errors
npm start 2>&1 | grep Error
```

### Phone Status Check Karo
```bash
# ADB se phone ki info
adb shell dumpsys battery
adb shell dumpsys audio
```

---

## 🎉 Success!

Agar sab kuch sahi chal raha hai toh:

1. ✅ Phone AI Agent ban gaya
2. ✅ Free hai - koi paisa nahi laga
3. ✅ Calls receive ho rahi hain
4. ✅ AI jawab de raha hai

**Ab apne doston ko dikhao!** 🚀

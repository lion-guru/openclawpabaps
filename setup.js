const fs = require('fs');
const path = require('path');

console.log('🚀 AI Phone Agent Setup\n');

// Check if .env exists
if (!fs.existsSync('.env')) {
  console.log('📝 .env file nahi mili, example se copy kar rahe hain...');
  fs.copyFileSync('.env.example', '.env');
  console.log('✅ .env created! Ab isme apni API keys daalo.\n');
}

// Check for Gemini API key
const envContent = fs.readFileSync('.env', 'utf8');
if (envContent.includes('your_gemini_api_key_here')) {
  console.log('⚠️  Gemini API Key daalna zaroori hai!');
  console.log('   1. https://aistudio.google.com/apikey pe jao');
  console.log('   2. Free account banao');
  console.log('   3. API key copy karo');
  console.log('   4. .env file mein paste karo\n');
}

console.log('═══════════════════════════════════════════');
console.log('📱 PHONE SETUP STEPS:');
console.log('═══════════════════════════════════════════');
console.log('');
console.log('1️⃣  Lynk Android App Install Karo');
console.log('    → Google Play se "Lynk" download karo');
console.log('    → Ya GitHub se APK build karo');
console.log('');
console.log('2️⃣  Phone Settings');
console.log('    → Developer Options ON karo');
console.log('    → USB Debugging ON karo');
console.log('');
console.log('3️⃣  Bridge Se Connect Karo');
console.log('    → Computer pe: npm start');
console.log('    → Phone pe Lynk app open karo');
console.log('    → QR code scan karo ya manual URL daalo');
console.log('');
console.log('4️⃣  Test Karo');
console.log('    → Phone se apne number pe call karo');
console.log('    → AI se baat karo!');
console.log('');
console.log('═══════════════════════════════════════════');
console.log('💰 FREE TIER LIMITS:');
console.log('═══════════════════════════════════════════');
console.log('Gemini: 15 requests/minute, 1M tokens/day');
console.log('Calls: Unlimited (SIM plan pe depend karta hai)');
console.log('');
console.log('🎯 Ready hai! Ab npm start karo aur phone connect karo.');

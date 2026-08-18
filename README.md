# Aps Aapka Sathi (Formerly OpenClaw)

**Aps Aapka Sathi** is a powerful, open-source AI Assistant framework for Android. It allows you to build an autonomous AI that controls your phone, interacts with your CRM, and replies to your messages (WhatsApp, Instagram, Facebook).

## Features
- **Multi-AI Brain**: Supports Groq, OpenAI, Claude, Gemini, and Local Models via llama.cpp.
- **Social Media Auto-Reply**: Uses Android Accessibility Services to read incoming messages and draft intelligent replies automatically.
- **CRM Automation**: Includes a hidden WebView engine that logs into your CRM (like APS Dream Home or any generic CRM) and executes tasks natively.
- **Voice Receptionist**: Answers your calls and converses dynamically using STT and TTS.
- **Live Business Reporting**: Can automatically generate daily PDF/Text reports about leads and sales.

## Demo Video
Watch how Aps Aapka Sathi works in real time:
[Click here to watch the demo video](lynk/android/app/src/main/assets/skills/android-control/apslogovideo.mp4)

## Getting Started
1. Clone this repository.
2. Open the lynk/android folder in Android Studio.
3. Build and install the APK on your physical Android device.
4. Launch **Aps Aapka Sathi** and grant Accessibility, Notification, and Overlay permissions.
5. In the App Settings, enter your AI API keys (e.g., Groq, OpenAI) and configure your Business CRM URLs.

## Note on Security
We do not hardcode API keys. Please supply your own keys directly inside the app's secure settings page!

## Contributing
Feel free to modify this project to fit your own business workflows or expand its web-automation capabilities!

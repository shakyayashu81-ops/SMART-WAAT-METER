SMART WATT METER - Android Studio Project

Design: Premium Gaming Style (Black + Neon Green)

Project build karne ke liye:
1. Android Studio install karein.
2. Is ZIP ko extract karein.
3. Android Studio > Open > extracted SmartWattMeter folder.
4. Gradle sync complete hone dein.
5. Build > Build Bundle(s) / APK(s) > Build APK(s).
6. APK path: app/build/outputs/apk/debug/app-debug.apk

Features:
- Battery percentage, temperature, charging status.
- Android ke supported battery current/voltage se estimated wattage.
- Charging time estimate (recent battery-level change ke baad).
- Charge-counter support hone par estimated full capacity.

Limitations:
- Phone hardware/firmware kuch readings ko block ya smooth kar sakta hai.
- Wattage phone ke battery-side current × voltage ka estimate hai; wall socket/charger output measurement nahi.
- Ordinary Android app charger/cable original/duplicate certify nahi kar sakti.
- Android generally true battery health/design capacity expose nahi karta; isliye app fake health percentage nahi dikhati.
- Charging-time estimate ko kuch battery-level changes observe karne ke liye waqt chahiye.

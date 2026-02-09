# Kospel PPE4.M Heater Control App

A modern Android application for monitoring and controlling the Kospel PPE4.M electric tankless water heater via its local WiFi API.

## Features

### First-Time Experience
- **Interactive Onboarding**: 3-page walkthrough explaining discovery, monitoring, and statistics
- **Smart Welcome**: Onboarding shown only once, with skip option
- **Persistent State**: App remembers your onboarding completion

### Device Discovery
- **Multi-Method Discovery**: 
  - UDP broadcast listener on port 20001 (12-second scan)
  - mDNS/NSD service discovery for reliable device detection
  - Network scanning fallback when broadcasts fail
- **Manual IP Entry**: Direct connection by entering device IP address
- **Saved Device**: Quick reconnect to last connected device
- **Device Information**: Displays device IP, serial number, and firmware version
- **Animated Scanning**: Radar-style scanning animation with cancellation option

### Real-Time Monitoring
- **Live Temperature Gauge**: Animated circular gauge showing current outlet temperature
- **Dual Temperature Display**: Inlet and outlet temperatures with visual indicators
- **Heating Status**: Color-coded gauge (blue=idle, orange=heating) with heating stage (1-6)
- **Power Consumption**: Real-time power usage in kW
- **Flow Rate**: Current water flow in liters per minute
- **Device Time**: Synchronized device clock display
- **Auto-Refresh**: Poll device every 10 seconds for latest data
- **Pull-to-Refresh**: Manual refresh with swipe gesture

### Temperature Control
- **Target Temperature**: Set from 30.0°C to 60.0°C with 0.5°C precision
- **Quick Profiles**: 3 customizable temperature profiles (TEMP 1/2/3)
  - Tap to apply profile
  - Long-press to edit profile temperature
- **Quick Adjust**: Increment/decrement buttons for fast ±0.5°C changes
- **Full Edit Dialog**: Slider interface for precise temperature selection
- **Instant Update**: Changes reflected on device within 1-2 seconds

### Error & Warning Detection
- **Critical Errors**: E01-E11 detection with red banners (e.g., triac failure, sensor issues)
- **Warnings**: W01-W17 detection with yellow banners (e.g., air clog, low battery)
- **Detailed Messages**: Human-readable descriptions for each error code
- **Dismissible Status**: Green "OK" banner can be temporarily dismissed

### Statistics & History
- **Energy Tracking**: Daily energy consumption for 14 days
- **Water Usage**: Daily water consumption tracking
- **Monthly & Yearly Totals**: Aggregate statistics
- **Tab Interface**: Switch between energy and water views
- **Local Storage**: Consumption data stored locally with Room database

### Settings & Information
- **Device Status**: Connection status, IP address, serial number, firmware version
- **Disconnect**: Safely disconnect and return to discovery
- **How to Use**: Built-in help guide with detailed usage instructions
- **Legal Information**: Privacy policy and terms (no cloud, no tracking, all local)
- **Support**: Email support link for troubleshooting

### Navigation
- **Bottom Bar**: Quick access to Dashboard, Statistics, and Settings
- **Smooth Transitions**: Animated screen transitions with fade and slide effects
- **Deep Navigation**: Settings screen links to Help and Legal sub-pages

## Technical Stack

### Architecture
- **MVVM Pattern**: Separation of concerns with ViewModel and Repository layers
- **Dependency Injection**: Hilt for clean dependency management
- **Reactive State**: Kotlin Flows and StateFlow for reactive UI updates
- **Navigation**: Jetpack Navigation Compose for screen transitions

### Libraries & Technologies
- **Jetpack Compose**: Modern declarative UI framework with animated transitions
- **Retrofit**: HTTP client for API communication
- **OkHttp**: Network layer with logging interceptor
- **Moshi**: JSON parsing with Kotlin codegen support
- **Coroutines**: Asynchronous programming with Flow and StateFlow
- **Hilt**: Dependency injection with compile-time validation
- **Material 3**: Modern Material Design components and theming
- **Room**: Local SQLite database for consumption history
- **Navigation Compose**: Type-safe navigation with animation support

### Network Layer
- **Multi-Protocol Discovery**:
  - UDP broadcast listener on port 20001 (12-second scan window)
  - mDNS/NSD service discovery (_http._tcp, _kospel._tcp, _ppe4._tcp)
  - Network scanning fallback (pings local subnet)
- **HTTP API**: RESTful JSON API for device control (no authentication)
- **Polling Strategy**: 10-second intervals with coroutine-based scheduling
- **Error Handling**: Automatic retry with exponential backoff
- **Timeout Management**: 10-second timeouts for write operations, 5-second for reads

### Local Data Storage
- **Room Database**: Stores daily consumption snapshots, energy, and water history
- **SharedPreferences**: Manages onboarding state and last connected device
- **No Cloud**: All data stored locally on device (privacy-first design)

## Project Structure

```
app/src/main/java/com/touati/ppe4heaterapp/
├── data/
│   ├── model/              # Data models
│   │   ├── ApiResponse.kt
│   │   ├── DeviceInfo.kt
│   │   ├── LiveData.kt
│   │   ├── TemperatureSettings.kt
│   │   ├── EnergyData.kt
│   │   ├── WaterData.kt
│   │   └── ErrorCodes.kt      # E01-E11 errors & W01-W17 warnings
│   ├── network/            # Network layer
│   │   ├── KospelApiService.kt
│   │   ├── UdpDiscoveryService.kt
│   │   └── NsdDiscoveryService.kt  # mDNS/Bonjour discovery
│   ├── local/              # Local storage
│   │   ├── AppDatabase.kt
│   │   ├── PreferencesManager.kt
│   │   ├── dao/
│   │   │   └── ConsumptionDao.kt
│   │   └── entity/
│   │       ├── ConsumptionSnapshot.kt
│   │       ├── DailyEnergyEntity.kt
│   │       └── DailyWaterEntity.kt
│   └── repository/         # Data access layer
│       └── KospelRepository.kt
├── di/                     # Dependency injection
│   ├── NetworkModule.kt
│   └── DatabaseModule.kt   # Room database configuration
├── ui/
│   ├── onboarding/         # First-time onboarding
│   │   └── OnboardingScreen.kt
│   ├── discovery/          # Device discovery screen
│   │   ├── DiscoveryScreen.kt
│   │   └── DiscoveryViewModel.kt
│   ├── main/               # Main container with bottom nav
│   │   └── MainScreen.kt
│   ├── monitor/            # Dashboard/monitoring screen
│   │   ├── MonitorScreen.kt
│   │   └── MonitorViewModel.kt
│   ├── statistics/         # Statistics screen
│   │   ├── StatisticsScreen.kt
│   │   └── StatisticsViewModel.kt
│   ├── deviceinfo/         # Settings/device info screen
│   │   ├── DeviceInfoScreen.kt
│   │   └── DeviceInfoViewModel.kt
│   ├── help/               # How to use guide
│   │   └── HelpScreen.kt
│   ├── legal/              # Privacy & terms
│   │   └── LegalScreen.kt
│   ├── navigation/         # Navigation graph
│   │   └── AppNavigation.kt
│   ├── components/         # Reusable UI components
│   └── theme/              # Material 3 theming
│       ├── Color.kt
│       ├── Theme.kt
│       └── Type.kt
├── HeaterApplication.kt    # Application class (Hilt initialization)
└── MainActivity.kt         # Main activity
```

## API Integration

This app integrates with the Kospel PPE4.M WiFi API as documented in [Kospel_PPE4M_API_Reference.md](app/doc/Kospel_PPE4M_API_Reference.md).

### Key API Endpoints

- **GET /api/1128/25**: Live operational data (polled every 10 seconds)
- **GET /api/1388/8**: Temperature settings
- **GET /api/1448/30**: Daily energy history
- **GET /api/1520/48**: Energy totals
- **GET /api/1576/30**: Daily water history
- **GET /api/1648/48**: Water totals
- **POST /api/write**: Write register values (temperature, power, etc.)

### Discovery Protocols

#### UDP Broadcast
- **Port**: 20001
- **Format**: Hex-encoded ASCII broadcast
- **Message**: `KOSPEL:ppe4_[SERIAL]:[VERSION]`
- **Frequency**: Every ~5 seconds
- **Scan Duration**: 12 seconds (captures 2-3 broadcasts)

#### mDNS/NSD Service Discovery
- **Service Types**: `_http._tcp.`, `_kospel._tcp.`, `_ppe4._tcp.`
- **Protocol**: Android NsdManager (Bonjour/Zeroconf)
- **Fallback**: Network scan (pings subnet) if no broadcasts detected

## Requirements

- **Android**: 
  - Minimum SDK: API 30 (Android 11)
  - Target SDK: API 36 (Android 14.1)
  - Compile SDK: API 36
- **Network**: Device must be on the same local network as the heater
- **Permissions**: 
  - `INTERNET`: Network communication
  - `ACCESS_NETWORK_STATE`: Network state checking
  - `ACCESS_WIFI_STATE`: WiFi information and mDNS discovery
- **Storage**: ~10 MB for app + local database

## Building & Running

1. **Clone the repository**
2. **Open in Android Studio**
3. **Sync Gradle dependencies**
4. **Build and run on device or emulator**

Note: For testing discovery on emulator, ensure the emulator is bridged to your network or use manual IP entry.

## Usage Guide

### First Time Setup

1. **Launch the app** - You'll see the onboarding tutorial
2. **Read the 3 onboarding pages** (or tap "Skip" to proceed)
3. **Tap "Get Started"** to reach the discovery screen
4. **Tap "Scan for Devices"** - The app scans for 12 seconds
5. **Select your heater** from the list (shows IP, serial, firmware)
6. **Alternatively**, tap "Enter IP Manually" if discovery fails
7. **Connected!** The app saves your device for next time

### Monitoring

- **Dashboard auto-refreshes** every 10 seconds (polling in background)
- **Pull to refresh** for instant manual update
- **Temperature adjustment**:
  - Tap **+/−** buttons for quick ±0.5°C changes
  - Tap thermometer icon (FAB) for slider dialog
- **Temperature profiles**:
  - Tap a profile chip to apply its temperature
  - Long-press to edit the profile's target value
- **Status monitoring**:
  - Green banner = Device OK
  - Yellow banner = Warning (e.g., W01-W17)
  - Red banner = Critical Error (e.g., E01-E11)
- **Navigation**: Use bottom bar to switch between Dashboard, Statistics, Settings

### Temperature Control

#### Quick Adjustment
1. **Tap +/− buttons** on the main gauge card for instant ±0.5°C changes

#### Slider Dialog
1. **Tap the thermometer FAB** (floating action button)
2. **Drag slider** to select temperature (30.0–60.0°C)
3. **Tap "Apply"** to send to device

#### Temperature Profiles
1. **Tap a profile chip** (TEMP 1/2/3) to apply stored temperature
2. **Long-press a profile** to open edit dialog
3. **Set new value** and tap "Save" to update profile on device

### Viewing Statistics

1. **Tap "Statistics"** in the bottom navigation bar
2. **Switch tabs** between Energy and Water
3. **Scroll through** daily history (14 days)
4. **View monthly/yearly totals** at top of each tab
5. **Data persists** locally in Room database (no cloud sync)

### Settings & Help

1. **Tap "Settings"** in the bottom navigation bar
2. **View device info**: IP, serial number, firmware version
3. **Tap "How to Use"** for detailed help guide
4. **Tap "Legal"** for privacy policy and terms
5. **Tap "Disconnect"** to return to discovery and connect to another device
6. **Email Support**: Tap support link to send feedback/questions

## Security Considerations

⚠️ **Important**: The Kospel PPE4.M API has **no authentication or encryption**.

- Keep device on isolated VLAN or private network
- Do not expose API to the internet
- Use firewall rules to restrict access
- Consider VPN for remote access

## Troubleshooting

### Device Not Found
- Ensure heater is powered on and WiFi module is active
- Check both devices are on same WiFi network (not guest network)
- Wait for full 12-second scan to complete
- Try **"Enter IP Manually"** if auto-discovery fails
- Check router firewall isn't blocking UDP port 20001 or mDNS
- Restart heater's WiFi module if persistent issues

### Connection Timeout
- Check network connectivity
- Verify device IP is correct
- Ensure no firewall blocking
- Restart WiFi module on heater

### Temperature Not Updating
- Wait 1-2 seconds for device to apply (write delay)
- Pull down to refresh manually
- Verify temperature is in valid range (30.0–60.0°C)
- Check for error banners (red/yellow) indicating device issues
- Ensure water is flowing (heater won't heat without flow)

### App Keeps Disconnecting
- Check WiFi signal strength on both devices
- Ensure heater's WiFi module hasn't crashed (power cycle if needed)
- Verify your phone hasn't switched to mobile data
- Check router logs for DHCP lease expiration

### Onboarding Appears Every Time
- This is a bug - onboarding should only show once
- Check that app has storage permissions
- Try clearing app cache (Settings → Apps → Heater App → Storage → Clear Cache)

## Future Enhancements

- ✅ ~~Manual IP entry~~ (Implemented)
- ✅ ~~mDNS/NSD discovery~~ (Implemented)
- ✅ ~~Onboarding tutorial~~ (Implemented)
- ✅ ~~Help & legal pages~~ (Implemented)
- ✅ ~~Error code detection~~ (Implemented: E01-E11, W01-W17)
- Device nickname/favorites
- Push notifications for critical errors (E01, E11)
- Historical charts/graphs with MPAndroidChart
- Export statistics to CSV
- Multiple device support (switch between heaters)
- Dynamic color theme (Material You)
- Home screen widget for quick temperature display
- Configurable polling intervals (5s/10s/30s)
- Advanced diagnostics screen (register viewer)

## License

This application is provided as-is for educational and personal use.

## Credits

- API documentation based on reverse engineering and real hardware testing
- Kospel and PPE4.M are trademarks of their respective owners

## Contributing

Contributions are welcome! Please ensure:
- Code follows existing patterns
- All features are tested on real hardware
- Documentation is updated
- Commits are clear and descriptive

---

**Version**: 1.0  
**Last Updated**: February 9, 2026  
**Tested On**: Kospel PPE4.M with firmware v1.5.0  
**Min Android**: 11 (API 30)  
**Target Android**: 14.1 (API 36)

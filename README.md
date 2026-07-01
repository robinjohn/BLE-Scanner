# BLE Scanner

This is a simple Android application that scans for nearby Bluetooth Low Energy (BLE) devices. It supports background scanning and can also detect and parse iBeacon advertisements.

## Build Instructions

1. Open the project in Android Studio.
2. Sync the Gradle files.
3. Build and run the app on a physical Android device (API 24 or above).
4. Grant the required Bluetooth and Location permissions when the app asks for them.

**Note:** BLE scanning requires a real Android device. It cannot be fully tested on an emulator.

## Background Scanning

Background scanning is implemented using a Foreground Service (`BleScannerService`). This allows the app to continue scanning even when it is running in the background or when the screen is turned off.

The implementation also handles Android version requirements:

- Android 8.0 (API 26) and above require a foreground notification while scanning.
- Android 14 (API 34) and above require the service to use the `connectedDevice` foreground service type.
- The notification includes a **Stop Scanning** action so the user can stop scanning without opening the app again.

### Limitations

Background BLE scanning is controlled by Android's battery optimisation. Even though the app uses a Foreground Service, Android may reduce the scanning frequency when the device enters power-saving modes such as Doze.

The required Bluetooth and Location permissions (or Bluetooth Scan permission on API 31 and above) must also be granted before scanning can start.

## iBeacon Parsing

The `IBeaconParser` class is responsible for reading iBeacon data from the BLE advertisement packet.

It performs the following steps:

- Checks for Apple's Manufacturer Specific Data (`0x004C`).
- Verifies the iBeacon prefix (`0x02`, `0x15`).
- Extracts the Proximity UUID, Major and Minor values.

If a valid iBeacon is detected, these values are displayed in the application.

## RSSI Filter

The app provides an RSSI filter using a `Slider`.

Users can choose a minimum RSSI value between **-100 dBm** and **-40 dBm**. The filtering logic is implemented in `BleViewModel` using Kotlin Coroutines and Flow.

The `combine` operator is used to filter the discovered devices based on the selected RSSI value. Whenever the slider value changes or new devices are discovered, the device list is updated automatically.
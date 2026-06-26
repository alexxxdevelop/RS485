# RS485 Industrial Communication Module

An Android application for industrial POS terminals and self-service kiosks that implements
half-duplex data exchange over an RS485 bus. The app acts as a **slave device**: it listens to
the bus, filters frames by device address, validates and builds a checksum, and replies to the
master controller in real time.

The module runs on top of a vendor hardware SDK, supports baud rates up to **1 Mbps**, and
automatically adapts to more than a dozen terminal models from a single codebase.

---

## Features

- **Half-duplex RS485 communication** with deterministic bus direction switching (receive / send).
- **Slave-side protocol logic**: frame parsing, header check, and per-address filtering on a shared bus.
- **Modbus RTU style framing** with a custom checksum variant for full byte-for-byte compatibility
  with the master controller.
- **CRC16** computation (reflected polynomial `0xA001`), followed by bit inversion and little-endian
  byte ordering.
- **Configurable on the fly**: device address, RS485 channel, and baud rate, with live hex view of
  received and transmitted frames.
- **Automatic device profiling**: detects the terminal model and applies the matching peripheral
  configuration, so one build covers the whole device fleet.
- **Safe port lifecycle**: the port is always released before being reopened with new parameters,
  preventing handle leaks and bus lock-ups.

---

## How It Works

The application listens to the RS485 bus through the SDK callback (`IRSReaderListener.onRecvData`),
which delivers incoming bytes on a background thread.

Each frame is decoded to hex and matched against:

| Position | Meaning            | Expected value                |
|----------|--------------------|-------------------------------|
| Byte 0   | Frame header       | `AA`                          |
| Byte 1   | Device address     | one of the configured values  |
| Byte 2+  | Payload            | data used for the CRC         |

When a frame is addressed to this device, the response is produced as follows:

1. **Compute CRC16** over the payload using the reflected polynomial `0xA001`.
2. **Invert** all bits (`crc ^ 0xFFFF`).
3. **Reorder** the two bytes into little-endian (low byte first).
4. **Switch the bus to send mode**, transmit the 2-byte reply, then switch back to receive mode.

Bus direction switching is bound to the lifecycle of the frame being processed rather than to
timers, which makes the exchange deterministic and avoids collisions on the single-pair line.

UI updates and direction indication are dispatched to the main thread via `runOnUiThread`, keeping
the interface responsive even under heavy traffic.

---

## Configuration

All parameters can be changed at runtime from the UI.

**Device address** (`0x` prefix shown in UI, sent as raw byte):

```
0x01  0x21  0x41  0x61  0x81  0xA1  0xC1  0xE1
```

**RS485 channel** is built dynamically from the SDK constants
(`com.common.CommonConstants$RS485Type`) via reflection.

**Baud rate** (11 values, up to 1 Mbps):

```
9600    19200   38400   57600   115200  230400
460800  500000  576000  921600  1000000
```

---

## Project Structure

```
app/
├── libs/
│   ├── demoSDK_v2.28.20241212.aar   # vendor hardware SDK (RS485/RS232 access)
│   └── core-3.1.0.jar               # ZXing core
└── src/main/java/com/common/rs485/
    ├── MainActivity.java            # UI, bus I/O, protocol and CRC16 logic
    ├── MyApplication.java           # SDK init and device-model configuration
    └── ConfigureUtil.java           # per-model peripheral profiles
```

---

## Build & Install

**Requirements**

- Android Studio (Giraffe or newer)
- JDK 8+
- Android SDK Platform 34
- A target POS terminal / kiosk with RS485 hardware and the vendor service layer

**Build**

```bash
./gradlew assembleDebug      # debug APK
./gradlew assembleRelease    # signed release (see signing config)
```

**Install on a connected device**

```bash
./gradlew installDebug
# or
adb install app/build/outputs/apk/debug/app-debug.apk
```

> The app relies on a vendor hardware SDK and privileged, system-level permissions. It is intended
> to run on supported terminal hardware rather than a generic phone or emulator.

---

## Tech Stack

- **Language:** Java
- **Platform:** Android SDK (`minSdk 24`, `targetSdk 34`, `compileSdk 34`)
- **Build:** Gradle (version catalog)
- **Hardware:** vendor POS SDK for RS485 / RS232 access
- **Protocol:** Modbus RTU style framing, CRC16 (polynomial `0xA001`)
- **Concurrency:** callback-driven I/O on a background thread, dispatch to the UI thread
- **Other:** reflection-based dynamic configuration, system-level Android permissions

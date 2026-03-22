# Android SMS Forwarder

An Android app that automatically forwards incoming SMS messages to your email — fully in the background, zero interaction required.

## How It Works

```
SMS Received → BroadcastReceiver → Room DB Queue → WorkManager → Gmail SMTP → Email Delivered
```

1. App listens for incoming SMS via a `BroadcastReceiver`
2. Messages are saved to a local Room database (prevents loss if sending fails)
3. A WorkManager job picks up pending messages and sends them as emails via Gmail SMTP
4. Failed messages are retried automatically (up to 3 times with exponential backoff)
5. Duplicate SMS messages are deduplicated via SHA-256 hashing

## Features

- Fully background operation — no user interaction after setup
- Survives reboots (auto-restarts via Boot Receiver + Foreground Service)
- Message queue with retry logic (PENDING → SENDING → SENT / FAILED)
- Optional regex-based SMS filtering (e.g. only forward OTPs)
- Deduplication to prevent forwarding the same SMS twice
- Real-time message log in the app UI
- Test button to verify email setup without a real SMS

## Tech Stack

- **Language**: Kotlin
- **Architecture**: Clean Architecture + MVVM
- **Async**: Kotlin Coroutines + Flow
- **Background**: WorkManager + Foreground Service
- **Storage**: Room DB
- **DI**: Hilt
- **Email**: JavaMail (Gmail SMTP)
- **Logging**: Timber
- **Preferences**: Jetpack DataStore

## Setup

### Prerequisites

- Android device running Android 8.0+ (API 26+)
- A Gmail account with 2-Step Verification enabled
- A Gmail App Password (not your regular password)

### Step 1: Get a Gmail App Password

1. Go to [Google App Passwords](https://myaccount.google.com/apppasswords)
2. Sign in and enable 2-Step Verification if not already enabled
3. Select **Other** and name it "SMS Forwarder"
4. Copy the generated 16-character password

### Step 2: Install the App

**From source:**

```bash
git clone https://github.com/ekaksher/android-sms-forwarder.git
cd android-sms-forwarder
```

Open in Android Studio, then **Run** on your device.

> **Note**: If building from terminal, you need JDK 17-21. Android Studio's bundled JDK works:
> ```bash
> export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
> ./gradlew assembleDebug
> adb install app/build/outputs/apk/debug/app-debug.apk
> ```

### Step 3: Configure the App

1. Open SMS Forwarder
2. Grant SMS and notification permissions when prompted
3. Allow battery optimization exemption when prompted
4. Fill in:
   - **Sender Gmail**: your Gmail address (e.g. `you@gmail.com`)
   - **App Password**: the 16-character password from Step 1
   - **Recipient Email**: where to forward SMS (can be the same or a different email)
   - **Filter Regex** (optional): e.g. `OTP|verification|code` to only forward matching messages
5. Tap **Start Forwarding**

### Step 4: Verify

Tap **Send Test Email** to queue a fake SMS and verify the email arrives.

### Step 5: Keep It Running (Important for OnePlus/Xiaomi/Samsung)

Some OEMs aggressively kill background apps. Do the following:

| Setting | Path |
|---------|------|
| Disable battery optimization | Settings → Battery → SMS Forwarder → Don't Optimize |
| Allow auto-launch | Settings → Apps → SMS Forwarder → Auto-launch → Enable |
| Lock in recents | Open recent apps → tap lock icon on SMS Forwarder |
| Unrestricted battery | Settings → Apps → SMS Forwarder → Battery → Unrestricted |

## Project Structure

```
com.ekaksher.smsforwarder
├── data/
│   ├── local/          # Room DB (SmsDao, SmsDatabase)
│   ├── model/          # SmsEntity, Mapper
│   └── repository/     # SmsRepository
├── domain/
│   ├── model/          # SmsMessage, SmsStatus
│   └── usecase/        # EnqueueSms, ProcessPending, SmsFilter
├── presentation/
│   ├── ui/             # MainActivity, SmsMessageAdapter
│   └── viewmodel/      # MainViewModel
├── services/
│   ├── SmsReceiver     # BroadcastReceiver for incoming SMS
│   ├── BootReceiver    # Restarts service after reboot
│   └── ForwarderForegroundService
├── workers/
│   └── SmsForwardWorker  # WorkManager job that sends emails
├── utils/
│   ├── EmailSender     # Gmail SMTP via JavaMail
│   ├── PreferencesManager  # DataStore preferences
│   └── SmsParser       # Parses SMS PDUs from intent
└── di/                 # Hilt modules
```

## Permissions

| Permission | Reason |
|-----------|--------|
| `RECEIVE_SMS` | Listen for incoming SMS |
| `READ_SMS` | Read SMS content |
| `INTERNET` | Send emails via SMTP |
| `FOREGROUND_SERVICE` | Keep the app alive in background |
| `RECEIVE_BOOT_COMPLETED` | Auto-start after reboot |
| `POST_NOTIFICATIONS` | Show foreground service notification |
| `WAKE_LOCK` | Prevent CPU sleep during email send |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prompt user to disable battery optimization |

## Security Notes

- Email credentials are stored locally on-device using Jetpack DataStore — never transmitted anywhere except Gmail's SMTP server
- No analytics, tracking, or third-party services
- Use a Gmail App Password (not your main password) — you can revoke it anytime from Google Account settings

## License

MIT

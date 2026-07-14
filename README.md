# 🧠 MindTrace — Digital Wellness & Screen Time Tracker

<p align="center">
  <img src="app/src/main/res/drawable/ic_launcher.xml" width="100" alt="MindTrace Logo"/>
</p>

<p align="center">
  <b>Take control of your digital wellbeing with AI-powered insights and personalized recommendations.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-green?style=flat-square&logo=android"/>
  <img src="https://img.shields.io/badge/Language-Kotlin-blue?style=flat-square&logo=kotlin"/>
  <img src="https://img.shields.io/badge/Backend-Firebase-orange?style=flat-square&logo=firebase"/>
  <img src="https://img.shields.io/badge/Architecture-MVVM-purple?style=flat-square"/>
  <img src="https://img.shields.io/badge/Min%20SDK-26-red?style=flat-square"/>
</p>

---

## 📱 About MindTrace

MindTrace is an Android application built to help users understand and improve their digital habits. It tracks real screen time, visualizes hourly usage patterns through a heatmap, calculates a Digital Addiction Score, enables mood logging, and lets users build healthy digital habits with streak tracking — all backed by Firebase.

> Built as a Semester 4 IT project at Government Polytechnic Palanpur.

---

## ✨ Features

### 🏠 Home Dashboard
- Real-time **Daily Screen Time** from Android's `UsageStatsManager`
- **Unlocks Today** count using `KEYGUARD_HIDDEN` events
- **Digital Addiction Score** (0–100) calculated using:
  ```
  DAS = (Time × 0.4) + (Night × 0.2) + (Unlocks × 0.2) + (Stress × 0.2)
  ```
- Score labels: **Healthy** / **Moderate** / **High Risk**
- **Top Used Apps** with real icons and usage bars
- **% change vs yesterday** for screen time and unlocks
- **View All Apps** screen with full usage list
- Pull-to-refresh for live data

### 🔥 Distraction Heatmap
- 7-day × 24-hour heatmap grid
- Color-coded intensity: Low → Moderate → High → Extreme
- Dynamic **Peak Distraction Hours** insight (weekday vs weekend)
- Uses `queryUsageStats` for past days + `UsageEvents` for today
- Instant cached display with background refresh

### 📊 Behavioral Insights
- **Unlock Frequency** bar chart — real daily unlock counts for the full week
- **Mood vs Usage** dual-line chart — correlates self-reported mood with screen time
- In-app **mood logging** with 5 emoji options (😞 😐 🙂 😊 😄)
- Weekly averages, peak day, and lowest day stats

### 🌱 Habit Builder
- Create custom habits with name, description, category, and target days
- **Streak tracking** — current streak and longest streak per habit
- **Done button** — marks today's completion, updates streak, prevents double-completion
- Weekly dot row showing completed / missed / today / upcoming days
- Progress bar: `completedDays / targetDays × 100`
- Add, edit, and delete habits
- All habit data synced to **Firebase Firestore** in real time

### 👤 Profile
- Firebase Auth user name and email display
- Edit display name (saved to Firebase Auth)
- Stats: Day Streak, Addiction Score, Active Habits
- Privacy and Help dialogs
- Secure sign out with confirmation

### 🔐 Authentication
- Firebase Email/Password sign-up and sign-in
- Forgot password via Firebase email reset
- Auto-login for returning users
- Onboarding flow (first-time only)
- Permission request for Usage Access

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| Architecture | MVVM (ViewModel + LiveData) |
| UI | XML Layouts + Custom Canvas Views |
| Local DB | Room (app usage, hourly usage, mood entries) |
| Backend | Firebase Auth + Firebase Firestore |
| Screen Time | Android `UsageStatsManager` + `UsageEvents` |
| Async | Kotlin Coroutines + Flow |
| Charts | Custom `Canvas`-drawn bar chart and line chart |
| Navigation | Bottom Navigation + Fragment Manager |

---

## 🏗️ Project Structure

```
app/src/main/java/com/mindtrace/app/
├── data/
│   ├── AppUsageEntity.kt       # Room entity for daily app usage
│   ├── AppUsageDao.kt
│   ├── HourlyUsageEntity.kt    # Room entity for per-hour usage (heatmap)
│   ├── HourlyUsageDao.kt
│   ├── MoodEntry.kt            # Room entity for mood logs
│   ├── MoodEntryDao.kt
│   ├── AppDatabase.kt          # Room database
│   ├── Habit.kt                # Firestore habit model
│   └── HabitRepository.kt      # Firebase Firestore operations
│
├── ui/
│   ├── splash/SplashActivity.kt
│   ├── auth/
│   │   ├── AuthViewModel.kt
│   │   ├── SignInActivity.kt
│   │   └── CreateAccountActivity.kt
│   ├── onboarding/
│   │   ├── OnboardingActivity.kt
│   │   └── PermissionsActivity.kt
│   ├── home/
│   │   ├── HomeFragment.kt
│   │   ├── HomeViewModel.kt
│   │   ├── AllAppsActivity.kt
│   │   └── AllAppsAdapter.kt
│   ├── heatmap/
│   │   ├── HeatmapFragment.kt
│   │   ├── HeatmapViewModel.kt
│   │   └── HeatmapView.kt      # Custom Canvas heatmap grid
│   ├── insights/
│   │   ├── InsightsFragment.kt
│   │   ├── InsightsViewModel.kt
│   │   ├── UnlockBarChartView.kt
│   │   └── MoodUsageLineChartView.kt
│   ├── habits/
│   │   ├── HabitsFragment.kt
│   │   ├── HabitsViewModel.kt
│   │   └── AddHabitActivity.kt
│   └── profile/
│       ├── ProfileFragment.kt
│       └── ProfileViewModel.kt
│
├── utils/
│   ├── UsageStatsHelper.kt     # All UsageStatsManager logic
│   └── PrefsManager.kt         # SharedPreferences wrapper
│
└── MainActivity.kt
```

---

## 🔥 Firebase Structure

```
Firestore
└── users/
    └── {userId}/
        └── habits/
            └── {habitId}/
                ├── title
                ├── description
                ├── category
                ├── targetDays
                ├── completedDays
                ├── currentStreak
                ├── longestStreak
                ├── lastCompletedDate
                ├── reminderTime
                ├── status
                ├── completedDates[]
                └── createdAt
```

---

## ⚙️ Setup & Installation

### Prerequisites
- Android Studio (latest stable)
- Android device or emulator with API 26+
- Firebase project

### Steps

1. **Clone the repository**
   ```bash
   git clone https://github.com/hetvidodiya1509/MindTrace.git
   cd MindTrace
   ```

2. **Firebase Setup**
   - Go to [Firebase Console](https://console.firebase.google.com)
   - Create a new project named **MindTrace**
   - Add an Android app with package name `com.mindtrace.app`
   - Download `google-services.json` and place it in the `app/` folder
   - Enable **Email/Password** authentication
   - Enable **Firestore Database**
   - Add your **SHA-1 fingerprint** in Project Settings

3. **Open in Android Studio**
   - Open Android Studio → File → Open → select the `MindTrace` folder
   - Let Gradle sync complete

4. **Grant Usage Access on device**
   - Run the app
   - When prompted, tap **Open Settings**
   - Find MindTrace → toggle Usage Access **ON**

5. **Run the app**
   - Connect your Android device via USB with USB Debugging enabled
   - Click the ▶ Run button

---

## 📋 Permissions Required

| Permission | Purpose |
|---|---|
| `PACKAGE_USAGE_STATS` | Read screen time and app usage data |
| `POST_NOTIFICATIONS` | Send wellness reminders |
| `INTERNET` | Firebase sync |

> **Note:** `PACKAGE_USAGE_STATS` is a special permission that must be granted manually in **Settings → Apps → Special App Access → Usage Access**.

---

## 🧮 Digital Addiction Score Formula

```
DAS = (Time Score × 0.4) + (Night Score × 0.2) + (Unlock Score × 0.2) + (Stress Score × 0.2)
```

| Component | Normalization | Weight |
|---|---|---|
| Screen Time | `time / 8 hours × 100` | 40% |
| Night Usage | `night_time / 2 hours × 100` | 20% |
| Unlock Count | `unlocks / 100 × 100` | 20% |
| Mood/Stress | `mood entries (1–100)` | 20% |

**Score Labels:**
- 🟢 **0–30** → Healthy
- 🟡 **31–60** → Moderate
- 🔴 **61–100** → High Risk

---

## 🚀 Future Plans

- [ ] AI-generated behavioral insights (Gemini API)
- [ ] Focus Mode with app blocking
- [ ] Weekly trend reports and PDF export
- [ ] Dopamine loop detection
- [ ] Social media dependency alerts
- [ ] Late-night usage warnings
- [ ] Widget for home screen
- [ ] Wear OS companion app

---

## 👩‍💻 Developer

**Hetvi Dodiya**
Semester 4 — Information Technology
Government Polytechnic Palanpur
Enrollment: 246260316007

---

<p align="center">Made with 💜 using Kotlin + Firebase</p>

# SmartAmbulance - System Architecture & Workflow Overview

Welcome to the **SmartAmbulance** developer documentation. This system is designed for high-stress clinical workflows, connecting paramedic crews in the field directly with hospital triage desks. It supports rapid manual/voice-based patient registration, traffic-aware hospital routing, and real-time hospital response updates.

---

## 1. System Architecture

The application is structured around a classic Android MVC/Repository pattern with a reactive callback loop:

```
        [LoginActivity]
               │ (Role Selection)
        ┌──────┴──────┐
        ▼             ▼
[DashboardActivity]  [TriageActivity] (Hospital Console)
        │
   (New Patient)
        ├─────────────┐
        ▼             ▼
[VoiceInputActivity] [RegisterActivity]
        │             │
        └──────┬──────┘
               ▼
[HospitalSelectionActivity] (Map & GPS Router)
               │ (Dispatches Case)
               ▼
[EmergencyRepository] (JSON / SharedPreferences storage)
               │ (Fires callback notifications)
        ┌──────┴──────┐
        ▼             ▼
[DashboardActivity]  [TriageActivity] (Displays Updated Cases)
```

### Key Data Model: `EmergencyCase.java`
All data about an emergency admission is encapsulated in the [EmergencyCase.java](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/EmergencyCase.java) data class. It holds patient details, triage priority (`CRITICAL`, `URGENT`, `STABLE`), medical conditions, immediate hospital prep requirements, routing distance/traffic, and the dispatch state (`PENDING`, `PREPARED`, `NOT_PREPARED`, `COMPLETED`).

### Shared State & Persistence: `EmergencyRepository.java`
The [EmergencyRepository.java](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/EmergencyRepository.java) class manages the simulated database:
*   **Local Storage**: Persists list data as serialized JSON inside Android's `SharedPreferences` ([EmergencyRepository.java:L85-111](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/EmergencyRepository.java#L85-L111)).
*   **Reactive Listener Updates**: Employs a custom listener interface (`RepositoryListener`) to notify active activities immediately whenever case data is added or modified ([EmergencyRepository.java:L17-35](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/EmergencyRepository.java#L17-L35)).

---

## 2. Detailed Component Breakdown

### A. Authentication & Roles: `LoginActivity.java`
The entry point of the application is [LoginActivity.java](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/LoginActivity.java).
*   **Role Selection**: Paramedics and Hospital Triage Staff access completely different dashboards tailored to their tasks ([LoginActivity.java:L61-68](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/LoginActivity.java#L61-L68)).

### B. Field Crew Console: `DashboardActivity.java`
The crew dashboard [DashboardActivity.java](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/DashboardActivity.java) displays active patient information:
*   **Reactive UI binding**: Automatically refreshes when the hospital receptionist accepts or declines admission ([DashboardActivity.java:L99-103](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/DashboardActivity.java#L99-L103)).
*   **Mission Completion**: Includes a "Complete Mission" button which updates the case to `"COMPLETED"`, clearing the screen and making the crew available again ([DashboardActivity.java:L66-72](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/DashboardActivity.java#L66-L72)).

### C. Voice Dispatch Screen: `VoiceInputActivity.java`
Designed for hands-free paramedic capture in high-stress scenarios:
*   **Speech Recognition & Fallback Simulator**: Integrates Android's `SpeechRecognizer`. If offline or running on an emulator without Google Play Services, it automatically triggers a smart simulation loop ([VoiceInputActivity.java:L233-242](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/VoiceInputActivity.java#L233-L242)).
*   **Smart NLP Keywords Parser**: Extracts the patient's name, dynamically determines triage level, and fills out required clinical equipment fields (e.g. flagging "cardiac" calls to request an ECG setup) ([VoiceInputActivity.java:L244-280](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/VoiceInputActivity.java#L244-L280)).

### D. Manual Form Entry: `RegisterActivity.java`
Allows manual patient data entry [RegisterActivity.java](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/RegisterActivity.java) with voice-fill endpoints on each text input layout.
*   **Preserving Backstack State**: Form screens launch the hospital router using `startActivityForResult()`. If the paramedic decides to cancel or change hospitals and presses the back button, the form data is fully preserved. The form finishes only after a successful dispatch ([RegisterActivity.java:L104-111](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/RegisterActivity.java#L104-L111)).

### E. Real-time Map & Router: `HospitalSelectionActivity.java`
Calculates real-time routing offsets and updates destination availability:
*   **Google Maps Integration**: Plots mock routes from your current location using Fused Location provider ([HospitalSelectionActivity.java:L159-175](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/HospitalSelectionActivity.java#L159-L175)).
*   **Auto-Divert Protocol**: Warning alert triggers if a paramedic attempts to dispatch to a hospital that is at maximum capacity (such as Metro Health, where ICU beds are full), allowing rapid one-click rerouting to City General ([HospitalSelectionActivity.java:L379-395](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/HospitalSelectionActivity.java#L379-L395)).

### F. Clinical Reception Desk: `TriageActivity.java`
The dashboard used by hospital triage staff:
*   **Tactile Case Selection**: Renders cards programmatically for all inbound ambulances, styling them red/orange/green by triage priority dot ([TriageActivity.java:L143-225](file:///c:/Users/muyu2/OneDrive/Desktop/SmartAmbulance/app/src/main/java/com/example/smartambulance/TriageActivity.java#L143-L225)).
*   **Admissions Response buttons**: Staff clicks `"YES - PREPARED"` or `"NO - NOT EQUIPPED"` (which hides these buttons upon selection to avoid duplicates) to instantly transmit reception instructions to the en-route paramedic crew.

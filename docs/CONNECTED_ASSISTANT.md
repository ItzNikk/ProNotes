# Assistant integration

Regular GitHub APKs use Android's standard file sharing and incoming note-creation intent. Share only the page or document you choose, select Gemini or another compatible assistant when it appears, then send its response back through the Android share sheet. No API key or background AI calls are required. Availability of specific share targets varies by installed apps and device.

## Connected Apps preview

The isolated connected product flavor implements AndroidX AppFunctions. It is built only with -PconnectedAssistant=true; ordinary builds and GitHub releases do not resolve KSP or AppFunctions dependencies.

Build for Android 16+ with ./gradlew :app:bundleConnectedRelease -PconnectedAssistant=true. The three supported tools allow authorized callers to open Documents, create a blank notebook, or create a new text notebook. The user must first turn on **Allow assistant actions** in Settings > Connected assistant (preview). The service never exposes existing notes, notebooks, PDFs or user secrets, and it cannot modify or delete existing documents.

Google currently requires Connected Apps preview access, a linked Play app, an uploaded app bundle and tester registration before the integration can appear in Gemini. This cannot be enabled merely by installing a GitHub APK. See https://developer.android.com/ai/appfunctions/create-manage-connected-apps.

Before enabling the preview: build the connected variant, validate the generated service and schema, test on an Android 16+ device with the AppFunctions testing tool, verify denied actions with the settings toggle off and test each action with it on. Then submit the exact bundle through Google Connected Console.

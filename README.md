# Wear OS Training Management App

This is a simple Wear OS application designed for managing training intervals. It allows users to set a rest time and a number of sets. The app provides a timer with a circular progress bar to visualize the rest period.

## Features

- **Customizable Rest Time:** Set your desired rest period in seconds.
- **Set Counter:** Configure the number of sets for your workout.
- **Circular Progress Bar:** A visual indicator shows the remaining rest time.
- **Start/Pause/Stop Controls:** Easily manage your workout timer.
- **Splash Screen:** A simple splash screen is shown when the app starts.

## How to Build and Run

1.  **Clone the repository:**
    ```bash
    git clone https://github.com/your-username/your-repository.git
    ```
2.  **Open in Android Studio:**
    Open the project in the latest version of Android Studio.
3.  **Build the project:**
    Click on `Build > Make Project` or use the shortcut `Ctrl+F9`.
4.  **Run on a Wear OS device or emulator:**
    Select a Wear OS device or emulator from the dropdown and click the "Run" button.

## Code Overview

-   **`presentation` package:** Contains all the UI-related code, including the main activity, view model, and composable screens.
    -   `MainActivity.kt`: The main entry point of the application.
    -   `TimerViewModel.kt`: The view model that handles the timer logic and state.
    -   `NumberPicker.kt`: The screen for setting the rest time and number of sets.
    -   `ActivityPhase.kt` and `TimerState.kt`: Enum classes that define the different states of the application.
-   **`previews` package:** Contains composables for previewing different UI states in Android Studio.
-   **`theme` package:** Contains the theme for the application.

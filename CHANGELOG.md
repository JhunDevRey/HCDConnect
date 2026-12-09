# Changelog

All notable changes to HCDConnect are listed here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). The app uses the `versionName` in `app/build.gradle.kts` as its version number.

## [Unreleased]

### Changed

- README screenshots now show the new design.

### Fixed

- Event reminders now follow an event you're going to when it's moved while the app is closed:
  - **Moved later:** the reminder no longer arrives early. It waits until an hour before the new time.
  - **Moved earlier:** the reminder is no longer lost. Until the reminder is due, the app checks the event at least every 6 hours. If the move is noticed too late for the usual hour's notice, the reminder shows right away, as long as the event hasn't started.

## [1.3.0] - 2026-12-03

### Changed

- New look for the sign-in, register, dashboard and New Event screens:
  - **Sign in / Register:** the logo sits beside the HCDConnect name, and the form is left-aligned with a label above each field. Fields and the main button are rounded pills.
  - **Dashboard:** a white header with the logo, the app name and your role. **Upcoming / Past** is now a segmented switch, and the filter chips are outlined pills (maroon outline and tick when selected). Event cards are warm grey with rounded corners, clock and pin icons for the date and place, and an outlined status badge: maroon for Upcoming/Ongoing, green for Completed, red for Cancelled.
  - Card dates read like "3 Dec 2026 1:00 pm".
  - **New Event:** rounder fields and a pill **Save event** button.
- The page background is a cool near-white instead of cream.

## [1.2.0] - 2026-11-07

### Added

- A separate **Register** screen. Tap **Don't have an account? Register** on the sign-in screen, then enter your full name, school email, password and password confirmation. Only `@hcdc.edu.ph` addresses can register; existing accounts with other addresses can still sign in. The full name is saved to the user's Firebase profile and to `users/{uid}.fullName`.

### Changed

- The sign-in screen now only signs in. Registering moved to its own screen.
- `firestore.rules` lets users save an optional `fullName` (1–100 characters) on their own profile.
- README screenshots: a new **Signing in and registering** section with the sign-in, register and register-error screens. The sign-in screenshot moved there from the admin view.

## [1.1.0] - 2026-11-07

### Added

- Admins can see who RSVP'd to an event. On the event's details, tap **See who's going** under the count to list the emails of everyone going. Students and organizers still see only the count.
- Admins can delete users. In **Manage users & clubs**, tap a user, then **Delete this user**, then confirm. The user is signed out and blocked from the app, and their roles and RSVPs are removed. Events they posted stay. Admins can't delete themselves.
- A **Student** role label for signed-in users who aren't admins or organizers. It shows in the dashboard header and in **Manage users & clubs**, where it replaces "Member".
- A "Signed in as <email>" line at the top of the dashboard's ⋮ menu.
- README with features, setup, the Firestore data model, the password reset steps, and screenshots of the student, organizer and admin views.
- MIT license.
- This changelog.
- A contributing guide (`CONTRIBUTING.md`).
- A code of conduct (`CODE_OF_CONDUCT.md`), based on the Contributor Covenant 2.1.
- A security policy (`SECURITY.md`) that explains how to report vulnerabilities privately.
- Issue forms for bug reports and feature requests, and a pull request template.
- A GitHub Actions CI workflow that builds the app, runs the unit tests and lint on every push and pull request to `main`, and saves the debug APK.
- A release workflow. Pushing a version tag such as `v1.1.0` builds a signed release APK and publishes it as a GitHub release, with notes taken from this changelog.
- Release builds can take their signing key and version from environment variables. Local builds are unchanged.
- An `.editorconfig` with shared editor settings: UTF-8, LF line endings, 4-space indents (2 for YAML, JSON and Markdown), and a final newline.
- A `.gitattributes` that stores and checks out text files with LF endings (CRLF for `.bat` files), marks images, fonts, JARs and keystores as binary, and shows Kotlin function names in diffs.
- A `CODEOWNERS` file that asks @JhunDevRey to review every pull request, and marks security-sensitive files such as `firestore.rules`, the repositories and the workflows.
- A review checklist that a workflow posts as a comment on each new Dependabot pull request, since Dependabot doesn't use the pull request template.
- A `SUPPORT.md` with fixes for common problems and where to go for help.
- Dependabot, which checks weekly for Gradle library and GitHub Actions updates and opens grouped pull requests for them.

### Changed

- The dashboard header now shows only the role, such as "Organizer of Student Council". The email moved to the ⋮ menu. Before, long emails pushed the role off the edge of the header.
- The help text on **Manage users & clubs** now explains what students can do.
- Updated the build tools and libraries: Gradle 9.8.0, Android Gradle Plugin 9.4.1, AndroidX Core 1.19.1, Lifecycle 2.11.0, WorkManager 2.12.0, SwipeRefreshLayout 1.2.0 and Kotlin coroutines 1.11.0. The app now compiles against Android API 37 (Core 1.19 needs it). The target SDK stays at 36, so the app behaves the same on devices.

## [1.0] - 2026-10-01

First version.

### Added

- Sign in, create an account and reset a forgotten password with Firebase Authentication (email and password).
- Events dashboard with Upcoming and Past tabs, search, club filter chips and pull to refresh.
- Event details with RSVP ("I'm going"), add to calendar and share.
- A reminder notification an hour before events you've RSVP'd to.
- Event statuses: Upcoming, Ongoing, Completed and Cancelled. Events that have started show as Completed automatically.
- Event times always shown and entered in campus time (Asia/Manila).
- Roles:
  - Admins manage every event, club and user.
  - Organizers post and manage events for their one club.
  - Everyone else can view events and RSVP.
- **Manage users & clubs** screen for admins.
- Firestore security rules that enforce the same roles.
- HCDC maroon and gold theme with the Lato font, in light and dark mode.

[Unreleased]: https://github.com/JhunDevRey/HCDConnect/compare/v1.2.0...main
[1.2.0]: https://github.com/JhunDevRey/HCDConnect/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/JhunDevRey/HCDConnect/compare/a6be791...v1.1.0
[1.0]: https://github.com/JhunDevRey/HCDConnect/commit/a6be791

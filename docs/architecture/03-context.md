---
title: 3. Context and scope
last_updated: 2026-12-23
---

# 3. Context and scope

[Docs](../README.md) › Architecture › Context

Prana has almost no external context by design. The only outside touch points are
what the phone offers (sharing, email, notifications, files and the home screen), a static web page that
hands shared group links to the app, and the places you install it from.

## System context (C4 level 1)

```mermaid
C4Context
    title System Context - Prana

    Person(user, "Practitioner", "Counts japa, sets goals and groups")
    Person(friend, "Friend", "Receives a shared group link")

    System(prana, "Prana app", "Offline japa counter on Android and iOS")

    System_Ext(os, "Phone OS", "Share sheet, haptics, sound, reminder alarm and notification, email and store intents")
    System_Ext(pages, "GitHub Pages", "Privacy policy and g.html link hand-off page")
    System_Ext(gh, "GitHub Releases", "Hosts signed Prana.apk")

    Rel(user, prana, "Counts, edits, shares")
    Rel(prana, os, "Shares links, plays click, vibrates, reminds")
    Rel(friend, pages, "Opens group link")
    Rel(pages, prana, "Hands off prana://group?...")
    Rel(user, gh, "Downloads app")
```

## External interfaces

| Interface | Direction | Format |
| --- | --- | --- |
| Group link (app) | in / out | `prana://group?n=<name>&t=<target>[&d=<yyyy-MM-dd>][&s=<description>]` |
| Group link (web) | out | `https://shiva-vashi.github.io/Prana-App/g.html?…` with the same query |
| Privacy policy | out (link) | `docs/privacy-policy.md` served by GitHub Pages |
| Reminders | out | OS notification; generic text, never a count's name (`ReminderController`) |
| Feedback, updates, sharing the app | out | Email draft, download page and share sheet (`PlatformActions`) |
| Backup file | in / out | JSON file the user chooses (`BackupFilePicker`), see [data models](../reference/data-models.md#backup-file) |
| Crash report | out | Email draft with the report attached, or the share menu, only when the user sends it (`SendReport`) |
| Widget (Android) | in | Buttons on the phone's home screen that open a page (`ShortcutsWidget`) |

Group links carry only the group's name, description, target and date, never counts or
progress. Those leave the app only in a backup file the user saves. See [data models](../reference/data-models.md#group-share-links).

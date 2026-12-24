---
title: 1. Introduction and goals
last_updated: 2026-12-23
---

# 1. Introduction and goals

[Docs](../README.md) › Architecture › Introduction

## Purpose

Prana is a devotional app for counting japa (mantra repetitions). You create named
counts, tap to count, set goals, and group counts toward a shared target with an
optional date. The app is fully offline: no internet permission, no accounts and
no analytics.

Prana is Android-first and built on Kotlin Multiplatform (KMP) with Compose
Multiplatform. The same shared code also runs on iPhone. Planned later features
are a scripture reader and a regional calendar (panchang), each as its own
`:feature:*` module.

## Main features (v1.1.0)

| Feature | What it does |
| --- | --- |
| Counts | Named counts with an optional goal. A count locks once its goal is reached. |
| Views | Big Plus, Big Minus (counts down from the goal, past zero) and Classic. |
| List | Sort by count, start date or title. Rename, reset, delete with undo. |
| Groups | Shared target across counts, optional target date, days left and daily pace. |
| Group links | Share a group as a link; the receiver imports it. Counts never travel. |
| Insights | Daily totals chart per group and per count; a count also shows its streaks, best day and average. |
| Feedback | Click sound and haptics for every button (global setting) and for counting (per count or the global default). Night mode. |
| Reminders | Up to 8 gentle notifications, each at a local time on chosen days, once or repeating within set hours, for japa or a sankalpa. None by default. |
| Counting aids | Malas of 108, screen kept on while counting, and counting with the volume keys (Android only). |
| Eyes-closed counting | A near-black full screen: tap adds one, swipe left undoes one, hold leaves. A pulse marks each quarter of a mala. |
| Sankalpa | A vow of up to 10 daily actions the user ticks, for 1 to 365 days, with 21, 40 and 108 as quick choices. Missed days are marked, or start it again. |
| Lotus | A pond with four sections that grows with all japa: a red flower for every mala, and 100 flowers of one colour become one of the next (yellow, blue, violet). A summary shows it in numbers, and its total can be edited. |
| Breath and Om timer | Even, box or Om breathing for 0.1 to 60 minutes, with 3, 5 and 10 as quick choices, 2 to 20 seconds for each side of the box, 7, 14, 21, 28 or 35 seconds for an Om divided over A, U and M, each twice as long as the one before, a guiding circle and a pulse at each phase. |
| Silence | A countdown of 0.1 to 180 minutes with a bell at its end; a tap counts a thought. Then a ring of 108 beads shows when they came, and a form asks for thoughts, attempts to regain calm and a note. A graph over 30, 90 or 360 days, and every past session. |
| Shortcuts | Up to 5 at the top of Home, to pages, counts, groups, sankalpas and breathing rhythms. |
| Widget | On the Android home screen: buttons for the sections the user chooses, and Home's shortcuts. |
| Backup | Everything but the reminders in a file the user chooses, and restored from it. |
| Crash reports | Kept on the phone; the user can read, send or delete the last one. |
| Languages | English, Hindi and Telugu. |

## Quality goals

| Priority | Goal | Meaning for Prana |
| --- | --- | --- |
| 1 | Privacy | Nothing leaves the device. No network permission at all. |
| 2 | Reliability | A tap is never lost. Writes are transactional; errors are shown, not swallowed. |
| 3 | Maintainability | New features copy the counter's module pattern without touching others. |
| 4 | Portability | Business logic and UI are shared, so iOS needs only a thin shell. |
| 5 | Responsiveness | Counting feels instant; database work runs off the main thread. |

## Stakeholders

| Who | Concern |
| --- | --- |
| Users (practitioners) | Simple, fast counting that never loses data |
| Maintainer (developer) | Clear module boundaries, fast CI, one-command setup |
| Shiva Vashi (publisher) | Signed releases on GitHub until the Google Play listing is live, then Google Play only |

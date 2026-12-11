<!-- markdownlint-disable MD033 MD041 MD013 -->
<div align="center">

# Tohru

A task management app that prioritizes simplicity, speed, and data ownership.

[English](README.md) | [Tiếng Việt](README.vi.md)

[![CI](https://github.com/TohruTodo/Tohru-android/actions/workflows/ci.yml/badge.svg)](https://github.com/TohruTodo/Tohru-android/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/TohruTodo/Tohru-android)](https://github.com/TohruTodo/Tohru-android/releases)
[![License](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE)

  <a href="https://github.com/TohruTodo/Tohru-android/releases/latest"><img src="https://github.com/NeoApplications/Neo-Backup/blob/034b226cea5c1b30eb4f6a6f313e4dadcbb0ece4/badge_github.png?raw=true" alt="Get it on GitHub" height="80"></a>&nbsp;
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/TohruTodo/Tohru-android"><img src="https://github.com/bikram-agarwal/ObtainX/blob/main/docs/assets/badge_obtainium.png?raw=true" alt="Get it on ObtainX" height="80"></a>

Android 8.0 (API 26) or later.

</div>
<!-- markdownlint-enable MD033 MD041 MD013 -->

## About

Tohru is a fast, file-based task manager built around Markdown and Git.

Groups and topics map to folders, and task state follows the filesystem.
Every save becomes a local commit. Sync explicitly with any Git remote when
you choose to.

### Features

- Groups, topics, done and archive folders
- Markdown descriptions, checklists, and links
- Detail editor with Markdown preview, outline, and find
- Quick add, quick edit, and a quick task overlay
- Search, group and topic filters, manual ordering
- Local commits and explicit Git fetch, pull, push, and sync
- Conflict handling with both sides preserved
- ZIP import and export
- Settings backup without credentials or repository paths

Data stays in plain files. No account or proprietary server is required.

## Screenshots

<!-- markdownlint-disable MD033 MD013 -->
<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01-board.png" alt="Task board" height="360">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02-task-detail.png" alt="Task detail" height="360">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03-git.png" alt="Git panel" height="360">
</p>
<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04-history.png" alt="Git history" height="360">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/05-archive.png" alt="Archive" height="360">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06-settings.png" alt="Settings" height="360">
</p>
<p>
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/07-board-dark.png" alt="Task board in dark mode" height="360">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/08-task-detail-dark.png" alt="Task detail in dark mode" height="360">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/09-git-dark.png" alt="Git panel in dark mode" height="360">
</p>
<!-- markdownlint-enable MD033 MD013 -->

## Documentation

- [Guide](docs/guide.md): features, sync, permissions, and build.
- [Contract](https://github.com/TohruTodo/Tohru-contract): task format, read
  model, and shared fixtures.
- [F-Droid](docs/fdroid.md): versioning, store metadata, and submission.
- [Product guidelines](https://github.com/TohruTodo/Tohru-docs): product
  philosophy and development rules.
- [License](LICENSE): GPL-3.0-or-later.

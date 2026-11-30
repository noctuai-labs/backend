# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

### Changed

### Deprecated

### Removed

### Fixed

### Security

### Maintenance

## [2.0.28] - 2024-03-28

### Changed

- renamed `AlarmingEventEnded` Kafka topic to `AlarmEnded`

## [2.0.27] - 2024-03-26

### Added

- added `state` flag to `AlarmingEvent` kafka event with possible values [`NEW`, `CONTINUED`]

### Fixed

- Fixed incorrect tracking of continued alarm state for PPE alarming

## [2.0.26] - 2024-03-25

### Maintenance

- version updates: Kotlin, Spring Boot, Gradle wrapper, gradle plugins
- code formatting


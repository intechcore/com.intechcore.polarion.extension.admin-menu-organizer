# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Releases before 0.1.3 are listed on the
[GitHub releases page](https://github.com/intechcore/com.intechcore.polarion.extension.admin-menu-organizer/releases).

## [Unreleased]

## [1.0.1] - 2026-12-12

- Maintenance release: dependency and CI updates.

## [1.0.0] - 2026-12-08

### Changed
- **Breaking:** the extension requires Polarion 2612. It builds on
  `ch.sbb.polarion.extension.generic` 17.0.1. Polarion 2606 gets fixes in the 0.1.x releases.

### Fixed
- "Sections in alphabetical order" had no effect on Polarion 2612: the extension did not find the
  HiveMind registry behind the Guice platform of Polarion 2612.

### Removed
- The option "Pages in the order the extension defines them". Polarion 2612 keeps the declared
  order of the Administration menu itself. A stored value of the option is ignored.

## [0.1.4] - 2026-10-16

### Changed
- Releases are published to Maven Central.
- GitHub releases carry the pom as well.

## [0.1.3] - 2026-10-16

### Added
- A save of the menu order that does not reach the menu is reported. The Menu Order page shows the
  message, and the saved options still apply at the next start of Polarion.

### Changed
- The extension builds on `ch.sbb.polarion.extension.generic` 16.3.0.
- The repository is public, with a security policy, contribution guidelines and this changelog.
- The project holds the OpenSSF Best Practices passing badge.
- GitHub releases carry a signed build provenance bundle (`*.intoto.jsonl`). Their notes come
  from this changelog.

<p align="center">
  <img src="dhlogo.png" alt="Distant Horizons modernized logo" width="128" />
</p>

# Distant Horizons modernized (NeoForge 1.21.1)

> **Important Notice — Modified Derivative Fork:**
> **Distant Horizons modernized** is a **modified fork** of [**Distant Horizons**](https://gitlab.com/distant-horizons-team/distant-horizons/) (original work Copyright © 2020–2026 James Seibel and Distant Horizons contributors, licensed under GNU LGPL v3.0).
> It is an independent project and is **not** affiliated with or supported by the upstream Distant Horizons team. Please report bugs for this fork on the [GitHub Issue Tracker](https://github.com/oasjk/distant-horizons-modernized/issues), not to upstream Distant Horizons.

## Summary of Modifications from Upstream Distant Horizons

* **Target Focus:** Stripped to **Minecraft 1.21.1 (NeoForge)** only (removed Fabric, Forge 1.7/1.12/1.16+, other MC version configs, Forgix multi-loader packaging, and legacy CI/build scripts).
* **Updater Removed:** Removed the upstream Modrinth/GitLab auto-updater, changelog fetcher, and update notification UI so this fork never downloads or prompts updates from upstream Distant Horizons releases.
* **Memory (RAM) Optimizations:** Bounded and trimmed `PhantomArrayListPool` backing arrays, reduced directional adjacent `FullDataSourceV2` allocations from 4,096 column lists to 64, lazily allocated/rebuilt `FullDataPointIdMap` lookup hash maps (and eliminated duplicate-ID growth on merge), tightened `DelayedDataSourceSaveCache` flush intervals, released child buffers across out-of-bounds `LodQuadTree` subtrees, and bounded tint color caches.
* **CPU & High-Speed Loading Optimizations:** Added per-pass caching and zero-allocation culling in `CloudRenderHandler`, version-gated 7-matrix copies in `DhApiRenderParam`, packed `GlGenericObjectVertexContainer` attributes into a single interleaved VBO with per-container VAO caching and uniform caching, reduced redundant `glPolygonMode` / shader `bind()` / GL4.3+ `vbo.bind()` calls, added per-connection SQLite `PreparedStatement` caching, and prioritized near 256-block rings first in `LodQuadTree` loading for fast travel (up to 100 blocks/s).
* **Rebranding & Assets:** Renamed to **Distant Horizons modernized** and uses `dhlogo.png` (plus derived `logo.png`, `icon.png`, and `button.png`), a modified version of the original Distant Horizons logo licensed under **CC BY-SA 4.0**.

## License & Attribution

* Code is licensed under the **GNU Lesser General Public License v3.0 (LGPL-3.0)** incorporating **GNU GPL v3.0** — see [LICENSE.LESSER.txt](LICENSE.LESSER.txt) and [LICENSE.txt](LICENSE.txt).
* The logo (`dhlogo.png` and derived icon/button assets) is a **modified version of the original Distant Horizons logos © 2024 by Pankakes** and is licensed under **CC BY-SA 4.0** (https://creativecommons.org/licenses/by-sa/4.0/) — see [LICENSE-LOGOS.txt](LICENSE-LOGOS.txt).
* Full attribution, upstream credits, and bundled third-party library licenses are documented in [NOTICE.md](NOTICE.md).
* Repository: https://github.com/oasjk/distant-horizons-modernized

## Building from Source (Minecraft 1.21.1 NeoForge)

### Prerequisites
* **JDK 25** (required by the Gradle daemon toolchain) and **JDK 21** (required to compile Minecraft `1.21.1`).

### Commands
* Build the NeoForge mod JAR:
  ```bash
  ./gradlew :neoforge:assemble
  ```
  Output JAR (`DistantHorizonsModernized-neoforge-3.3.5-modernized-1.21.1.jar`) is written to `neoforge/build/libs/`.
* Run core unit tests:
  ```bash
  ./gradlew :core:test
  ```

# Attribution, Modification & License Notices — Distant Horizons modernized

**Distant Horizons modernized** is a modified derivative fork of **Distant Horizons**, stripped and tuned specifically for **Minecraft 1.21.1 (NeoForge)** with low-RAM, CPU, and high-speed LOD loading optimizations.

## 1. Software License (GNU LGPL v3.0 / GNU GPL v3.0)

* **Original Work:** Distant Horizons — Copyright (C) 2020–2026 James Seibel and Distant Horizons contributors  
  Upstream Repository: https://gitlab.com/distant-horizons-team/distant-horizons/  
  Core Subproject: https://gitlab.com/distant-horizons-team/distant-horizons-core/
* **Original Authors Credited:** James Seibel, Leonardo Amato, Cola, coolGi, Ran, Leetom, pshsh, Karnatour, and all upstream contributors.
* **Modified Work:** Distant Horizons modernized (NeoForge 1.21.1) — modified 2026.  
  Fork Repository: https://github.com/oasjk/distant-horizons-modernized

This software is licensed under the **GNU Lesser General Public License, Version 3 (LGPL-3.0)**, incorporating **GNU General Public License, Version 3 (GPL-3.0)**. Complete verbatim copies of both licenses are provided alongside this notice in `LICENSE.LESSER.txt` and `LICENSE.txt`.

In accordance with LGPL-3.0 Section 2 / Section 4 and GPL-3.0 Section 5:
1. All original copyright and license headers are preserved in the source files.
2. This file gives prominent notice that the Library has been modified for **Distant Horizons modernized** (removing non-NeoForge-1.21.1 targets and the upstream auto-updater, and adding memory/CPU/loading optimizations).
3. When publishing or redistributing compiled JAR artifacts, make the complete corresponding source code of **Distant Horizons modernized** available under the same LGPL-3.0 terms.

## 2. Logo & Icon License (CC BY-SA 4.0)

* The mod logo and icon (`dhlogo.png`, `assets/distanthorizons/logo.png`, `assets/distanthorizons/icon.png`, and the derived options button sprite `assets/distanthorizons/textures/gui/button.png`) are a **modified version** of the original **Distant Horizons logos © 2024 by Pankakes**, originally licensed under **CC BY-SA 4.0**.
* Under the ShareAlike requirement, this modified logo and its derived assets remain licensed under **Creative Commons Attribution-ShareAlike 4.0 International (CC BY-SA 4.0)**: https://creativecommons.org/licenses/by-sa/4.0/
* See [LICENSE-LOGOS.txt](LICENSE-LOGOS.txt) for details.

## 3. Bundled Third-Party Open Source Libraries

* **sqlite-jdbc** (`org.xerial:sqlite-jdbc`) — Apache License 2.0 (relocated under `dh_sqlite`)
* **Zstd-JNI** (`com.github.luben:zstd-jni`) — BSD 2-Clause License (relocated under `dhcomgithubluben`)
* **LZ4 for Java** (`org.lz4:lz4-java`) — Apache License 2.0 (relocated under `DistantHorizons.libraries.jpountz`)
* **XZ for Java** (`org.tukaani:xz`) — Public Domain (relocated under `DistantHorizons.libraries.tukaani`)
* **NightConfig** (`com.electronwill.night-config`) — GNU LGPL v3.0 (relocated under `DistantHorizons.libraries.electronwill.nightconfig`)
* **SLF4J** — MIT License (relocated under `DistantHorizons.libraries.slf4j`)

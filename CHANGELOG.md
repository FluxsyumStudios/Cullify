# 📋 Changelog / Update Log

All notable changes to **Cullify** are documented here.

## [2.0.0] - 2026-12-27

Rewritten from scratch.

### Changed
* **Plants no longer disappear.** Distant plants change little by little, each one at its own moment, instead of being removed and added back. What is behind the camera changes first.
* **Walking no longer rebuilds chunks all the time.** Before, every section on the culling border was rebuilt every 6 blocks, and every section that came into range was built twice. Now a section is rebuilt only when it changes level, a few per tick, and new chunks get the right level the first time.
* **Joining a world no longer reloads all chunks twice.**
* **New settings screen** with an animated preview of the field, mouse wheel and arrow key control, and right-click to restore a value. The same screen opens from Mod Menu, the mods list and Sodium.
* **Settings start fresh** in `config/cullify.json`. The old file is not read.
* **New logo.**
* Smaller jars: about 85 KB instead of up to 7.8 MB. The old logo was stored twice at full size.

### Added
* Minecraft 26.4.1 on Fabric, NeoForge and Forge.
* Fabric for Minecraft 1.20.1.
* Plants from other mods are recognised by the shape of their model.
* `excluded` list in the config file.

### Removed
* The eight culling shapes, Smart Scale, light-aware culling, the debug HUD and the benchmark report files.

### Fixed
* Unexpected Sodium versions no longer crash the game at startup: the effect turns off instead.
* Forge 1.20.1 no longer marks servers without Cullify as incompatible.

---

## [1.4.5] - 2026-07-13

### 🐛 Bug Fixes (Calculation Logic)
* **📐 Shape Classification Fix (TRIANGLE / STAR)**: The chunk-section classifier used unsigned (mirrored) distances, so asymmetric shapes were evaluated as if every section sat in the positive quadrant. Sections behind the player could be wrongly marked "fully kept" (vegetation never culled) or wrongly culled. The classifier now receives signed section bounds and matches the per-block shape math exactly on every side of the player.
* **⬡ Hexagon Over-Culling Fix**: The fast radial rejection used the configured limit as the culling radius, but the hexagon's farthest corners extend to ~115% of the limit. Sections near the hexagon's Z-extremes were culled while still inside the visible shape. The rejection now uses the true circumradius.
* **⭐ Star Concavity Fix**: The star shape is concave (union of two triangles), so a section whose four corners are inside the union is not necessarily fully inside. Sections are now only marked "fully kept" when all corners sit inside the same triangle.
* **🎲 LOD Hash Quality**: Completed the fmix64 finalizer (both multiply rounds) in the deterministic LOD density hash, removing visible stripe patterns in thinned vegetation at low density settings.

### ⚡ Performance Optimizations
* **♻️ Shared Section Classifier**: Unified the duplicated section-classification math from `ClientEventHandler` and the Sodium `LevelSlice` mixin into a single, corrected implementation in `CullifyMod`.
* **🟰 Equal-Distance Reuse**: When grass/flower/other culling distances are equal (the default), the section classifier now computes the result once and reuses it, skipping up to 2/3 of the classification work.
* **🖱️ Hit-Outline Early-Out**: The block-outline mixin now checks the cached enable flags before fetching the block state, removing per-frame config lookups.
* **💾 Atomic Config Saves** *(Fabric)*: The config file is written to a temp file and atomically moved into place, so a crash mid-save can never corrupt `cullify.json`.

---

## [1.4.0] - 2026-07-12

### ✨ New Features
* **🎬 Cinematic Benchmark Camera**: Added `/cullify benchmark start <seconds>`. The mod will now lock your movement and rotate the camera 360° automatically, ensuring perfectly accurate performance comparison tests.
* **📊 Gorgeous Results Screen**: After finishing a benchmark, you are greeted with a beautiful glassmorphic screen showing your FPS gains, 1% Lows (stability), and how many plants were culled.

### ⚡ Performance & Stability (Fewer Stutters!)
* **🚶 Smooth Walking**: Increased the threshold for updating culled chunks. The game no longer aggressively rebuilds chunks with every step, completely removing stutters at higher render distances (like 12+ chunks).
* **🧠 Rebuilt Culling System**: Replaced the old heavy memory grid with a smart bounding-box math system. This saves a huge amount of RAM and makes plant scanning hundreds of times faster.
* **🧹 Micro-Stutter Fix**: Stopped allocating temporary blocks in memory during culling calculations. This prevents Java memory dumps, leading to much smoother frame rates.
* **🚀 Faster Double-Tall Plants**: Caching properties of tall grass and large flowers is now instant, reducing CPU overhead in heavy biomes.
* **💻 Less CPU Usage**: Background world checks now trigger less frequently, leaving more CPU power for actual rendering.

---

## [1.3.1+mc1.21.1] - 2026-07-03

### ➕ Added / New Features
* **🎛️ Draggable Sliders**: Replaced the old distance click-cards with smooth, draggable sliders in the config menu.
* **💚 Sodium Slider Integration**: Added the "LOD Density" slider option natively inside the Sodium settings page.
* **🎨 Custom Glassmorphic UI**: Redesigned the config menu screen with a premium dark theme, animated culling shape previews, glowing green neon borders, and rich tooltips.
* **🌐 Better Translations**: Added full localization support for 13 languages.

### 🐛 Bug Fixes
* **🔧 Fixed Startup Crash**: Fixed a game crash on startup if Vanillin mod was not installed.
* **⚡ Concurrency Protection**: Fixed rare background crashes when loading/unloading chunks.
* **🔍 Voxel Grid Flickering Fix**: Fixed block rendering flickering issues when moving fast by using atomic swaps.
* **📐 LOD Block Outline Fix**: Fixed block outline wireframes showing up on invisible plant spaces where blocks were culled.
* **🧹 Cache Section Fix**: Fixed cached section states being deleted too early under background thread latency.
* **🔄 Math.abs Random Bug**: Fixed a math overflow bug in the LOD generator causing uneven plant density distribution.

### ⚡ Performance Optimizations
* **📦 Memory Double-Buffering**: Reuses voxel grid memory arrays instead of allocating 2MB buffers repeatedly, saving RAM and avoiding GC micro-stutters.
* **⚙️ Fast-Path Plant Check**: Replaced slow registries checks with quick direct Java class checks for 99% of plant lookups.
* **🎮 UI Optimization**: Cached visual glow animation math so it runs once per frame instead of calculating per option card.
* **⛓️ Debounced Reload**: Consecutive config changes now trigger exactly one world redraw instead of reloading the world multiple times.

---

## [1.2.0+mc1.21.1] - 2026-06-28

### 🎨 Visual & Assets Updates
* **🏷️ New Mod Logo**: Updated the mod logo (`Cullify.png`) to a new high-resolution 2048x2048 design. Replaced the mod list icon, Custom HUD overlay icon, and menu screens.
* **🖼️ Sodium Sidebar Icon**: Configured the Cullify option tab inside the Sodium menu to display the custom mod icon natively next to the tab name (`setNonTintedIcon`).

### 📈 Benchmark & Performance Profiling
* **⏱️ Two-Phase Comparison Benchmark**: The `/cullify benchmark start <seconds>` command now triggers an automated, two-phase comparative benchmark:
  * **Phase 1**: Temporarily disables Cullify and measures rendering performance (warmup + recording).
  * **Phase 2**: Re-enables Cullify and records performance under the same conditions.
* **📊 Detailed FPS Metrics**: Tracks precise frame times to calculate Average FPS, Minimum/Maximum FPS, and critical gaming benchmarks (1% low and 0.1% low frame rates).
* **📄 Interactive Summary & File Links**: Generates a side-by-side comparison report text file, displays a colorized chat summary with performance gain percentages, and prints a clickable file link in chat to open the report instantly.

### 🧪 Sodium & Compatibility Improvements
* **⚡ Native Sodium Options**: Fully resolved the startup crash related to duplicate mod ID entries (`IllegalArgumentException` in `ConfigManager.registerConfigs`) under Sodium 0.8.x. Removed redundant annotations and unified option registering through standard `neoforge.mods.toml` mod properties.
* **📦 Element Name Translation**: Integrated element translation support (`setElementNameProvider`) for the Culling Shape enum, and provided translations for all geometric shapes in English and Brazilian Portuguese.
* **⚙️ Default Values & Storage Handlers**: Fully populated option builders with proper default values and background storage handlers (`ClientEventHandler::scheduleDebouncedSave`) to prevent `NullPointerException` during Sodium configurations setup.

### 🌐 Localization & Translations
* **🇧🇷 Translation Coverage**: Added missing translation keys (`cullify.options.page` and shapes names) for both English (`en_us.json`) and Portuguese (`pt_br.json`).

---

## [1.0.1]

### ✨ New Features
* **📉 LOD Density Filter**: Added a deterministic, flicker-free density filter (`lodDensity` in config) that thins out vegetation in the outer 50% of the culling boundary. Available settings: `OFF`, `75%`, `50%`, and `25%`.
* **🌿 Double-Tall Block Synchronization**: Double-block plants (e.g., Tall Grass, Large Ferns, Sunflowers, Peonies) now calculate their culling state using the lower block's position, ensuring both halves are always kept or culled in perfect sync.
* **🌐 Brazilian Portuguese Localization**: Full translation support added (`pt_br.json`) for all config keys, buttons, tooltips, and menus.

### 🧪 Sodium & UI Integrations
* **⚙️ Sodium Config UI Integration**: The **Culling Shape** selection is now dynamically registered directly into the Sodium Options Menu screen when Sodium is detected at runtime.
* **🔘 Screen Options**: Added the new **LOD Density** selector directly to the custom Cullify GUI Config Screen (`K` menu).

### ⚡ Performance & Thread-Safety Optimizations
* **🔒 Thread-Safe Render Updates**: Section rebuild triggers (`invokeSetSectionDirty`) are now safely queued and executed on the client's main thread instead of worker threads, avoiding concurrency issues.
* **🚀 Configuration Cache**: Cached configuration properties (`cachedEnabled`, `cachedShape`, `cachedCullGrass`, etc.) directly on the JVM heap to avoid expensive, high-frequency `ModConfigSpec.Value.get()` calls in hot rendering loops.
* **📦 Lazy Section Vegetation Scan**: Implemented a lazy check (`cullify$hasVegetation` cache) in the `LevelSlice` mixin to quickly skip empty sections that do not contain any target plant blocks.

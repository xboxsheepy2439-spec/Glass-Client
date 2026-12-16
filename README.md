# Glass Client (Fabric 1.21.11)

Batch 1: build system, GitHub Actions, event bus, feature/setting system, JSON persistence, keybind polling and six starter features.
Pending batches: Render2DUtil + shaders, ClickGUI, Glass HUD, GlassSkinOverlay, remaining features and mixins.

NOTE: this was written without compiling (no network in the authoring sandbox). Run `./gradlew build` and fix any
Yarn-mapping drift. Verify `yarn_mappings` in gradle.properties against https://fabricmc.net/develop.
No local Gradle needed: the GitHub Actions workflow installs Gradle 8.14 and builds for you.

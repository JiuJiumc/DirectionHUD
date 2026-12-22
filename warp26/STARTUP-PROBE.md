# Local startup probe fix

Base: DirectionHUD b11704c24a650cdc35f5fedeaaebeaac3f6650a2 (2.1.14+26.2).
Test line: 2.1.15-dev.1+26.2, local delivery only.
Reviewed origin jiujiu/26.2=f76e095 and UI test branch=9f4d8bb;
upstream DirectionHUD master=50a912d. Local formal UI changes are intentionally retained.

IntegrationManager.java is source-vendored from Artillex-Studios/AxIntegrations
12b4f7ac8b624665dc3d1e8517decf8110c9fc8d (34), GPL-3.0;
the reviewed latest 12c7126 has identical IntegrationManager source.
Normal javac + Maven Shade compile this source; no .class edits or injection.
Only native enable predicate order and built-in provider presence gating change.
Experience/Level and externally supplied integrations retain their own contracts.
ExcellentClaims historical naming and case-insensitive plugin names are handled.
Hook timing measures execution within this plugin, excluding global queue wait.
No scheduler, watchdog, currency, UI, database or player-data setting is changed.

Build with Java 25: mvn -f warp26/pom.xml clean verify
Keep paper26/libs compile-only JiuJiuLib and PlugManX dependencies.
Do not push or publish this repository or artifact.

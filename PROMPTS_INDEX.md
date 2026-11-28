# PicZipTo: Übersicht aller Codex-Prompts

## Empfohlener Start

`CODEX_START_PROMPT.md` ist der Hauptauftrag. Er lässt Codex die Dokumentation lesen und M0 + M1 implementieren. Alternativ können M0 und M1 separat mit den ersten beiden Einzelaufträgen umgesetzt werden. **Nicht Hauptauftrag und Einzelaufträge gleichzeitig als unabhängige Aufgaben starten.**

| Reihenfolge | Datei | Ergebnis |
| --- | --- | --- |
| Start | [`CODEX_START_PROMPT.md`](CODEX_START_PROMPT.md) | Projekt verstehen, M0 + M1 konkret bauen |
| Einzelauftrag 1 | [`prompts/01_BOOTSTRAP_M0.md`](prompts/01_BOOTSTRAP_M0.md) | Android-Studio-Projekt, Branding, APK |
| Einzelauftrag 2 | [`prompts/02_SHARE_M1.md`](prompts/02_SHARE_M1.md) | Foto empfangen, EXIF-Stempel, JPG, erneut teilen |
| Einzelauftrag 3 | [`prompts/03_EDITOR_M2.md`](prompts/03_EDITOR_M2.md) | HEIC, Firmenlogo, Rahmen, Profile |
| Einzelauftrag 4 | [`prompts/04_JPEGLI_M3.md`](prompts/04_JPEGLI_M3.md) | Jpegli als echten ARM64-Encoder integrieren und messen |
| Einzelauftrag 5 | [`prompts/05_TARGET_SIZE_M4.md`](prompts/05_TARGET_SIZE_M4.md) | KB/MB-Zielgröße, automatische Qualitätssuche, Profile |
| Einzelauftrag 6 | [`prompts/06_RELEASE_QA_M5.md`](prompts/06_RELEASE_QA_M5.md) | Tests, Robustheit, installierbare APK, Abschlussbericht |

Alle Einzelaufträge setzen `AGENTS.md` und die jeweils genannten Spezifikationen unter `docs/` voraus.

## Prioritätsregel

Der Standardworkflow darf auch nach der Jpegli-Integration schnell bleiben. Der System-JPEG-Encoder wird als Fallback beibehalten; mehrfaches Encodieren erfolgt nur im dafür aktivierten Zielgrößenmodus.

## Datensicherheit

Keine eigenen Markenbilder erzeugen, die zwei gelieferten PNGs nie verändern. Keine Originalfotos überschreiben, keine privaten Baustellenaufnahmen in Git einchecken. Die aktuelle Repository-Freigabe steht in der [Projekt-Governance](docs/11_PROJECT_GOVERNANCE.md).

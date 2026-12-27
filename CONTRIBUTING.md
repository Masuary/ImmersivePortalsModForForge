# Contributing

This repository is the **Immersive Portals for Vault Hunters** fork (Forge 1.18.2, branch `1.18-vh3r`).

- Issues and pull requests for Vault Hunters compatibility, vault windows, and fixes specific to this fork belong here: https://github.com/Masuary/ImmersivePortalsModForForge
- General Forge 1.18.2 or cross-platform Immersive Portals changes belong in the upstream repositories (`iPortalTeam/ImmersivePortalsModForForge` or `iPortalTeam/ImmersivePortalsMod`).

## Building

Gradle 7.3 requires JDK 17:

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew build --max-workers=8
```

Do not pass `--parallel` right after `clean` (mixin shadows can remain unobfuscated). Run `clean` and `build` as two separate commands. Keep Vault Hunters compat code free of Remastered-only or 3.22-only direct imports so older supported packs keep compiling (`./gradlew compileJava -Pthe_vault_fileid=8508967`).

# Third-party notices

## Gradle wrapper

The source distribution includes `gradlew`, `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar`. The scripts retain their original copyright and Apache 2.0 licence headers.

- `gradlew` — Copyright © 2015–2021 the original authors.
- `gradlew.bat` — Copyright 2015 the original author or authors.

See the [Gradle licence](gradle/wrapper/LICENSE) and [Gradle notices](gradle/wrapper/NOTICE) in the source repository. The wrapper downloads Gradle 8.10 for local builds. It is excluded from the plugin JAR.

## Client and test dependencies

- [RuneLite](https://github.com/runelite/runelite/tree/06b65dc29131b8e3eb831b4443fb9ab1bb90ee8f) provides the client API, widgets, configuration and overlays. The development build targets RuneLite 1.13.10 and includes RuneLite’s JShell module on the test runtime classpath. See the [RuneLite licence](https://github.com/runelite/runelite/blob/06b65dc29131b8e3eb831b4443fb9ab1bb90ee8f/LICENSE).
- The automated tests use [JUnit 4.13.2](https://github.com/junit-team/junit4/tree/r4.13.2) and [Mockito 4.11.0](https://github.com/mockito/mockito/tree/v4.11.0).

These dependencies are supplied separately from the plugin JAR.

## Old School RuneScape artwork

The [minimap comparison](docs/media/minimap-styles.png) and [orb illustrations](docs/media/orb-values.png) use Old School RuneScape artwork © Jagex. The plugin reads game sprites from the client at runtime. The illustrations are included only in the documentation.

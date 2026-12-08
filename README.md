# Geoviite

## Purpose

Geoviite is an application for Finnish Transport Infrastructure Agency. Its users are professional operators, and the
main purpose is:

- Storing and validating designed plans for railways, roads and waterways from various infrastructure projects
- Maintaining a nation-wide layout of railways for mapping purposes, using geometric data from the plans

## Modules and related documentation

- ui: Frontend code
- infra: Backend services and database initialization
- General documentation
    - [Code conventions](./CODE_CONVENTIONS.md)
    - See [LICENSE.txt](./LICENSE.txt)
    - [AI Use in Geoviite](./AI_USE.md)
    - Project documentation (in Finnish): [doc/readme.md](./doc/readme.md)

## Development

### Contributing

We thank you for your interest, but we are not currently looking for community contributions.

For reporting vulnerabilities or security defects, see [SECURITY.md](./SECURITY.md)

### Requirements

- IntelliJ Idea (Ultimate) (suggested, not a hard requirement)
    - Kotlin plugin
- JDK 25: Favor [Temurin](https://adoptium.net/temurin/releases/)
    - MacBook installation:
        ```
        brew install --cask temurin@25
        ```
    - After installing the JDK, make sure Idea uses it in: File -> Project Structure -> (Left bar) Platform Settings ->
      SDKs
- Docker
- Bash
- 7zip
- wget (in Mac)

### Running the application and tests

Run Gradle tasks from the `infra/` directory:

```bash
cd infra
```

- `./gradlew appDev` runs the backend and external API together.
- `./gradlew infraDev` runs the backend only; `./gradlew apiDev` runs the external API only.
- `./gradlew uiDev` starts the frontend development server; run it in a separate terminal.

The backend/API tasks (`appDev`, `infraDev`, and `apiDev`) start the local development database in Docker.

Run any of these test tasks:

- `./gradlew runUnitTests` runs unit tests.
- `./gradlew runIntegrationTests` starts and stops the local test database around integration tests.
- `./gradlew runE2ETests` starts the test backend and frontend, runs E2E tests, then stops them.

E2E tests require a locally installed Chrome version compatible with the project's Selenium version. To run a specific
test, add `--tests` with its fully qualified class name, for example:

```bash
./gradlew runUnitTests --tests "fi.fta.geoviite.infra.geometry.ElementListingTest"
```

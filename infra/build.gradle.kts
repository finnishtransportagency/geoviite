import com.github.jk1.license.filter.DependencyFilter
import com.github.jk1.license.filter.LicenseBundleNormalizer
import com.github.jk1.license.render.InventoryHtmlReportRenderer
import com.github.jk1.license.render.ReportRenderer
import com.github.psxpaul.task.ExecFork
import com.github.psxpaul.task.ExecJoin
import org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
import org.gradle.api.tasks.testing.logging.TestLogEvent.FAILED
import org.gradle.api.tasks.testing.logging.TestLogEvent.PASSED
import org.gradle.api.tasks.testing.logging.TestLogEvent.SKIPPED
import org.gradle.api.tasks.testing.logging.TestLogEvent.STANDARD_ERROR
import org.gradle.api.tasks.testing.logging.TestLogEvent.STANDARD_OUT
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.springframework.boot.gradle.tasks.run.BootRun
import com.github.psxpaul.task.JavaExecFork

val geotoolsVersion = "34.4"
val kotlinVersion = "2.4.21"
val awsSdkVersion = "2.59.14"

plugins {
    id("org.springframework.boot") version "4.1.2"
    id("io.spring.dependency-management") version "1.1.7"
    id("com.github.jk1.dependency-license-report") version "3.1.6"
    id("com.github.psxpaul.execfork") version "0.2.2"
    // Should match kotlinVersion above, but the val isn't usable in the plugins block
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.spring") version "2.4.21"
}

// Mockito's inline mock maker needs to attach as a Java agent. Since JDK 21, self-attaching is deprecated.
// See https://javadoc.io/doc/org.mockito/mockito-core/latest/org.mockito/org/mockito/Mockito.html#0.3
val mockitoAgent = configurations.create("mockitoAgent")

group = "fi.fta.geoviite"

version = "SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.VERSION_25
    toolchain { languageVersion.set(JavaLanguageVersion.of(25)) }
}

repositories {
    maven(url = "https://repo.osgeo.org/repository/release")
    mavenCentral()
}

configurations { all { exclude("org.springframework.boot", "spring-boot-starter-logging") } }

ext["selenium.version"] = "4.41.0"

dependencies {
    // Geoviite mainly uses Spring 4 default of Jackson 3 (version managed by spring), but some
    // dependencies also use the older Jackson 2. Versions 2 & 3 can co-exist safely.
    implementation(platform("com.fasterxml.jackson:jackson-bom:2.23.0"))

    // Spring Boot 4.1 manages Jetty core (jetty-bom) at 12.1.10, but wiremock-jetty12:3.13.2 pulls in
    // jetty-ee10-* at 12.0.30, causing NoSuchMethodError (e.g. Environment.ensure) from mixed Jetty versions.
    testImplementation(platform("org.eclipse.jetty.ee10:jetty-ee10-bom:12.1.15"))

    // Override versions for transitive deps with known vulnerabilities
    // Note: Idea dependency analyzer doesn't understand these, so it might show conflict warning for versions, but
    // these should still restrict the versions that actually get pulled.
    constraints {
        // Common libs that come with various versions in transitive deps -> explicitly set the version
        implementation("com.google.errorprone:error_prone_annotations:2.53.0")
        implementation("com.google.guava:guava:33.8.0-jre")
        implementation("com.google.code.findbugs:jsr305:3.0.2")
        implementation("javax.measure:unit-api:2.2")

        // org.springdoc:springdoc-openapi-starter-webmvc-ui:2.8.17 has a vulnerable transitive dependency
        implementation("org.apache.commons:commons-text:1.15.0")
        implementation("org.apache.commons:commons-lang3:3.22.0")
    }

    // Actual deps
    implementation("software.amazon.awssdk:cloudfront:$awsSdkVersion")
    implementation("software.amazon.awssdk:ssm:$awsSdkVersion")
    implementation("dev.openfeature:sdk:1.23.0")
    implementation("org.bouncycastle:bcpkix-jdk18on:1.87")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-log4j2")
    implementation("org.springframework.boot:spring-boot-starter-cache")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    runtimeOnly("org.springframework.boot:spring-boot-properties-migrator")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.0")
    implementation("org.jetbrains.kotlin:kotlin-reflect:$kotlinVersion")
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8:$kotlinVersion")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation("tools.jackson.dataformat:jackson-dataformat-yaml")
    implementation("com.zaxxer:HikariCP:7.1.0")
    implementation("org.flywaydb:flyway-core:11.20.3")
    implementation("org.flywaydb:flyway-database-postgresql:11.20.3")
    implementation("com.github.ben-manes.caffeine:caffeine:3.3.1")
    implementation("org.geotools:gt-main:$geotoolsVersion") {
        // Excluded as the license (JDL or JRL) compatibility is unconfirmed. We don't need this.
        exclude("javax.media", "jai_core")
        // jgridshift doesn't provide licensing information. We don't need it.
        exclude("it.geosolutions.jgridshift", "jgridshift-core")
    }
    implementation("org.geotools:gt-epsg-hsql:$geotoolsVersion") {
        // Excluded as the license (JDL or JRL) compatibility is unconfirmed. We don't need this.
        exclude("javax.media", "jai_core")
        // jgridshift doesn't provide licensing information. We don't need it.
        exclude("it.geosolutions.jgridshift", "jgridshift-core")
    }
    implementation("org.apache.commons:commons-csv:1.14.1")
    implementation("commons-io:commons-io:2.22.0")
    implementation("com.auth0:jwks-rsa:0.24.2")
    implementation("com.auth0:java-jwt:4.6.2")
    implementation("io.netty:netty-resolver-dns-native-macos:4.2.10.Final:osx-aarch_64")
    implementation("org.postgresql:postgresql:42.7.15")
    // Used by postgresql driver as runtime, but kotlin needs it at compile-time for nullability annotations
    compileOnly("org.checkerframework:checker-qual:3.55.1")
    implementation("jakarta.activation:jakarta.activation-api:2.1.4")
    implementation("jakarta.xml.bind:jakarta.xml.bind-api:4.0.5")
    implementation("com.github.davidmoten:rtree2:0.9.3")
    implementation("commons-validator:commons-validator:1.11.0") {
        exclude("commons-logging", "commons-logging")
        exclude("commons-collections", "commons-collections")
    }
    implementation("org.aspectj:aspectjweaver:1.9.27")
    implementation("org.jgrapht:jgrapht-core:1.5.3")
    implementation("com.fasterxml.uuid:java-uuid-generator:5.2.0")
    compileOnly("org.springframework.boot:spring-boot-devtools")
    runtimeOnly("org.glassfish.jaxb:jaxb-runtime:4.0.9")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-webmvc-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit:$kotlinVersion")
    // Version controlled by ext["selenium.version"] above. That one is needed to manage transitive spring deps as well.
    testImplementation("org.seleniumhq.selenium:selenium-java")
    testImplementation("org.wiremock:wiremock-jetty12:3.13.2")
    testImplementation("org.apache.httpcomponents.client5:httpclient5:5.6.5")
    testImplementation("io.projectreactor:reactor-test:3.9.0")
    testImplementation("javax.xml.bind:jaxb-api:2.3.1")
    // Explicit agent-jar for Mockito's inline mock maker, see the mockitoAgent configuration declaration above.
    mockitoAgent("org.mockito:mockito-core") { isTransitive = false }
}

licenseReport {
    renderers = arrayOf<ReportRenderer>(InventoryHtmlReportRenderer("report.html", "Backend"))
    filters =
        arrayOf<DependencyFilter>(
            LicenseBundleNormalizer()
            // ExcludeTransitiveDependenciesFilter(),
        )
    allowedLicensesFile = File("$projectDir/allowed-licenses.json")
}

tasks.withType<KotlinCompile> {
    compilerOptions {
        freeCompilerArgs = listOf("-Xjsr305=strict", "-Xconsistent-data-class-copy-visibility")
        jvmTarget.set(JvmTarget.JVM_25)
    }
}

fun registerDbRun(taskName: String, containerName: String, port: Int) {
    val dbImageName = "gvt-postgres"
    val dbImageDockerFile = "docker-images/geoviite-postgres"
    val dbName = "geoviite"
    val dbUser = "dev-geouser"
    val dbPassword = "dev-geouser-password"
    tasks.register<Exec>("${taskName}Run") {
        group = "geoviite db"
        description = "Ensures the $containerName database container is running"
        workingDir = rootProject.projectDir.parentFile
        commandLine(
            "bash",
            "-c",
            """
                set -e
                if ! docker image inspect $dbImageName:latest >/dev/null 2>&1; then
                    docker build -t $dbImageName $dbImageDockerFile
                fi
                if ! docker container inspect $containerName >/dev/null 2>&1; then
                    docker create \
                        --name $containerName \
                        --user 1000:1000 \
                        -p 127.0.0.1:$port:5432 \
                        --restart no \
                        -e POSTGRES_DB=$dbName \
                        -e POSTGRES_USER=$dbUser \
                        -e POSTGRES_PASSWORD=$dbPassword \
                        -e PGDATA=/var/lib/postgresql/data/pgdata \
                        --shm-size=1G \
                        $dbImageName:latest
                fi
                docker start $containerName
            """.trimIndent(),
        )
    }
    tasks.register<Exec>("${taskName}Stop") {
        group = "geoviite db"
        description = "Stops the $containerName database container"
        workingDir = rootProject.projectDir.parentFile
        commandLine(
            "bash",
            "-c",
            """
                set -e
                docker stop $containerName
            """.trimIndent(),
        )
    }
    tasks.register<Exec>("${taskName}Destroy") {
        group = "geoviite db"
        description = "Ensures the $containerName database container is removed including the image"
        workingDir = rootProject.projectDir.parentFile
        commandLine(
            "bash",
            "-c",
            """
                set -e
                echo "Removing database container: container=$containerName"
                docker stop $containerName
                docker rm "$containerName"
                docker image rm "$dbImageName"
            """.trimIndent(),
        )
    }
    tasks.register<BootRun>("${taskName}Clear") {
        group = "geoviite db"
        description = "Cleans and reinitializes the $containerName database container"
        dependsOn(tasks.named("classes"), tasks.named("${taskName}Run"))
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("fi.fta.geoviite.infra.InfraApplicationKt")
        environment("PID", "Geoviite")
        environment("DB_URL", "localhost:$port/geoviite")
        systemProperty("spring.profiles.active", "dev,datareset")
        systemProperty("geoviite.data.import", "false")
        enableAssertions = true
    }
}

registerDbRun("devDb", "geoviite-db", 5435)
registerDbRun("testDb", "geoviite-test-db", 5436)

tasks.register<BootRun>("infraDev") {
    group = "geoviite run"
    description = "Runs Geoviite with the local backend profile"
    dependsOn(tasks.named("classes"), tasks.named("devDbRun"))
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("fi.fta.geoviite.infra.InfraApplicationKt")
    environment("PID", "Geoviite")
    systemProperty("spring.profiles.active", "dev,noauth,backend")
    enableAssertions = true
}
tasks.register<BootRun>("apiDev") {
    group = "geoviite run"
    description = "Runs Geoviite with the external API profile"
    dependsOn(tasks.named("classes"), tasks.named("devDbRun"))
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("fi.fta.geoviite.infra.InfraApplicationKt")
    environment("PID", "Geoviite")
    systemProperty("spring.profiles.active", "dev,noauth,ext-api")
    enableAssertions = true
}
tasks.register<BootRun>("appDev") {
    group = "geoviite run"
    description = "Runs Geoviite with the local backend and external API profiles"
    dependsOn(tasks.named("classes"), tasks.named("devDbRun"))
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("fi.fta.geoviite.infra.InfraApplicationKt")
    environment("PID", "Geoviite")
    systemProperty("spring.profiles.active", "dev,noauth,backend,ext-api,full-app")
    enableAssertions = true
}
tasks.register<BootRun>("infraTestInteractive") {
    group = "geoviite run"
    description = "Runs Geoviite against the test DB with the e2e profiles, for running single UI tests"
    dependsOn(tasks.named("classes"), tasks.named("testDbRun"))
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("fi.fta.geoviite.infra.InfraApplicationKt")
    environment("PID", "Geoviite")
    systemProperty("spring.profiles.active", "dev,noauth,ratkotest,e2e,backend")
    systemProperty("spring.datasource.url", "jdbc:postgresql://localhost:5436/geoviite")
    enableAssertions = true
}

// execfork tasks hold a live Thread (forks) or a Task reference (joins), which the configuration cache can't store
listOf(JavaExecFork::class, ExecFork::class, ExecJoin::class).forEach { type ->
    tasks.withType(type.java).configureEach { notCompatibleWithConfigurationCache("execfork plugin") }
}

tasks.register<JavaExecFork>("infraTest") {
    group = "geoviite test internal"
    description = "Forks the e2e backend for runE2ETests; stopped when the build ends"
    dependsOn(tasks.named("classes"), tasks.named("testDbRun"))
    classpath = sourceSets["main"].runtimeClasspath
    main = "fi.fta.geoviite.infra.InfraApplicationKt"
    enableAssertions = true

    environment("PID", "Geoviite")
    systemProperty("spring.profiles.active", "dev,noauth,ratkotest,e2e,backend")
    systemProperty("spring.datasource.url", "jdbc:postgresql://localhost:5436/geoviite")

    waitForPort = 8080
    waitForOutput = "Preloading caches done"
}
tasks.register<ExecJoin>("infraTestStop") {
    group = "geoviite test internal"
    description = "Stops the forked e2e backend"
    forkTask = tasks.named<JavaExecFork>("infraTest").get()
}

tasks.register<ExecFork>("uiTest") {
    group = "geoviite test internal"
    description = "Forks the UI dev server for runE2ETests; stopped when the build ends"
    workingDir = rootProject.projectDir.parentFile
    executable = "ui/start_front.sh"

    waitForPort = 9001
    waitForOutput = "[webpack-dev-server] Loopback: http://127.0.0.1:9001/"
}

tasks.register<Exec>("uiDev") {
    group = "geoviite run"
    description = "Starts the UI dev server"
    workingDir = rootProject.projectDir.parentFile
    executable = "ui/start_front.sh"
}

tasks.register<ExecJoin>("uiTestStop") {
    group = "geoviite test internal"
    description = "Stops the forked UI dev server"
    forkTask = tasks.named<ExecFork>("uiTest").get()
}

tasks.register<Test>("runIntegrationTests") {
    group = "geoviite test"
    description = "Starts the local test database and runs integration tests"
    dependsOn(tasks.named("testDbRun"))
    finalizedBy(tasks.named("testDbStop"))
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    filter { includeTestsMatching("*IT") }
    outputs.upToDateWhen { false }
    useJUnitPlatform()
    enableAssertions = true
}

tasks.register<Test>("generateOpenApi") {
    group = "geoviite test"
    description = "Generates OpenAPI documents using the integration test"
    dependsOn(tasks.named("testDbRun"))
    finalizedBy(tasks.named("testDbStop"))
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    filter { includeTestsMatching("fi.fta.geoviite.api.ExtApiSwaggerIT") }
    outputs.upToDateWhen { false }
    useJUnitPlatform()
    enableAssertions = true
}

tasks.register<Test>("runDaoIntegrationTestsWithoutCache") {
    group = "geoviite test"
    description = "Runs DAO integration tests with the cache disabled"
    dependsOn(tasks.named("testDbRun"))
    finalizedBy(tasks.named("testDbStop"))
    systemProperty("geoviite.cache.enabled", false)
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    filter { includeTestsMatching("*DaoIT") }
    outputs.upToDateWhen { false }
    useJUnitPlatform()
    enableAssertions = true
}

tasks.register<Test>("runUnitTests") {
    group = "geoviite test"
    description = "Runs unit tests"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    filter { includeTestsMatching("*Test") }
    outputs.upToDateWhen { false }
    useJUnitPlatform()
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
    enableAssertions = true
}

tasks.register<Test>("runE2ETests") {
    group = "geoviite test"
    description = "Runs e2e tests"
    dependsOn(tasks.named("infraTest"), tasks.named("uiTest"))
    finalizedBy(tasks.named("uiTestStop"), tasks.named("infraTestStop"))
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    filter { includeTestsMatching("*UI") }
    outputs.upToDateWhen { false }
    useJUnitPlatform()
    environment("TZ", "Europe/Helsinki")
    enableAssertions = true
}

tasks.register<Exec>("format") {
    group = "verification"
    description = "Formats all code"
    workingDir = rootProject.projectDir.parentFile
    commandLine("infra/script/ktfmt.sh", "--all")
}

tasks.register<Exec>("lintOpenApi") {
    group = "verification"
    description = "Generates and lints the OpenAPI documents"
    dependsOn(tasks.named("generateOpenApi"))
    workingDir = rootProject.projectDir.parentFile
    commandLine("infra/script/openapi-lint.sh")
}

tasks.withType<Jar> {
    from("${rootProject.projectDir}/..") {
        include("LICENSE.txt")
        into("META-INF")
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    maxHeapSize = "2g"
    systemProperty("browser.name", System.getProperty("browser.name"))
    systemProperty("browser.headless", System.getProperty("browser.headless"))
    testLogging.exceptionFormat = FULL
    // testLogging.events = mutableSetOf(FAILED, PASSED, SKIPPED)
    testLogging.events = mutableSetOf(FAILED, PASSED, SKIPPED, STANDARD_OUT, STANDARD_ERROR)
    // Explicitly attach Mockito's inline mock maker as a Java agent instead of letting it self-attach
    jvmArgs("-javaagent:${mockitoAgent.asPath}")
    // Netty (via WireMock's Jetty12 server) calls System::loadLibrary for its native transport, which JDK 24+
    // flags as a restricted-method warning (JEP 472). Silence it until Netty ships native-access-enabling
    // manifest entries.
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

tasks.register<Test>("integrationtest") {
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform()
    enableAssertions = true
}

tasks.register<Test>("integrationtest-without-cache") {
    systemProperty("geoviite.cache.enabled", false)
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform()
    enableAssertions = true
}

tasks.register<Test>("ui-test-selenium-local") {
    environment("TZ", "Europe/Helsinki")
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform()
    enableAssertions = true
}

tasks.register<Test>("ui-test-selenium-docker") {
    //     Unfortunately not dynamically assigned from the .env file yet :(
    environment("DB_URL", "host.docker.internal:5446/geoviite")
    environment("E2E_URL_GEOVIITE", "http://host.docker.internal:9004/app/index.html")
    environment("E2E_REMOTE_SELENIUM_HUB_ENABLED", "true")
    environment("E2E_URL_REMOTE_SELENIUM_HUB", "http://host.docker.internal:4444")

    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform()
    enableAssertions = true
}

tasks.withType<AbstractArchiveTask> {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.register("downloadDependencies") {
    doLast {
        configurations.forEach { configuration ->
            if (configuration.isCanBeResolved) {
                configuration.resolve()
            }
        }
    }
}

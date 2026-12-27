// Standalone build. It compiles the harness against one extracted RuneLite variant and never
// references the repository it happens to live in. Use ./lab rather than calling this directly.
plugins {
    java
}

val variantSrc = providers.gradleProperty("variantSrc").orNull
val variantOut = providers.gradleProperty("variantOut").orNull

if (variantOut != null) {
    layout.buildDirectory = file(variantOut)
}

repositories {
    mavenCentral()
}

val target: SourceSet by sourceSets.creating {
    if (variantSrc != null) {
        java.srcDir("$variantSrc/java")
        resources.srcDir("$variantSrc/resources")
    }
}

sourceSets.main {
    compileClasspath += target.output
    runtimeClasspath += target.output
}

// Versions match upstream's libs.versions.toml.
val targetImplementation: Configuration by configurations.getting
val targetCompileOnly: Configuration by configurations.getting
val targetAnnotationProcessor: Configuration by configurations.getting
configurations.implementation { extendsFrom(targetImplementation) }

dependencies {
    targetImplementation("org.slf4j:slf4j-api:1.7.25")
    targetImplementation("com.google.guava:guava:23.2-jre")
    targetImplementation("com.google.inject:guice:4.1.0:no_aop") { exclude("com.google.guava") }
    targetImplementation("com.google.code.gson:gson:2.8.5")
    targetImplementation("org.apache.commons:commons-text:1.2")
    targetImplementation("com.google.code.findbugs:jsr305:3.0.2")
    targetCompileOnly("org.jetbrains:annotations:23.0.0")
    targetCompileOnly("org.projectlombok:lombok:1.18.30")
    targetAnnotationProcessor("org.projectlombok:lombok:1.18.30")

    compileOnly("org.jetbrains:annotations:23.0.0")
    implementation("org.openjdk.jmh:jmh-core:1.37")
    annotationProcessor("org.openjdk.jmh:jmh-generator-annprocess:1.37")
    implementation("net.bytebuddy:byte-buddy:1.14.9")
    runtimeOnly("org.slf4j:slf4j-nop:1.7.25")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release = 11
    options.compilerArgs.add("-Xlint:none")
}

val targetJar = tasks.register<Jar>("targetJar") {
    archiveBaseName = "target"
    from(target.output)
}

tasks.register<Sync>("installVariant") {
    into(layout.buildDirectory.dir("lib"))
    from(tasks.jar)
    from(targetJar)
    from(configurations.runtimeClasspath)
}

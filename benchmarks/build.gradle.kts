// Standalone build. It compiles the harness against one extracted RuneLite variant and never
// references the repository it happens to live in. Use ./lab rather than calling this directly.
plugins {
    java
}

val variantSrc = providers.gradleProperty("variantSrc").orNull
val variantOut = providers.gradleProperty("variantOut").orNull
val client = providers.gradleProperty("slice").getOrElse("core") == "client"

if (variantOut != null) {
    layout.buildDirectory = file(variantOut)
}

repositories {
    mavenCentral {
        content { excludeGroupAndSubgroups("net.runelite") }
    }
    maven("https://repo.runelite.net") {
        content { includeGroupAndSubgroups("net.runelite") }
    }
}

val target: SourceSet by sourceSets.creating {
    if (variantSrc != null) {
        java.srcDir("$variantSrc/java")
        resources.srcDir("$variantSrc/resources")
    }
}

sourceSets.main {
    if (client) {
        java.srcDir("src/client/java")
        resources.srcDir("src/client/resources")
    }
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

    if (client) {
        targetImplementation("net.runelite.arn:http-api:1.2.28")
        targetImplementation("net.runelite:discord:1.4")
        targetImplementation("net.runelite:rlawt:1.8")
        targetImplementation("net.runelite:flatlaf:3.2.5-rl4")
        targetImplementation("net.runelite:flatlaf-extras:3.2.5-rl4")
        targetCompileOnly("net.runelite:orange-extensions:1.1")
        targetImplementation("ch.qos.logback:logback-classic:1.2.9")
        targetImplementation("net.sf.jopt-simple:jopt-simple:5.0.1")
        targetImplementation("net.java.dev.jna:jna:5.9.0")
        targetImplementation("net.java.dev.jna:jna-platform:5.9.0")
        targetImplementation("com.google.protobuf:protobuf-javalite:3.21.12")
        targetImplementation("com.fifesoft:rsyntaxtextarea:3.1.2")
        targetImplementation("com.fifesoft:autocomplete:3.1.1")
        targetImplementation("org.lwjgl:lwjgl:3.3.2")
        targetImplementation("org.lwjgl:lwjgl-opengl:3.3.2")
        targetImplementation("org.lwjgl:lwjgl-opencl:3.3.2")
    } else {
        runtimeOnly("org.slf4j:slf4j-nop:1.7.25")
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release = 11
    options.compilerArgs.add("-Xlint:none")
}

if (client) {
    val synthetic = tasks.register("syntheticPlugins") {
        val template = file("src/client/plugin.template")
        val dir = layout.buildDirectory.dir("generated/plugins")
        inputs.file(template)
        outputs.dir(dir)
        doLast {
            val text = template.readText()
            for (i in 0 until 120) {
                val id = "%03d".format(i)
                val pkg = dir.get().dir("perflab/plugins/p$id").asFile.apply { mkdirs() }
                for (part in text.split("//// ").drop(1)) {
                    val name = part.substringBefore("\n").trim().replace("@ID@", id)
                    pkg.resolve(name).writeText(part.substringAfter("\n").replace("@ID@", id))
                }
            }
        }
    }
    sourceSets.main { java.srcDir(synthetic) }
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

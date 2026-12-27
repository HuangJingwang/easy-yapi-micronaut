import org.jetbrains.intellij.tasks.InstrumentCodeTask

plugins {
    id("org.jetbrains.intellij") version "1.17.1"
}


group = "com.itangcent"
version = properties["plugin_version"]!!

val intellijVersions = arrayOf(
    mapOf("jdk" to 21, "version" to "2023.3.1", "since" to "233"),
    mapOf("jdk" to 17, "version" to "2023.1.3", "since" to "231"),
    mapOf("jdk" to 15, "version" to "2022.2.3", "since" to "223"),
    mapOf("jdk" to 11, "version" to "2021.2.1", "since" to "212")
)

val javaVersion = JavaVersion.current().majorVersion.toInt()
val (intellijVersion, intellijSince) = intellijVersions.first { javaVersion >= (it["jdk"] as Int) }.let {
    it["version"].toString() to it["since"].toString()
}
println("use intellij $intellijVersion")

repositories {
    mavenCentral()
}


tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
    kotlinOptions {
        jvmTarget = "17"
        apiVersion = "1.8"
    }
}
tasks.withType<JavaCompile> {
    options.release.set(17)
}
tasks.withType<InstrumentCodeTask> {
    compilerClassPathFromMaven.set(ideaDependency.map { idea ->
        val libJars = idea.classes.resolve("lib")
            .listFiles { file -> file.extension == "jar" }
            ?.toList()
            .orEmpty()
        libJars + idea.classes.resolve("plugins/java/lib/javac2.jar")
    })
}
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(maxOf(17, JavaVersion.current().majorVersion.toInt())))
    }
}
dependencies {

    implementation(project(":common-api")) {
        exclude("org.apache.httpcomponents", "httpclient")
    }
    implementation(project(":plugin-adapter:plugin-adapter-markdown"))


    implementation("com.itangcent:commons:${properties["itangcent_intellij_version"]}") {
        exclude("com.google.inject")
        exclude("com.google.code.gson")
    }


    implementation("com.itangcent:guice-action:${properties["itangcent_intellij_version"]}") {
        exclude("com.google.inject")
        exclude("com.google.code.gson")
    }

    implementation("com.itangcent:intellij-jvm:${properties["itangcent_intellij_version"]}") {
        exclude("com.google.inject")
        exclude("com.google.code.gson")
    }

    implementation("com.itangcent:intellij-idea:${properties["itangcent_intellij_version"]}") {
        exclude("com.google.inject")
        exclude("com.google.code.gson")
    }

    implementation("com.itangcent:intellij-kotlin-support:${properties["itangcent_intellij_version"]}") {
        exclude("com.google.inject")
        exclude("com.google.code.gson")
    }

    implementation("com.itangcent:intellij-groovy-support:${properties["itangcent_intellij_version"]}") {
        exclude("com.google.inject")
        exclude("com.google.code.gson")
    }

//    implementation("com.itangcent:intellij-scala-support:${properties["itangcent_intellij_version"]}") {
//        exclude("com.google.inject")
//        exclude("com.google.code.gson")
//    }

    implementation("com.google.inject:guice:7.0.0") {
        exclude("org.checkerframework", "checker-compat-qual")
        exclude("com.google.guava", "guava")
    }

    compileOnly("org.jetbrains.kotlin:kotlin-stdlib:${properties["kotlin_version"]}")
    compileOnly("org.jetbrains.kotlin:kotlin-reflect:${properties["kotlin_version"]}")
    testImplementation("org.jetbrains.kotlin:kotlin-stdlib:${properties["kotlin_version"]}")
    testImplementation("org.jetbrains.kotlin:kotlin-reflect:${properties["kotlin_version"]}")

    // https://mvnrepository.com/artifact/com.fasterxml.jackson.core/jackson-databind
    implementation("com.fasterxml.jackson.core:jackson-databind:2.12.2")

    // https://mvnrepository.com/artifact/org.xerial/sqlite-jdbc
    implementation("org.xerial:sqlite-jdbc:3.34.0")

    // https://mvnrepository.com/artifact/com.squareup.okhttp3/okhttp
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Official OpenAI SDK for Java
    implementation("com.openai:openai-java:0.31.0")
    implementation("com.openai:openai-java-client-okhttp:0.31.0")

    // https://search.maven.org/artifact/org.mockito.kotlin/mockito-kotlin/3.2.0/jar
    testImplementation("org.mockito.kotlin:mockito-kotlin:3.2.0")

    // https://mvnrepository.com/artifact/org.mockito/mockito-inline
    testImplementation("org.mockito:mockito-inline:3.11.0")

    testImplementation("com.itangcent:intellij-idea-test:${properties["itangcent_intellij_version"]}")

    testImplementation("org.jetbrains.kotlin:kotlin-test")

    testImplementation("org.junit.jupiter:junit-jupiter-params:${properties["junit_version"]}")
    testImplementation("org.junit.jupiter:junit-jupiter-api:${properties["junit_version"]}")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:${properties["junit_version"]}")
    testRuntimeOnly("org.junit.vintage:junit-vintage-engine:5.7.1")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5:${properties["kotlin_version"]}")
}

configurations.named("runtimeClasspath") {
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk7")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk8")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-common")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-reflect")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-test-common")
    exclude(group = "org.slf4j", module = "slf4j-api")
    exclude(group = "org.jetbrains", module = "annotations")
    exclude(group = "org.jetbrains", module = "markdown")
    exclude(group = "org.jetbrains", module = "markdown-jvm")
}

tasks.getByName<Test>("test") {
    useJUnitPlatform()
}

intellij {
    version.set(intellijVersion)
    type.set("IC")
    pluginName.set("easy-yapi")
    sandboxDir.set("idea-sandbox")
    plugins.set(listOf("java", "maven", "gradle"))
}

tasks {
    patchPluginXml {
        pluginDescription.set(file("parts/pluginDescription.html").readText())
        changeNotes.set(file("parts/pluginChanges.html").readText())

        sinceBuild.set(intellijSince)
        untilBuild.set("")
    }
    
    // Add a task to clean the bin directory
    register<Delete>("cleanBin") {
        delete("bin")
        doLast {
            println("Cleaned bin directory")
        }
    }
    
    // Hook into existing tasks
    getByName("clean") {
        dependsOn("cleanBin")
    }
    
    getByName("build") {
        finalizedBy("cleanBin")
    }
}

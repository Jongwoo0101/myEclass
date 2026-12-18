plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "com.myeclass"
// macOS 앱 버전은 0으로 시작할 수 없다.
version = "1.0.0"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

javafx {
    version = "21.0.8"
    modules("javafx.controls")
}

dependencies {
    implementation("org.jsoup:jsoup:1.18.3")
    implementation("com.google.code.gson:gson:2.11.0")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val appJvmArgs = listOf("-Xms64m", "-Xmx384m")

application {
    mainClass = "com.myeclass.app.Launcher"
    applicationDefaultJvmArgs = appJvmArgs
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-Xlint:all,-serial,-processing")
}

tasks.named<JavaExec>("run") {
    if (System.getProperty("os.name").startsWith("Mac")) {
        jvmArgs("-Xdock:name=myEclass", "-Xdock:icon=$projectDir/src/main/packaging/icon.png")
    }
}

tasks.test {
    useJUnitPlatform()
}

// ---- 설치용 앱 만들기: ./gradlew installApp ----

val isMac = System.getProperty("os.name").startsWith("Mac")

// 문서 폴더가 iCloud와 동기화되면 앱 서명이 실패할 수 있어 프로젝트 밖의 임시 폴더에서 만든다.
val packageDir = File(System.getProperty("java.io.tmpdir"), "myEclass-package")

// 앱 안에 넣을 Java 모듈. 여기에 있는 것만 담아 용량을 줄인다.
val runtimeModules = listOf(
    "java.desktop", "java.logging", "java.net.http", "java.sql", "java.xml",
    "jdk.charsets", "jdk.crypto.ec", "jdk.unsupported",
    "jdk.localedata", // 빠지면 "금요일", "오후"가 영어로 나온다
)

val packageApp by tasks.registering(Exec::class) {
    group = "distribution"
    description = "Java가 없어도 실행되는 앱을 만든다"
    dependsOn(tasks.installDist)

    val java = javaToolchains.launcherFor(project.java.toolchain).get().metadata.installationPath
    val icon = if (isMac) "icon.icns" else "icon.png"
    commandLine(
        java.file("bin/jpackage").asFile.path,
        "--type", "app-image",
        "--name", "myEclass",
        "--app-version", project.version.toString(),
        "--dest", packageDir.path,
        "--input", layout.buildDirectory.dir("install/myEclass/lib").get().asFile.path,
        "--main-jar", tasks.jar.get().archiveFileName.get(),
        "--main-class", application.mainClass.get(),
        "--icon", file("src/main/packaging/$icon").path,
        "--add-modules", runtimeModules.joinToString(","),
        "--jlink-options",
        "--strip-debug --strip-native-commands --no-man-pages --no-header-files --include-locales=en,ko",
    )
    appJvmArgs.forEach { args("--java-options", it) }
    if (isMac) {
        args("--mac-package-identifier", "com.myeclass.app")
    }
    doFirst { delete(packageDir) }
}

tasks.register<Exec>("installApp") {
    group = "distribution"
    description = "응용 프로그램 폴더에 myEclass.app을 설치한다"
    dependsOn(packageApp)
    onlyIf("macOS에서만 설치한다") { isMac }

    val target = File("/Applications/myEclass.app")
    commandLine("/usr/bin/ditto", File(packageDir, "myEclass.app").path, target.path)
    doFirst { delete(target) }
    doLast {
        delete(packageDir)
        println("설치했습니다: $target")
    }
}

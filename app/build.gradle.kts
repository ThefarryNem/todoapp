//For more details on building Java & JVM projects, please refer to https://docs.gradle.org/9.8.1/userguide/building_java_projects.html in the Gradle documentation.

plugins {
    // Apply the application plugin to add support for building a CLI application in Java.
	java
    application
}

repositories {
    // Use Maven Central for resolving dependencies.
    mavenCentral()
}

dependencies {
    // Use JUnit test framework.
    testImplementation(libs.junit)

    // This dependency is !NOT! used by the application.
    //implementation(libs.guava)

	// PostgreSQL
	implementation("org.postgresql:postgresql:42.7.14")
	// Embedded Tomcat
    implementation("org.apache.tomcat.embed:tomcat-embed-core:11.0.26")
	// Jasper, the tomcat jsp engine
	implementation("org.apache.tomcat.embed:tomcat-embed-jasper:11.0.26")

	// jslt
	implementation("jakarta.servlet.jsp.jstl:jakarta.servlet.jsp.jstl-api:3.0.2")
	implementation("org.glassfish.web:jakarta.servlet.jsp.jstl:3.0.1")

	// jakarta
	implementation("jakarta.servlet:jakarta.servlet-api:6.1.0")

	// config parsers
	implementation("org.tomlj:tomlj:2.2.0")
	implementation("io.github.cdimascio:dotenv-java:3.2.0")
}

// Apply a specific Java toolchain to ease working on different environments.
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    // Define the main class for the application.
    mainClass = "todoapp.App"
}

tasks.withType<Test>().configureEach {
    systemProperty("project.root", rootProject.projectDir.absolutePath)
}

tasks.withType<JavaExec>().configureEach {
	workingDir = rootProject.projectDir
    systemProperty("project.root", rootProject.projectDir.absolutePath)
}

sourceSets {
    main {
        output.setResourcesDir(java.destinationDirectory.get().asFile)
    }
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = application.mainClass.get()
    }
}

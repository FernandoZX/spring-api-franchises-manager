plugins {
    java
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    id("io.flamingock") version "1.1.0"
}

flamingock {
    community()
    springboot()
//    graalvm() // See: https://docs.flamingock.io/frameworks/graalvm
}

group = "com.fernandozx"
version = "0.0.1-SNAPSHOT"
description = "franchise-manager"


java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}


dependencies {
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-mongodb-reactive")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springdoc:springdoc-openapi-starter-webflux-ui:3.2.1")
    // Spring Data MongoDB (MongoTemplate + driver síncrono): lo usa Flamingock para las migraciones
    implementation("org.springframework.boot:spring-boot-starter-data-mongodb")
    compileOnly("org.projectlombok:lombok")
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    annotationProcessor("org.projectlombok:lombok")
    testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-mongodb-reactive-test")
    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-mongodb")
    testCompileOnly("org.projectlombok:lombok")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testAnnotationProcessor("org.projectlombok:lombok")
}

// El plugin de Flamingock pasa sus opciones -A también a los tests, que no tienen
// su procesador; se quitan para evitar el aviso "options were not recognized".
tasks.named<JavaCompile>("compileTestJava") {
    doFirst {
        options.compilerArgs.removeIf { it.startsWith("-Aflamingock.") }
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    // Evita el aviso "Sharing is only supported for boot loader classes" al usar agentes en tests
    jvmArgs("-Xshare:off")
}

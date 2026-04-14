plugins {
  java
  id("org.springframework.boot") version "4.0.2"
  id("io.spring.dependency-management") version "1.1.7"
}

group = "io.github.pichborithk"
version = "0.0.1-SNAPSHOT"
description = "Demo project for Spring Boot"

java {
  toolchain {
    languageVersion.set(JavaLanguageVersion.of(17))
  }
}

configurations {
  compileOnly {
    extendsFrom(configurations.annotationProcessor.get())
  }
}

repositories {
  mavenCentral()
}

dependencies {
  // Spring
  implementation("org.springframework.boot:spring-boot-starter-web")

  // Temporal
  implementation("io.temporal:temporal-sdk:1.31.0")

  // Lombok
  compileOnly("org.projectlombok:lombok")
  annotationProcessor("org.projectlombok:lombok")

  // Test
  testImplementation("org.springframework.boot:spring-boot-starter-test")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
  testImplementation("io.temporal:temporal-testing:1.31.0")
  testCompileOnly("org.projectlombok:lombok")
  testAnnotationProcessor("org.projectlombok:lombok")

  testImplementation("org.mock-server:mockserver-netty:5.15.0")
  testImplementation("net.javacrumbs.json-unit:json-unit-assertj:2.38.0")
}

tasks.withType<Test> {
  useJUnitPlatform()
}

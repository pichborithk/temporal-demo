package dev.pichborith.temporal.demo.workflow.core;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.experimental.FieldDefaults;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public enum Fixture {
  AUTHORIZATION("Authorization"),
  ADD_BENEFICIAL_OWNER_WORKFLOW("AddBeneficialOwnerWorkflow");

  String path;
  List<String> subPaths = new ArrayList<>();

  public void addSubpath(String subPath) {
    subPaths.add(subPath);
  }

  @Override
  public String toString() {
    return path;
  }

  @SneakyThrows
  public String loadFixture(String filename) {
    String subPath = subPaths.isEmpty() ? "" : String.join("/", subPaths) + "/";
    String fixturePath = "fixtures/" + path + "/" + subPath + filename;
    try (InputStream stream = new ClassPathResource(fixturePath).getInputStream()) {
      String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
      return json.replace("{{TOMORROW}}", Instant.now().plus(1, ChronoUnit.DAYS).toString());
    }
  }

}

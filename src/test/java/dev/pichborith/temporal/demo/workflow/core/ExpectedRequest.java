package dev.pichborith.temporal.demo.workflow.core;

import lombok.*;
import lombok.experimental.NonFinal;
import net.javacrumbs.jsonunit.assertj.JsonAssertions;
import net.javacrumbs.jsonunit.core.Configuration;
import net.javacrumbs.jsonunit.core.Option;

import javax.annotation.Nullable;

import java.util.Optional;

import static java.util.Arrays.asList;

@Builder
@Value
public class ExpectedRequest {

  @Nullable
  String fileName;
  String content;

  @With
  @Builder.Default
  Configuration jsonComparisonConfig = Configuration.empty();

  @NonFinal
  @Getter(AccessLevel.PACKAGE)
  boolean skipVerification;

  @NonFinal
  @Getter(AccessLevel.PACKAGE)
  boolean strictFieldMatching;

  public static ExpectedRequest of(String content) {
    return ExpectedRequest.builder().content(content).build();
  }

  public static ExpectedRequest ofFile(String fileName, String content) {
    return ExpectedRequest.builder().fileName(fileName).content(content).build();
  }

  public void assertThatMatches(String actualRequestBody) {
    if (skipVerification) {
      return;
    }
    if (strictFieldMatching) {
      JsonAssertions.assertThatJson(actualRequestBody)
        .withConfiguration(c -> jsonComparisonConfig)
        .when(Option.IGNORING_ARRAY_ORDER)
        .isEqualTo(content);
    } else {
      JsonAssertions.assertThatJson(actualRequestBody)
        .withConfiguration(c -> jsonComparisonConfig)
        .when(Option.IGNORING_ARRAY_ORDER, Option.IGNORING_EXTRA_FIELDS)
        .isEqualTo(content);
    }
  }

  public ExpectedRequest ignoringPaths(String... paths) {
    return withJsonComparisonConfig(Configuration.empty().whenIgnoringPaths(asList(paths)));
  }

  public ExpectedRequest skipVerification() {
    skipVerification = true;
    return this;
  }

  public ExpectedRequest strictFieldMatching() {
    strictFieldMatching = true;
    return this;
  }

  @Override
  public String toString() {
    return "request " + Optional.ofNullable(fileName)
      .map(f -> "form " + f)
      .orElse("with body " + (content != null && content.length() > 120
        ? content.substring(0, 120) + "..."
        : content));
  }

}

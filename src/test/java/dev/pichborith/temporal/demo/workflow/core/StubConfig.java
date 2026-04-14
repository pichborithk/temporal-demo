package dev.pichborith.temporal.demo.workflow.core;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Builder
@Getter
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public class StubConfig {

  @Builder.Default
  boolean persistent = false;
  @Builder.Default
  boolean outOfOrder = false;
  @Builder.Default
  boolean strictFieldMatching = false;
  @Builder.Default
  List<String> ignoringPaths = new ArrayList<>();

  public static StubConfig config() {
    return StubConfig.builder().build();
  }

  public StubConfig persistent() {
    this.persistent = true;
    return this;
  }

  public StubConfig outOfOrder() {
    this.outOfOrder = true;
    return this;
  }

  public StubConfig ignoringPaths(String... paths) {
    ignoringPaths.addAll(Arrays.asList(paths));
    return this;
  }

  public StubConfig strictFieldMatching() {
    this.strictFieldMatching = true;
    return this;
  }
}

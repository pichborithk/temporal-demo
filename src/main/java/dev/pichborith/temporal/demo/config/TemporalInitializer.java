package dev.pichborith.temporal.demo.config;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TemporalInitializer implements ApplicationListener<ApplicationReadyEvent> {

  @Override
  public void onApplicationEvent(@NonNull ApplicationReadyEvent event) {
    log.info("Initializing temporal factory...");

    log.info("Successfully initialized temporal worker factory.");
  }
}

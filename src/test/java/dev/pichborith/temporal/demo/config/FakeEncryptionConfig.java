package dev.pichborith.temporal.demo.config;

import dev.pichborith.temporal.demo.service.CryptoService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

@Configuration
public class FakeEncryptionConfig {

  @Bean
  @Primary
  public CryptoService fakeEncryptionConfig() {
    final CryptoService cryptoService = mock(CryptoService.class);
    given(cryptoService.encrypt(any())).willAnswer(invocation -> {
      var raw = invocation.getArgument(0);
      return "encrypted " + raw;
    });
    return cryptoService;
  }
}

package io.github.enr.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.enr.system.EnvironmentSource;

class EnvironmentResourceTest {

  private static EnvironmentResource resource(String key, String value) {
    EnvironmentSource env = new MapEnvironmentSource(Map.of(key, value));
    return new EnvironmentResource(key, env);
  }

  @Test
  void getAsString_withCharset_returnsTheValueUnchanged() {
    EnvironmentResource r = resource("KEY", "perch\u00e9");
    // the value is already a string: decoding its UTF-8 bytes with another charset would corrupt it
    assertThat(r.getAsString(StandardCharsets.ISO_8859_1)).isEqualTo("perch\u00e9");
    assertThat(r.getAsString(StandardCharsets.UTF_8)).isEqualTo("perch\u00e9");
  }

  @Test
  void getAsString_withUtf8_returnsCorrectValue() {
    EnvironmentResource r = resource("KEY", "hello");
    assertThat(r.getAsString(StandardCharsets.UTF_8)).isEqualTo("hello");
  }

  @Test
  void getAsBytes_andGetAsString_areConsistent() {
    EnvironmentResource r = resource("MSG", "test-value");
    byte[] bytes = r.getAsBytes();
    // round-trip: bytes encoded as UTF-8, decoded back as UTF-8 must equal original
    assertThat(new String(bytes, StandardCharsets.UTF_8)).isEqualTo("test-value");
    assertThat(r.getAsString(StandardCharsets.UTF_8)).isEqualTo(new String(bytes, StandardCharsets.UTF_8));
  }

  @Test
  void exists_returnsFalse_forMissingKey() {
    EnvironmentSource env = new MapEnvironmentSource(Map.of());
    EnvironmentResource r = new EnvironmentResource("MISSING_KEY", env);
    assertThat(r.exists()).isFalse();
  }

  @Test
  void getAsString_throwsResourceLoadingException_forMissingKey() {
    EnvironmentSource env = new MapEnvironmentSource(Map.of());
    EnvironmentResource r = new EnvironmentResource("MISSING_KEY", env);
    assertThatThrownBy(r::getAsString).isInstanceOf(ResourceLoadingException.class).hasMessageContaining("MISSING_KEY");
  }

  @Test
  void getAsString_returnsEmptyString_forEmptyValue() {
    EnvironmentSource env = new MapEnvironmentSource(Map.of("EMPTY_KEY", ""));
    EnvironmentResource r = new EnvironmentResource("EMPTY_KEY", env);
    assertThat(r.exists()).isTrue();
    assertThat(r.getAsString()).isEmpty();
    assertThat(r.getAsBytes()).isEmpty();
  }

  @Test
  void getAsPath_acceptsKeysNotValidAsFileNames() throws IOException {
    Path path = resource("A/B", "value").getAsPath(PathConversionStrategy.LENIENT);
    try {
      assertThat(path).hasContent("value");
    } finally {
      Files.deleteIfExists(path);
    }
  }

  private static class MapEnvironmentSource implements EnvironmentSource {
    private final Map<String, String> map;

    MapEnvironmentSource(Map<String, String> map) {
      this.map = map;
    }

    @Override
    public Map<String, String> getEnv() {
      return map;
    }

    @Override
    public String getEnvironmentVar(String key) {
      return map.get(key);
    }
  }
}

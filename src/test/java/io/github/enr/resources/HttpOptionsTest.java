package io.github.enr.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.Test;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.SocketPolicy;

class HttpOptionsTest {

  private static final HttpOptions WITH_TOKEN = HttpOptions.defaults().withHeader("Authorization", "secret");

  @Test
  void headers_shouldBeSentByTheLoader() throws Exception {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setBody("content"));
      server.enqueue(new MockResponse());
      server.start();

      HttpOptions options = WITH_TOKEN.withHeader("user-agent", "test-agent");
      Resource resource = ResourceLoader.withHttpOptions(options).get(server.url("/").toString());
      assertThat(resource.getAsString()).isEqualTo("content");
      assertThat(resource.exists()).isTrue();
      for (int i = 0; i < 2; i++) {
        var request = server.takeRequest();
        assertThat(request.getHeader("Authorization")).isEqualTo("secret");
        assertThat(request.getHeaders().values("User-Agent")).containsExactly("test-agent");
      }
    }
  }

  @Test
  void headers_shouldBeSentByHttpLocation() throws Exception {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse());
      server.start();

      assertThat(new HttpLocation(WITH_TOKEN).get(server.url("/").toString()).exists()).isTrue();
      assertThat(server.takeRequest().getHeader("Authorization")).isEqualTo("secret");
    }
  }

  @Test
  void headers_shouldNotBeSentToAnotherOrigin() throws Exception {
    try (MockWebServer server = new MockWebServer(); MockWebServer other = new MockWebServer()) {
      other.enqueue(new MockResponse().setBody("other"));
      other.start();
      server.enqueue(new MockResponse().setResponseCode(302).addHeader("Location", "/same"));
      server.enqueue(new MockResponse().setResponseCode(302).addHeader("Location", other.url("/").toString()));
      server.start();

      assertThat(new UrlResource(server.url("/").toString(), WITH_TOKEN).getAsString()).isEqualTo("other");
      assertThat(server.takeRequest().getHeader("Authorization")).isEqualTo("secret");
      assertThat(server.takeRequest().getHeader("Authorization")).as("same origin").isEqualTo("secret");
      assertThat(other.takeRequest().getHeader("Authorization")).as("another port").isNull();
    }
  }

  @Test
  void readTimeout_shouldBeApplied() throws Exception {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE));
      server.start();

      HttpOptions options = HttpOptions.defaults().withReadTimeout(Duration.ofMillis(100));
      HttpResource resource = new HttpResource(server.url("/").toString(), options);
      assertThatThrownBy(resource::getAsString).isInstanceOf(ResourceLoadingException.class)
          .hasCauseInstanceOf(SocketTimeoutException.class);
    }
  }

  @Test
  void timeouts_shouldBeConvertedToMillis() {
    HttpOptions options =
        HttpOptions.defaults().withConnectTimeout(Duration.ofSeconds(2)).withReadTimeout(Duration.ofSeconds(3));
    assertThat(options.connectTimeoutMillis()).isEqualTo(2000);
    assertThat(options.readTimeoutMillis()).isEqualTo(3000);
    assertThat(HttpOptions.defaults().connectTimeoutMillis()).isEqualTo(10_000);
    assertThat(HttpOptions.defaults().readTimeoutMillis()).isEqualTo(30_000);
  }

  @Test
  void invalidTimeouts_shouldBeRejected() {
    for (Duration invalid : new Duration[] {Duration.ZERO, Duration.ofNanos(1), Duration.ofSeconds(-1),
        Duration.ofDays(30)}) {
      assertThatThrownBy(() -> HttpOptions.defaults().withConnectTimeout(invalid))
          .isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> HttpOptions.defaults().withReadTimeout(invalid))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void toString_shouldNotShowHeaderValues() {
    assertThat(WITH_TOKEN.toString()).contains("Authorization").doesNotContain("secret");
  }

  @Test
  void temporaryFile_shouldKeepTheExtension() throws Exception {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setBody("{}"));
      server.start();

      Path path = new HttpResource(server.url("/a/data.json?v=1.2").toString())
          .getAsPath(PathConversionStrategy.FORCE_TEMPORARY);
      try {
        assertThat(path.toString()).endsWith(".json");
      } finally {
        Files.deleteIfExists(path);
      }
    }
  }

  @Test
  void extensionOf_shouldFallBackToTmp() {
    assertThat(TempFiles.extensionOf("/a/b.tar.gz")).isEqualTo(".gz");
    for (String path : new String[] {"", "/", "/a.d/b", "/a/.profile", "/a/b.", "/a/b.not an extension"}) {
      assertThat(TempFiles.extensionOf(path)).as(path).isEqualTo(".tmp");
    }
  }
}

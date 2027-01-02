package io.github.enr.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

class HttpResourceTest {

  @Test
  void getAsString_shouldReturnBody() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().addHeader("Content-Type", "text/plain; charset=utf-8").setBody("foo"));
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      assertThat(resource.getAsString()).isEqualTo("foo");
    }
  }

  @Test
  void getAsString_withCharset_shouldReturnBody() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setBody("hello"));
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      assertThat(resource.getAsString(StandardCharsets.UTF_8)).isEqualTo("hello");
    }
  }

  @Test
  void exists_shouldReturnTrue_for200() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(200));
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      assertThat(resource.exists()).isTrue();
    }
  }

  @Test
  void exists_shouldReturnFalse_for404() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(404));
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      assertThat(resource.exists()).isFalse();
    }
  }

  @Test
  void getAsInputStream_shouldThrow_forErrorResponse() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(500));
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      assertThatThrownBy(resource::getAsInputStream).isInstanceOf(ResourceLoadingException.class)
          .hasMessageContaining("500");
    }
  }

  @Test
  void getAsPath_lenient_shouldCreateTempFile() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setBody("content"));
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      var path = resource.getAsPath(PathConversionStrategy.LENIENT);
      assertThat(Files.exists(path)).isTrue();
      assertThat(Files.readString(path)).isEqualTo("content");
      Files.deleteIfExists(path);
    }
  }

  @Test
  void getAsPath_strict_shouldThrowWithStrictMessage() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      assertThatThrownBy(() -> resource.getAsPath(PathConversionStrategy.STRICT))
          .isInstanceOf(ResourceLoadingException.class).hasMessageContaining("STRICT");
    }
  }

  @Test
  void getAsPath_shouldNotLeaveTempFile_whenServerReturnsError() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(503));
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      TempFileSnapshot tempFiles = TempFileSnapshot.of("http-resource-");
      assertThatThrownBy(() -> resource.getAsPath(PathConversionStrategy.LENIENT))
          .isInstanceOf(ResourceLoadingException.class);

      assertThat(tempFiles.newFiles()).as("no orphaned http-resource temp files").isEmpty();
    }
  }

  @Test
  void constructor_shouldReject_nonHttpUrl() {
    assertThatThrownBy(() -> new HttpResource("file:/tmp/foo")).isInstanceOf(ResourceLoadingException.class)
        .hasMessageContaining("Not an HTTP URL");
  }

  @Test
  void getAsString_shouldFollowRedirect() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(301).addHeader("Location", "/target").setBody("moved"));
      server.enqueue(new MockResponse().setBody("final"));
      server.start();

      HttpResource resource = new HttpResource(server.url("/start").toString());
      assertThat(resource.getAsString()).isEqualTo("final");
    }
  }

  @Test
  void getAsInputStream_shouldThrow_forRedirectWithoutLocation() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(302).setBody("redirect page"));
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      assertThatThrownBy(resource::getAsString).isInstanceOf(ResourceLoadingException.class)
          .hasMessageContaining("Location");
    }
  }

  @Test
  void exists_shouldReturnFalse_forNotModified() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(304));
      server.start();

      assertThat(new HttpResource(server.url("/").toString()).exists()).isFalse();
    }
  }

  @ParameterizedTest
  @ValueSource(ints = {405, 501})
  void exists_shouldTryGet_whenHeadIsNotSupported(int status) throws Exception {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(status));
      server.enqueue(new MockResponse().setBody("content"));
      server.enqueue(new MockResponse().setResponseCode(status));
      server.enqueue(new MockResponse().setResponseCode(404));
      server.start();

      HttpResource resource = new HttpResource(server.url("/").toString());
      assertThat(resource.exists()).as("GET answers 200").isTrue();
      assertThat(resource.exists()).as("GET answers 404").isFalse();
      assertThat(server.takeRequest().getMethod()).isEqualTo("HEAD");
      assertThat(server.takeRequest().getMethod()).isEqualTo("GET");
    }
  }

  @ParameterizedTest
  @CsvSource({"?x=1, /a/q?x=1", "r, /a/r", "/r?y=2, /r?y=2"})
  void getAsString_shouldResolveRelativeRedirects(String location, String expected) throws Exception {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(302).addHeader("Location", location));
      server.enqueue(new MockResponse().setBody("final"));
      server.start();

      assertThat(new HttpResource(server.url("/a/q?old=1").toString()).getAsString()).isEqualTo("final");
      server.takeRequest();
      assertThat(server.takeRequest().getPath()).isEqualTo(expected);
    }
  }
}

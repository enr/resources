package io.github.enr.resources;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

class UrlResourceTest {

  @Test
  void exists_shouldReturnTrue_forReachableHttpUrl() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(200));
      server.start();

      assertThat(new UrlResource(server.url("/").toString()).exists()).isTrue();
    }
  }

  @Test
  void exists_shouldReturnFalse_forHttp404() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(404));
      server.start();

      assertThat(new UrlResource(server.url("/missing").toString()).exists()).isFalse();
    }
  }

  @Test
  void exists_shouldReturnFalse_forUnreachableHost() {
    assertThat(new UrlResource("http://nonexistent.invalid/foo").exists()).isFalse();
  }

  @Test
  void exists_shouldCheckFileUrls(@TempDir Path dir) throws IOException {
    Path file = dir.resolve("present.txt");
    Files.writeString(file, "x");

    assertThat(new UrlResource(file.toUri().toString()).exists()).isTrue();
    assertThat(new UrlResource(dir.resolve("absent.txt").toUri().toString()).exists()).isFalse();
  }

  @Test
  void getAsString_shouldFollowRedirect_andRejectRedirectPage() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(302).addHeader("Location", "/target").setBody("redirect page"));
      server.enqueue(new MockResponse().setBody("final"));
      server.start();

      assertThat(new UrlResource(server.url("/start").toString()).getAsString()).isEqualTo("final");
    }
  }

  @Test
  void getAsString_shouldThrow_forHttpError() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(500).setBody("error page"));
      server.start();

      UrlResource resource = new UrlResource(server.url("/").toString());
      assertThatThrownBy(resource::getAsString).isInstanceOf(ResourceLoadingException.class);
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

      UrlResource resource = new UrlResource(server.url("/").toString());
      assertThat(resource.exists()).as("GET answers 200").isTrue();
      assertThat(resource.exists()).as("GET answers 404").isFalse();
      assertThat(server.takeRequest().getMethod()).isEqualTo("HEAD");
      assertThat(server.takeRequest().getMethod()).isEqualTo("GET");
    }
  }

  @Test
  void errors_shouldSayTheReasonInTheMainMessage(@TempDir Path dir) throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setResponseCode(404));
      server.start();

      UrlResource resource = new UrlResource(server.url("/missing").toString());
      assertThatThrownBy(resource::getAsString).isInstanceOf(ResourceLoadingException.class)
          .hasMessage("HTTP error 404 for URL: " + server.url("/missing")).hasNoCause();
    }
    assertThatThrownBy(() -> new ClasspathLocation().get("classpath:nope.txt").getAsString())
        .isInstanceOf(ResourceLoadingException.class).hasMessage("resource not found nope.txt").hasNoCause();
  }

  @Test
  void location_shouldTrimWhatItSupports() throws IOException {
    try (MockWebServer server = new MockWebServer()) {
      server.enqueue(new MockResponse().setBody("content"));
      server.start();

      String location = " " + server.url("/") + " ";
      assertThat(new UrlLocation().supports(location)).isTrue();
      assertThat(new UrlLocation().get(location).getAsString()).isEqualTo("content");
    }
  }
}

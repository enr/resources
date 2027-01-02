package io.github.enr.resources;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class DefaultResourceLoaderTest {

  @Test
  void testFileSystemExists() throws IOException {
    String content = "test-content";
    Path tmp = Files.createTempFile("test-", ".tmp");
    Files.writeString(tmp, content);

    ResourceLoader resourceLoader = ResourceLoader.defaultInstance();
    Resource resource = resourceLoader.get(tmp.toString());
    assertThat(resource).as("resource").isInstanceOf(FileSystemResource.class);
    assertThat(resource.exists()).as("resource exists").isTrue();
    assertThat(resource.getAsString()).as("resource contents").isEqualTo(content);
  }

  @Test
  void testFileSystemNotExists() throws IOException {
    ResourceLoader resourceLoader = ResourceLoader.defaultInstance();
    Resource resource = resourceLoader.get("/tmp/test-resource-%s.tmp".formatted(System.currentTimeMillis()));
    assertThat(resource).as("resource").isInstanceOf(FileSystemResource.class);
    assertThat(resource.exists()).as("resource exists").isFalse();
  }

  @Test
  void testClasspath() throws IOException {
    String content = "test cp-01 txt";
    ResourceLoader resourceLoader = ResourceLoader.defaultInstance();
    Resource resource = resourceLoader.get("classpath:/io/github/enr/resources/cp-01.txt");
    assertThat(resource).as("resource").isInstanceOf(ClasspathResource.class);
    assertThat(resource.exists()).as("resource exists").isTrue();
    assertThat(resource.getAsString()).as("resource contents").isEqualTo(content);
  }

  @Test
  void testNotRespondingUrl() throws IOException {
    ResourceLoader resourceLoader = ResourceLoader.defaultInstance();
    Resource resource = resourceLoader.get("http://localhost:8099");
    assertThat(resource).as("resource").isInstanceOf(UrlResource.class);
    // nothing listens on the port: the resource is not reachable
    assertThat(resource.exists()).as("resource exists").isFalse();
    Assertions.assertThrows(ResourceLoadingException.class, () -> resource.getAsString());
  }

  @Test
  void testFileUri_shouldRouteToFileSystemResource_notUrlResource() throws IOException {
    String content = "file-uri-content";
    Path tmp = Files.createTempFile("test-fileuri-", ".tmp");
    Files.writeString(tmp, content);

    ResourceLoader resourceLoader = ResourceLoader.defaultInstance();
    // file:// URIs must not be claimed by UrlLocation and must reach FileSystemLocation
    Resource resource = resourceLoader.get(tmp.toUri().toString());
    assertThat(resource).as("file:// URI must resolve to FileSystemResource").isInstanceOf(FileSystemResource.class);
    assertThat(resource.exists()).isTrue();
    assertThat(resource.getAsString()).isEqualTo(content);

    Files.deleteIfExists(tmp);
  }

  @Test
  void unsupportedScheme_shouldSayWhatIsSupported() {
    Resource resource = ResourceLoader.defaultInstance().get("s3://bucket/key");
    ResourceLoadingException e = Assertions.assertThrows(ResourceLoadingException.class, resource::getAsString);
    assertThat(e).hasMessage("Unreadable resource s3://bucket/key: not supported by any of "
        + "[ClasspathLocation, EnvironmentLocation, UrlLocation, FileSystemLocation]");
  }
}

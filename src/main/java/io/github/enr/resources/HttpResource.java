package io.github.enr.resources;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Objects;

public class HttpResource implements Resource {

  private static final Duration EXISTS_TIMEOUT = Duration.ofSeconds(5);
  private static final HttpOptions DEFAULT_EXISTS_OPTIONS =
      HttpOptions.defaults().withConnectTimeout(EXISTS_TIMEOUT).withReadTimeout(EXISTS_TIMEOUT);

  private final String location;
  private final URL url;
  private final HttpOptions options;
  private final HttpOptions existsOptions;

  /**
   * Uses the default settings, with timeouts of 5 seconds for {@link #exists()}.
   */
  public HttpResource(String location) {
    this(location, HttpOptions.defaults(), DEFAULT_EXISTS_OPTIONS);
  }

  /**
   * Uses the given settings for all the requests.
   */
  public HttpResource(String location, HttpOptions options) {
    this(location, options, options);
  }

  private HttpResource(String location, HttpOptions options, HttpOptions existsOptions) {
    this.options = Objects.requireNonNull(options, "options must not be null");
    this.existsOptions = existsOptions;
    this.location = location;
    URL parsed;
    try {
      parsed = new URI(location).toURL();
    } catch (Exception e) {
      throw new ResourceLoadingException("Invalid URL: " + location, e);
    }
    if (!HttpConnections.isHttp(parsed)) {
      throw new ResourceLoadingException("Not an HTTP URL: " + location);
    }
    this.url = parsed;
  }

  @Override
  public boolean exists() {
    return HttpConnections.exists(url, existsOptions);
  }

  @Override
  public byte[] getAsBytes() {
    try (InputStream is = getAsInputStream()) {
      return is.readAllBytes();
    } catch (IOException e) {
      throw new ResourceLoadingException("Error reading HTTP resource as bytes: " + location, e);
    }
  }

  @Override
  public InputStream getAsInputStream() {
    try {
      return HttpConnections.openStream(url, options);
    } catch (IOException e) {
      throw new ResourceLoadingException("Error opening HTTP connection: " + location, e);
    }
  }

  @Override
  public String getAsString() {
    return getAsString(StandardCharsets.UTF_8);
  }

  @Override
  public String getAsString(Charset charset) {
    return new String(getAsBytes(), charset);
  }

  @Override
  public Path getAsPath(PathConversionStrategy strategy) {
    Objects.requireNonNull(strategy, "strategy must not be null");
    if (strategy == PathConversionStrategy.STRICT) {
      throw new ResourceLoadingException("Cannot convert HTTP resource to Path with STRICT strategy");
    }
    return TempFiles.copyToTempFile("http-resource-", TempFiles.extensionOf(url.getPath()), this::getAsInputStream);
  }

}

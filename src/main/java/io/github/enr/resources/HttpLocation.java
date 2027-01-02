package io.github.enr.resources;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;

public class HttpLocation implements ResourceLocation {

  private final HttpOptions options;

  public HttpLocation() {
    this.options = null;
  }

  public HttpLocation(HttpOptions options) {
    this.options = Objects.requireNonNull(options, "options must not be null");
  }

  @Override
  public Resource get(String location) {
    String url = location.trim();
    return options == null ? new HttpResource(url) : new HttpResource(url, options);
  }

  @Override
  public boolean supports(String path) {
    if (path == null) {
      return false;
    }
    try {
      String scheme = new URI(path.trim()).getScheme();
      return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
    } catch (URISyntaxException e) {
      return false;
    }
  }

}

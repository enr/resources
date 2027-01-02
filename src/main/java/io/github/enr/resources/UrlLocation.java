package io.github.enr.resources;

import java.net.URI;
import java.util.Objects;

public class UrlLocation implements ResourceLocation {

  private final HttpOptions httpOptions;

  public UrlLocation() {
    this(HttpOptions.defaults());
  }

  public UrlLocation(HttpOptions httpOptions) {
    this.httpOptions = Objects.requireNonNull(httpOptions, "httpOptions must not be null");
  }

  @Override
  public Resource get(String location) {
    return new UrlResource(location.trim(), httpOptions);
  }

  @Override
  public boolean supports(String path) {
    if (path == null) {
      return false;
    }
    try {
      URI uri = new URI(path.trim());
      String scheme = uri.getScheme();
      // Exclude file: URIs — those belong to FileSystemLocation
      if (scheme == null || scheme.equalsIgnoreCase("file")) {
        return false;
      }
      return uri.toURL() != null;
    } catch (Exception e) {
      // NOOP
    }
    return false;
  }

}

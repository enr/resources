package io.github.enr.resources;

import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.Optional;

public class UrlResource extends AbstractUrlResource {

  private final HttpOptions httpOptions;

  public UrlResource(String location) {
    this(location, HttpOptions.defaults());
  }

  /**
   * @param location the URL
   * @param httpOptions the settings used if it is an HTTP(S) URL
   */
  public UrlResource(String location, HttpOptions httpOptions) {
    super(location, httpOptions);
    this.httpOptions = httpOptions;
  }

  /**
   * Checks that the resource can actually be reached: a 2xx answer for HTTP(S) URLs, a successful
   * open for the other protocols.
   */
  @Override
  public boolean exists() {
    Optional<URL> url = url(location());
    if (url.isEmpty()) {
      return false;
    }
    if (HttpConnections.isHttp(url.get())) {
      return HttpConnections.exists(url.get(), httpOptions);
    }
    try (InputStream is = openStream(url.get())) {
      return true;
    } catch (Exception e) {
      return false;
    }
  }

  @Override
  protected Optional<URL> url(String location) {
    try {
      URI uri = new URI(location);
      return Optional.ofNullable(uri.toURL());
    } catch (Exception e) {
      // NOOP
    }
    return Optional.empty();
  }

}

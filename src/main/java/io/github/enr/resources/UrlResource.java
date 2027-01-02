package io.github.enr.resources;

import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.Optional;

public class UrlResource extends AbstractUrlResource {

  public UrlResource(String location) {
    super(location);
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
      return HttpConnections.exists(url.get(), HttpConnections.CONNECT_TIMEOUT_MILLIS,
          HttpConnections.READ_TIMEOUT_MILLIS);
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

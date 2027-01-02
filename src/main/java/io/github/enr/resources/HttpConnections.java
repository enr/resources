package io.github.enr.resources;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;

/**
 * Opens HTTP(S) connections with timeouts, accepting only 2xx responses and following redirects
 * (also across http -> https, which {@link HttpURLConnection} does not do on its own).
 */
final class HttpConnections {

  private static final int MAX_REDIRECTS = 5;
  private static final String USER_AGENT = "HttpResource/1.0";

  private HttpConnections() {}

  static boolean isHttp(URL url) {
    String protocol = url.getProtocol();
    return "http".equalsIgnoreCase(protocol) || "https".equalsIgnoreCase(protocol);
  }

  /**
   * Tells whether the URL answers with a 2xx status. It sends a HEAD request and, if the server does
   * not support it, a GET one without reading the body.
   */
  static boolean exists(URL url, HttpOptions options) {
    try {
      try {
        open(url, "HEAD", options).disconnect();
      } catch (HttpStatusException e) {
        if (e.status != HttpURLConnection.HTTP_BAD_METHOD && e.status != HttpURLConnection.HTTP_NOT_IMPLEMENTED) {
          return false;
        }
        open(url, "GET", options).disconnect();
      }
      return true;
    } catch (IOException | RuntimeException e) {
      return false;
    }
  }

  /**
   * Returns a connection whose response code is 2xx; the caller must disconnect it.
   *
   * @throws ResourceLoadingException for non 2xx responses, invalid or too many redirects
   */
  static HttpURLConnection open(URL url, String method, HttpOptions options) throws IOException {
    URL current = url;
    for (int redirects = 0;; redirects++) {
      if (!isHttp(current)) {
        throw new ResourceLoadingException("Not an HTTP URL: %s".formatted(current));
      }
      HttpURLConnection connection = (HttpURLConnection) current.openConnection();
      String location;
      try {
        connection.setInstanceFollowRedirects(false);
        connection.setRequestMethod(method);
        connection.setConnectTimeout(options.connectTimeoutMillis());
        connection.setReadTimeout(options.readTimeoutMillis());
        connection.setRequestProperty("User-Agent", USER_AGENT);
        if (sameOrigin(url, current)) {
          options.headers().forEach(connection::setRequestProperty);
        }
        int code = connection.getResponseCode();
        if (code >= 200 && code < 300) {
          return connection;
        }
        if (!isRedirect(code)) {
          throw new HttpStatusException(code, current);
        }
        location = connection.getHeaderField("Location");
      } catch (IOException | RuntimeException e) {
        connection.disconnect();
        throw e;
      }
      connection.disconnect();
      if (redirects >= MAX_REDIRECTS) {
        throw new ResourceLoadingException("Too many redirects for URL: %s".formatted(url));
      }
      current = resolveRedirect(current, location);
    }
  }

  /**
   * Opens a GET connection and returns its body; closing the stream disconnects the connection.
   */
  static InputStream openStream(URL url, HttpOptions options) throws IOException {
    HttpURLConnection connection = open(url, "GET", options);
    try {
      return new FilterInputStream(connection.getInputStream()) {
        @Override
        public void close() throws IOException {
          try {
            super.close();
          } finally {
            connection.disconnect();
          }
        }
      };
    } catch (IOException | RuntimeException e) {
      connection.disconnect();
      throw e;
    }
  }

  private static boolean sameOrigin(URL a, URL b) {
    return a.getProtocol().equalsIgnoreCase(b.getProtocol()) && a.getHost().equalsIgnoreCase(b.getHost())
        && port(a) == port(b);
  }

  private static int port(URL url) {
    return url.getPort() == -1 ? url.getDefaultPort() : url.getPort();
  }

  private static boolean isRedirect(int code) {
    return code == 301 || code == 302 || code == 303 || code == 307 || code == 308;
  }

  private static URL resolveRedirect(URL current, String location) throws IOException {
    if (location == null || location.isBlank()) {
      throw new ResourceLoadingException("Redirect without Location header for URL: %s".formatted(current));
    }
    URL next;
    try {
      next = resolve(current.toURI(), location.trim()).toURL();
    } catch (URISyntaxException | IllegalArgumentException e) {
      throw new ResourceLoadingException("Invalid redirect location '%s' for URL: %s".formatted(location, current), e);
    }
    if (!isHttp(next)) {
      throw new ResourceLoadingException("Redirect to non HTTP URL %s from %s".formatted(next, current));
    }
    if ("https".equalsIgnoreCase(current.getProtocol()) && "http".equalsIgnoreCase(next.getProtocol())) {
      throw new ResourceLoadingException("Refusing redirect from HTTPS to HTTP: %s -> %s".formatted(current, next));
    }
    return next;
  }

  private static URI resolve(URI current, String location) {
    if (location.startsWith("?")) {
      // URI.resolve would drop the last segment of the path
      return URI.create(current.getScheme() + "://" + current.getRawAuthority() + current.getRawPath() + location);
    }
    return current.resolve(location);
  }

  private static final class HttpStatusException extends ResourceLoadingException {

    private static final long serialVersionUID = 1L;

    private final int status;

    private HttpStatusException(int status, URL url) {
      super("HTTP error %d for URL: %s".formatted(status, url));
      this.status = status;
    }
  }
}

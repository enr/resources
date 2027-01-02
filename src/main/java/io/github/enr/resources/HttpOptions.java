package io.github.enr.resources;

import java.time.Duration;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Immutable settings for the HTTP(S) requests. Every {@code with} method returns a new instance.
 */
public final class HttpOptions {

  private static final HttpOptions DEFAULTS = new HttpOptions(Duration.ofSeconds(10), Duration.ofSeconds(30), Map.of());

  private final Duration connectTimeout;
  private final Duration readTimeout;
  private final Map<String, String> headers;

  private HttpOptions(Duration connectTimeout, Duration readTimeout, Map<String, String> headers) {
    this.connectTimeout = connectTimeout;
    this.readTimeout = readTimeout;
    this.headers = headers;
  }

  /**
   * Returns the default settings: 10 seconds to connect, 30 seconds to read, no additional headers.
   */
  public static HttpOptions defaults() {
    return DEFAULTS;
  }

  /**
   * Sets the maximum time to open a connection.
   *
   * @throws IllegalArgumentException if it is less than a millisecond or too long
   */
  public HttpOptions withConnectTimeout(Duration timeout) {
    return new HttpOptions(valid(timeout), readTimeout, headers);
  }

  /**
   * Sets the maximum time to wait for data from an open connection.
   *
   * @throws IllegalArgumentException if it is less than a millisecond or too long
   */
  public HttpOptions withReadTimeout(Duration timeout) {
    return new HttpOptions(connectTimeout, valid(timeout), headers);
  }

  /**
   * Adds a header to the requests, replacing the one with the same name, if any. Headers may contain
   * credentials, so after a redirect they are sent only to the same scheme, host and port as the
   * original URL.
   */
  public HttpOptions withHeader(String name, String value) {
    Objects.requireNonNull(name, "name must not be null");
    Objects.requireNonNull(value, "value must not be null");
    Map<String, String> newHeaders = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    newHeaders.putAll(headers);
    newHeaders.put(name, value);
    return new HttpOptions(connectTimeout, readTimeout, Collections.unmodifiableMap(newHeaders));
  }

  int connectTimeoutMillis() {
    return (int) connectTimeout.toMillis();
  }

  int readTimeoutMillis() {
    return (int) readTimeout.toMillis();
  }

  Map<String, String> headers() {
    return headers;
  }

  private static Duration valid(Duration timeout) {
    Objects.requireNonNull(timeout, "timeout must not be null");
    // zero would mean no timeout
    if (timeout.compareTo(Duration.ofMillis(1)) < 0 || timeout.compareTo(Duration.ofMillis(Integer.MAX_VALUE)) > 0) {
      throw new IllegalArgumentException("Invalid timeout: " + timeout);
    }
    return timeout;
  }

  /**
   * Header values are left out, because they may be credentials.
   */
  @Override
  public String toString() {
    return "HttpOptions [connectTimeout=" + connectTimeout + ", readTimeout=" + readTimeout + ", headers="
        + headers.keySet() + "]";
  }
}

package io.github.enr.resources;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Objects;

import io.github.enr.system.EnvironmentSource;

public class EnvironmentResource implements Resource {

  private final String key;

  private final EnvironmentSource env;

  public EnvironmentResource(String key) {
    this(key, new EnvironmentSource() {});
  }

  public EnvironmentResource(String key, EnvironmentSource env) {
    this.key = key;
    this.env = env;
  }

  @Override
  public boolean exists() {
    return env.getEnvironmentVar(key) != null;
  }

  @Override
  public byte[] getAsBytes() {
    return getAsString().getBytes(StandardCharsets.UTF_8);
  }

  @Override
  public InputStream getAsInputStream() {
    return new ByteArrayInputStream(getAsBytes());
  }

  @Override
  public String getAsString() {
    String value = env.getEnvironmentVar(key);
    if (value == null) {
      throw new ResourceLoadingException("no environment variable %s".formatted(key));
    }
    return value;
  }

  /**
   * Returns the value of the variable. The charset is not used: the value is already a string, there
   * is nothing to decode.
   */
  @Override
  public String getAsString(Charset charset) {
    Objects.requireNonNull(charset, "charset must not be null");
    return getAsString();
  }

  @Override
  public Path getAsPath(PathConversionStrategy strategy) {
    Objects.requireNonNull(strategy, "strategy must not be null");
    if (strategy == PathConversionStrategy.STRICT) {
      throw new ResourceLoadingException(
          "Cannot convert environment variable to Path with STRICT strategy: %s".formatted(key));
    }
    // the key can contain characters not allowed in a file name
    String prefix = "env-" + key.replaceAll("[^a-zA-Z0-9_.-]", "_") + "-";
    return TempFiles.copyToTempFile(prefix, TempFiles.DEFAULT_EXTENSION, this::getAsInputStream);
  }

}

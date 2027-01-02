package io.github.enr.resources;

import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.file.Path;

public class UnreadableResource implements Resource {

  private static final String UNREADABLE_RESOURCE_TPL = "Unreadable resource %s";
  private final String message;

  public UnreadableResource(String location) {
    this.message = UNREADABLE_RESOURCE_TPL.formatted(location);
  }

  UnreadableResource(String location, String reason) {
    this.message = UNREADABLE_RESOURCE_TPL.formatted(location) + ": " + reason;
  }

  @Override
  public boolean exists() {
    return false;
  }

  @Override
  public byte[] getAsBytes() {
    throw new ResourceLoadingException(message);
  }

  @Override
  public InputStream getAsInputStream() {
    throw new ResourceLoadingException(message);
  }

  @Override
  public String getAsString() {
    throw new ResourceLoadingException(message);
  }

  @Override
  public String getAsString(Charset charset) {
    throw new ResourceLoadingException(message);
  }

  @Override
  public Path getAsPath(PathConversionStrategy strategy) {
    throw new ResourceLoadingException(message);
  }

}

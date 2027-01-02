package io.github.enr.resources;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FileSystemLocation implements ResourceLocation {

  private static final String URI_SCHEME = "file";
  private static final String RESOURCE_PREFIX = URI_SCHEME + ":";
  private static final String LOCALHOST = "//localhost";
  private static final Pattern SCHEME = Pattern.compile("^([a-zA-Z][a-zA-Z0-9+.-]*):");

  @Override
  public Resource get(String location) {
    String path = Objects.requireNonNull(location, "uri must not be null").trim();
    if (hasFileScheme(path)) {
      path = fileUriToPath(path);
    }
    path = FilePath.absoluteNormalized(path);
    return new FileSystemResource(path);
  }

  /**
   * Supports {@code file:} URIs and everything without a scheme. The path is not parsed as a URI,
   * because file names can contain any character (e.g. {@code report [1].txt} or {@code 100%.txt}).
   */
  @Override
  public boolean supports(String u) {
    if (u == null || u.isBlank()) {
      return false;
    }
    String path = u.trim();
    Matcher matcher = SCHEME.matcher(path);
    if (!matcher.find()) {
      return true;
    }
    String scheme = matcher.group(1);
    if (URI_SCHEME.equalsIgnoreCase(scheme)) {
      return path.length() > RESOURCE_PREFIX.length();
    }
    // could be Windows drive
    return scheme.length() == 1;
  }

  private static boolean hasFileScheme(String location) {
    return location.regionMatches(true, 0, RESOURCE_PREFIX, 0, RESOURCE_PREFIX.length());
  }

  /**
   * Converts a {@code file:} URI to a path, decoding percent-encoded characters and handling forms
   * like {@code file:///C:/dir}. Falls back to stripping the scheme for inputs that are not valid
   * hierarchical URIs (e.g. {@code file:relative/path} or paths with unencoded spaces).
   */
  private static String fileUriToPath(String location) {
    int authority = RESOURCE_PREFIX.length();
    if (location.regionMatches(true, authority, LOCALHOST + "/", 0, LOCALHOST.length() + 1)) {
      // file://localhost/path is the same as file:///path
      return fileUriToPath(RESOURCE_PREFIX + location.substring(authority + LOCALHOST.length()));
    }
    try {
      URI uri = new URI(location);
      if (!uri.isOpaque() && uri.getAuthority() == null) {
        return Path.of(uri).toString();
      }
    } catch (URISyntaxException | IllegalArgumentException | FileSystemNotFoundException e) {
      // not a valid file URI: use the raw path
    }
    return location.substring(RESOURCE_PREFIX.length());
  }

}

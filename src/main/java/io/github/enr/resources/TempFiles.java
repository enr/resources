package io.github.enr.resources;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class TempFiles {

  static final String DEFAULT_EXTENSION = ".tmp";

  // a name is required before the dot: .profile is not an extension
  private static final Pattern EXTENSION = Pattern.compile("[^/](\\.[a-zA-Z0-9]{1,10})$");

  private TempFiles() {}

  /**
   * Returns the extension of the file in the given path, dot included, or the default one.
   */
  static String extensionOf(String path) {
    Matcher matcher = EXTENSION.matcher(path);
    return matcher.find() ? matcher.group(1) : DEFAULT_EXTENSION;
  }

  /**
   * Copies the contents of the given source into a new temporary file. The source is opened before
   * the file is created, and the file is removed if the copy fails.
   */
  static Path copyToTempFile(String prefix, String extension, Supplier<InputStream> source) {
    try (InputStream is = source.get()) {
      Path tempFile = Files.createTempFile(prefix, extension);
      try {
        Files.copy(is, tempFile, StandardCopyOption.REPLACE_EXISTING);
        return tempFile;
      } catch (IOException | RuntimeException e) {
        try {
          Files.deleteIfExists(tempFile);
        } catch (IOException suppressed) {
          e.addSuppressed(suppressed);
        }
        throw e;
      }
    } catch (IOException e) {
      throw new ResourceLoadingException("Error creating temporary file", e);
    }
  }
}

package io.github.enr.resources;

import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.file.Path;

/*
 * interface for abstracting access to low-level resources identified from a pseudo uri
 */
public interface Resource {

  boolean exists();

  byte[] getAsBytes();

  InputStream getAsInputStream();

  String getAsString();

  /**
   * Gets the resource content as a string using the specified charset.
   *
   * @param charset the charset to use for decoding
   * @return the resource content as a string
   */
  String getAsString(Charset charset);

  /**
   * Converts this resource to a Path using the specified conversion strategy. If the result is a
   * temporary file the caller is responsible for deleting it.
   *
   * @param strategy the conversion strategy to use
   * @return the Path representation of this resource
   * @throws ResourceLoadingException if the conversion is not possible with the given strategy
   */
  Path getAsPath(PathConversionStrategy strategy);

  /**
   * Converts this resource to a Path using the default conversion strategy (STRICT). It works only
   * for resources that are files: a classpath resource is a file when run from a directory of classes
   * (e.g. in an IDE), but not when it is packaged in a jar. Use
   * {@link PathConversionStrategy#LENIENT} to support both.
   *
   * @return the Path representation of this resource
   * @throws ResourceLoadingException if the conversion is not possible
   */
  default Path getAsPath() {
    return getAsPath(PathConversionStrategy.STRICT);
  }
}

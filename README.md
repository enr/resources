# resources

![CI](https://github.com/enr/resources/workflows/CI/badge.svg)

[![Maven Central](https://img.shields.io/maven-central/v/io.github.enr/resources)](https://central.sonatype.com/artifact/io.github.enr/resources)

Library to access resources in agnostic way: classpath, filesystem, url...

Requires Java 25 or later.


## Usage

```xml
<dependency>
    <groupId>io.github.enr</groupId>
    <artifactId>resources</artifactId>
    <version>0.5.0</version>
</dependency>
```

```java
// create the loader
ResourceLoader resourceLoader = ResourceLoader.defaultInstance();
// load the resource from classpath
Resource resource = resourceLoader.get("classpath:foo.properties");
// or environment variable
resource = resourceLoader.get("env:FOO");
// or url
resource = resourceLoader.get("http://localhost:9990/foo");
// or filesystem
resource = resourceLoader.get("file:/tmp/foo.json");
resource = resourceLoader.get("/tmp/foo.json");
// use resource
boolean exists = resource.exists();
String str = resource.getAsString();
byte[] bytes = resource.getAsBytes();
InputStream is = resource.getAsInputStream();
```

Errors are reported as `ResourceLoadingException`.

### Resources as files

```java
Path path = resource.getAsPath(PathConversionStrategy.LENIENT);
```

- `STRICT`, the default: only resources that already are files. Be careful with `classpath:`: it works from an IDE, but
  not when the resource is packaged in a jar
- `LENIENT`: the original file if there is one, otherwise a temporary copy
- `FORCE_TEMPORARY`: always a temporary copy

Temporary files keep the extension of the original. They are not deleted by the library: delete them when you no longer
need them.

### HTTP settings

```java
HttpOptions options = HttpOptions.defaults()       // 10 seconds to connect, 30 to read
    .withConnectTimeout(Duration.ofSeconds(2))
    .withReadTimeout(Duration.ofSeconds(5))
    .withHeader("Authorization", "Bearer " + token);
ResourceLoader resourceLoader = ResourceLoader.withHttpOptions(options);
```

The headers are sent to every HTTP(S) URL read by that loader. After a redirect they are sent only to the same scheme,
host and port as the original URL.



## Development

Build:

```
mvn install
```

Full check (test and formatting):

```
mvn -Pci
```

Repair formatting:

```
mvn -Pfmt
```

Fast build (skip any check and file generation):

```
mvn -Pfast
```

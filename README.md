# resources

![CI](https://github.com/enr/resources/workflows/CI/badge.svg)

[![Maven Central](https://img.shields.io/maven-central/v/io.github.enr/resources)](https://central.sonatype.com/artifact/io.github.enr/resources)

Library to access resources in agnostic way: classpath, filesystem, url...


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



## Upgrading from 0.4.x

Versions up to 0.4.4 are available only from JitPack, as `com.github.enr:resources`.
Since 0.5.0 the library is on Maven Central with a new groupId and new packages:

- groupId: `com.github.enr` is now `io.github.enr`
- packages: `com.github.enr.resources` is now `io.github.enr.resources`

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

package caseapp.core.argparser

import java.nio.file.{InvalidPathException, Path, Paths}

import caseapp.core.Error

/** `ArgParser` of `java.nio.file.Path`, shared by the JVM and Scala Native */
private[argparser] object PathArgParser {
  val parser: ArgParser[Path] =
    SimpleArgParser.from("path/to/file") { pathString =>
      try Right(Paths.get(pathString))
      catch {
        case e: InvalidPathException =>
          Left(Error.MalformedValue("path", e.getMessage))
      }
    }
}

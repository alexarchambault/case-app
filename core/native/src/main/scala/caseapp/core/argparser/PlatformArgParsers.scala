package caseapp.core.argparser

import java.nio.file.Path

abstract class PlatformArgParsers {

  implicit val path: ArgParser[Path] =
    PathArgParser.parser

}

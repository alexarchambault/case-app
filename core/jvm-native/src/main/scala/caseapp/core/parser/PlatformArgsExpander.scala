package caseapp.core.parser

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file._

object PlatformArgsExpander {

  /** Replaces arguments like `@file` by the lines of `file`
    *
    * Lines are trimmed, and empty lines are ignored. Both `\n` and `\r\n` line endings are accepted,
    * whatever the platform. A lone `@` is left as is.
    */
  def expand(args: List[String]): List[String] =
    args.flatMap { arg =>
      if (arg.startsWith("@") && arg.length > 1) {
        val argPath = Paths.get(arg.substring(1))
        val argText = new String(Files.readAllBytes(argPath), UTF_8)
        argText.split("\r?\n").map(_.trim).filter(_.nonEmpty).toList
      }
      else
        List(arg)
    }
}

package caseapp.core.app

import scala.scalajs.js
import js.Dynamic.{global => g}

object PlatformUtil {
  // undefined in browsers, where require isn't available either
  private def processOpt: Option[js.Dynamic] =
    if (js.typeOf(g.process) == "undefined") None
    else Some(g.process)
  def exit(code: Int): Nothing = {
    for (process <- processOpt)
      process.exit(code)
    sys.error(s"Attempt to exit with code $code failed")
  }

  /** Arguments of the application
    *
    * Scala.js passes no arguments to `main` methods, so when `args` is empty, this reads them from
    * `process.argv` on Node.js. To parse an empty argument list from code, call the `main` methods
    * accepting a program name, which don't go through this method.
    */
  def arguments(args: Array[String]): Array[String] =
    if (args.isEmpty)
      processOpt.fold(args) { process =>
        process.argv
          .asInstanceOf[js.Array[String]]
          .toArray
          .drop(2) // drop "node" and "/path/to/app.js"
      }
    else
      args
}

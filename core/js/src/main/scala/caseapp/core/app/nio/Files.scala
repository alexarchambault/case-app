package caseapp.core.app.nio

import scala.scalajs.js
import scala.scalajs.js.Dynamic.{global => g}

object Files {

  def exists(path: Path): Boolean =
    nodeFs.existsSync(path.underlying).asInstanceOf[Boolean]
  def createDirectories(path: Path): Unit =
    nodeFs.mkdirSync(path.underlying, js.Dictionary("recursive" -> true))
  def isRegularFile(path: Path): Boolean =
    exists(path) && nodeFs.statSync(path.underlying).isFile().asInstanceOf[Boolean]

  /** Like `java.nio.file.Files.deleteIfExists`: returns whether something was deleted, and only
    * deletes empty directories
    */
  def deleteIfExists(path: Path): Boolean =
    if (!exists(path)) false
    else {
      if (nodeFs.lstatSync(path.underlying).isDirectory().asInstanceOf[Boolean])
        nodeFs.rmdirSync(path.underlying)
      else
        nodeFs.unlinkSync(path.underlying)
      true
    }

  private lazy val nodeFs = g.require("fs")
}

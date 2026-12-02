package caseapp.core.app.nio

import scala.scalajs.js
import scala.scalajs.js.Dynamic.{global => g}

/** Minimal stand-in for `java.nio.file.Path` on Scala.js, backed by Node's `path` module
  *
  * Like on the JVM, `getFileName` and `getParent` return `null` when there's no such path.
  */
final case class Path(underlying: String) {
  import Path.nodePath
  def resolve(chunk: String): Path =
    if (nodePath.isAbsolute(chunk).asInstanceOf[Boolean]) Path(chunk)
    else Path(nodePath.join(underlying, chunk).asInstanceOf[String])
  def getFileName: Path = {
    val name = nodePath.basename(underlying).asInstanceOf[String]
    if (name.isEmpty) null else Path(name)
  }
  def getParent: Path = {
    val parent = nodePath.dirname(underlying).asInstanceOf[String]
    // dirname returns "." for single-segment relative paths, and "/" for "/"
    val noParent = parent == underlying ||
      (parent == "." && !underlying.startsWith("./") && !underlying.startsWith("../"))
    if (noParent) null else Path(parent)
  }
  override def toString: String = underlying
}

object Path {
  private[nio] lazy val nodePath = g.require("path")
}

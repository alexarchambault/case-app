package caseapp.core.app

// from https://github.com/VirtusLab/scala-cli/blob/eced0b35c769eca58ae6f1b1a3be0f29a8700859/modules/cli/src/main/scala/scala/cli/internal/ProfileFileUpdater.scala

import caseapp.core.app.nio._

// initially adapted from https://github.com/coursier/coursier/blob/d9a0fcc1af4876bec7f19a18f2c93d808e06df8d/modules/env/src/main/scala/coursier/env/ProfileUpdater.scala#L44-L137

/** Adds or removes sections, delimited by marker lines, to or from shell profile files (like
  * `~/.bashrc`)
  *
  * A section looks like
  * {{{
  *
  * # >>> title >>>
  * addition
  * # <<< title <<<
  * }}}
  * It is preceded by an empty line when added, that's removed along with it. Files with Windows
  * line endings (`\r\n`) are supported.
  */
object ProfileFileUpdater {

  private def startMarker(title: String) = s"# >>> $title >>>"
  private def endMarker(title: String)   = s"# <<< $title <<<"

  /** Splits `content` into lines, each with its line terminator (`"\n"`, `"\r\n"`, or `""` for a
    * last line without terminator)
    */
  private def splitLines(content: String): Vector[(String, String)] = {
    val b   = Vector.newBuilder[(String, String)]
    var idx = 0
    while (idx < content.length) {
      val nlIdx = content.indexOf('\n', idx)
      if (nlIdx < 0) {
        b += content.substring(idx) -> ""
        idx = content.length
      }
      else {
        val crlf = nlIdx > idx && content.charAt(nlIdx - 1) == '\r'
        val end  = if (crlf) nlIdx - 1 else nlIdx
        b += content.substring(idx, end) -> (if (crlf) "\r\n" else "\n")
        idx = nlIdx + 1
      }
    }
    b.result()
  }

  private def joinLines(lines: Seq[(String, String)]): String =
    lines.iterator.map { case (line, terminator) => line + terminator }.mkString

  /** Indices of the start and end marker lines of the `title` section in `lines`, if any */
  private def sectionIndices(lines: Seq[(String, String)], title: String): Option[(Int, Int)] = {
    val start    = startMarker(title)
    val end      = endMarker(title)
    val startIdx = lines.indexWhere(_._1 == start)
    if (startIdx >= 0) {
      val endIdx = lines.indexWhere(_._1 == end, startIdx + 1)
      if (endIdx >= 0) Some((startIdx, endIdx))
      else None
    }
    else
      None
  }

  /** `content`, with the `title` section added, or updated if it's already there */
  private[caseapp] def withSection(content: String, title: String, addition: String): String = {
    val nl    = if (content.contains("\r\n")) "\r\n" else "\n"
    val lines = splitLines(content)
    val additionLines = addition
      .stripSuffix("\n")
      .split("\n", -1)
      .map(_.stripSuffix("\r"))
      .toSeq
    val section = (startMarker(title) +: additionLines :+ endMarker(title))
      .map(_ + nl)
      .mkString
    sectionIndices(lines, title) match {
      case Some((startIdx, endIdx)) =>
        joinLines(lines.take(startIdx)) + section + joinLines(lines.drop(endIdx + 1))
      case None =>
        val content0 =
          if (content.isEmpty || content.endsWith("\n")) content
          else content + nl
        content0 + nl + section
    }
  }

  /** `content`, with the `title` section removed, if it was there */
  private[caseapp] def withoutSection(content: String, title: String): Option[String] = {
    val lines = splitLines(content)
    sectionIndices(lines, title).map {
      case (startIdx, endIdx) =>
        // also removing the empty line added before the section, if it's still there
        val startIdx0 =
          if (startIdx > 0 && lines(startIdx - 1)._1.trim.isEmpty) startIdx - 1
          else startIdx
        joinLines(lines.take(startIdx0)) + joinLines(lines.drop(endIdx + 1))
    }
  }

  private def readFileOpt(file: Path): Option[String] =
    Some(file)
      .filter(FileOps.exists(_))
      .map(f => FileOps.readFile(f))

  private def write(file: Path, content: String): Unit = {
    Option(file.getParent).map(FileOps.createDirectories(_))
    FileOps.writeFile(file, content)
  }

  def addToProfileFile(
    file: Path,
    title: String,
    addition: String
  ): Boolean = {
    val content        = readFileOpt(file).getOrElse("")
    val updatedContent = withSection(content, title, addition)
    val doUpdate       = updatedContent != content
    if (doUpdate)
      write(file, updatedContent)
    doUpdate
  }

  def removeFromProfileFile(
    file: Path,
    title: String
  ): Boolean = {
    val updatedContentOpt = readFileOpt(file).flatMap(withoutSection(_, title))
    for (updatedContent <- updatedContentOpt)
      write(file, updatedContent)
    updatedContentOpt.nonEmpty
  }
}

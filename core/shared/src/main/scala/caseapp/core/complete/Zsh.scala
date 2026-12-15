package caseapp.core.complete

import scala.util.hashing.MurmurHash3

object Zsh {

  val shellName: String =
    "zsh"
  val id: String =
    s"$shellName-v1"

  def script(progName: String): String =
    script(progName, List("complete"))

  /** Shell script enabling completions for `progName`
    *
    * @param completeCommand
    *   name of the command that `progName` uses to compute completions (see
    *   `CommandsEntryPoint.completeCommandName`)
    */
  def script(progName: String, completeCommand: Seq[String]): String = {
    // the function name must match the name of the file the script is written to (_$progName),
    // that zsh autoloads, so it's left as is
    val complete = completeCommand.map(ShellUtil.quote).mkString(" ")
    val prog     = ShellUtil.quote(progName)
    s"""#compdef _$progName $prog
       |
       |function _$progName {
       |  eval "$$($prog $complete $id $$CURRENT "$${words[@]}")"
       |}
       |""".stripMargin
  }

  private def hash(content: Iterator[String]): String =
    hashString(MurmurHash3.arrayHash(content.toArray))

  // non-negative, so that it can be used in zsh identifiers (-Int.MinValue overflows, and is
  // still negative)
  private[caseapp] def hashString(hash: Int): String =
    (hash & 0xffffffffL).toString

  // The output of print is evaluated by the function of script, so anything coming from
  // completion items is single-quoted, to be taken literally by zsh
  private def quote(s: String): String =
    "'" + s.replace("'", "'\\''") + "'"
  private def firstLine(s: String): String =
    s.linesIterator.take(1).toList.headOption.getOrElse("")

  // _describe splits its entries on the first unescaped ':', and unescapes what precedes it
  private def describeEscape(s: String): String =
    s.replace("\\", "\\\\").replace(":", "\\:")

  private def defs(item: CompletionItem): Seq[String] = {
    val desc = item.description.map(firstLine).filter(_.nonEmpty).fold("")(":" + _)
    item.values.map(value => quote(describeEscape(firstLine(value)) + desc))
  }

  // When nothing can be suggested, complete file names, also as '--option=…' values
  private def fileCompletion: String =
    "[[ $PREFIX == -*=* ]] && compset -P 1 '*='" + System.lineSeparator() +
      "_files" + System.lineSeparator()

  private def render(commands: Seq[String]): String =
    if (commands.isEmpty) fileCompletion
    else {
      val id = hash(commands.iterator)
      s"""local -a args$id
         |args$id=(
         |${commands.mkString(System.lineSeparator())}
         |)
         |_describe command args$id
         |""".stripMargin
    }
  def print(items: Seq[CompletionItem]): String =
    render(items.flatMap(defs(_)))
}

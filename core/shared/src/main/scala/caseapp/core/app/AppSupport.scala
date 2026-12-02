package caseapp.core.app

import caseapp.Name
import caseapp.core.help.Help
import caseapp.core.parser.Parser
import caseapp.core.util.Formatter

/** Logic shared by [[CaseApp]] and `caseapp.catseffect.IOCaseApp` */
private[caseapp] object AppSupport {

  /** `parser0`, with `nameFormatter`, `ignoreUnrecognized`, and `stopAtFirstUnrecognized` applied
    */
  def parser[T](
    parser0: Parser[T],
    nameFormatter: Formatter[Name],
    ignoreUnrecognized: Boolean,
    stopAtFirstUnrecognized: Boolean
  ): Parser[T] = {
    val p = parser0.nameFormatter(nameFormatter)
    // both can be enabled at the same time
    val p0 = if (ignoreUnrecognized) p.ignoreUnrecognized else p
    if (stopAtFirstUnrecognized) p0.stopAtFirstUnrecognized else p0
  }

  /** `help`, formatting option names with `nameFormatter`, like the parser does */
  def formattedHelp[T](help: Help[T], nameFormatter: Formatter[Name]): Help[T] =
    if (help.nameFormatter == nameFormatter) help
    else help.copy(nameFormatter = nameFormatter)

  /** Help actually printed: `formattedHelp` with the help options added, and `name` as program name
    */
  def finalHelp[T](
    formattedHelp: Help[T],
    hasHelp: Boolean,
    hasFullHelp: Boolean,
    name: String
  ): Help[_] = {
    val h =
      if (hasFullHelp) formattedHelp.withFullHelp
      else if (hasHelp) formattedHelp.withHelp
      else formattedHelp
    if (name == h.progName) h
    else h.copy(progName = name)
  }
}

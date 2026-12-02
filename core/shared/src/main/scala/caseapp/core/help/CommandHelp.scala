package caseapp.core.help

import caseapp.core.Arg
import dataclass.data
import caseapp.HelpMessage

@data(
  deprecatedSetters = true,
  deprecatedSettersMessage = "Use copy instead",
  deprecatedSettersSince = "2.1.2"
) case class CommandHelp(
  args: Seq[Arg],
  argsNameOption: Option[String],
  helpMessage: Option[HelpMessage]
) {

  def usageMessage(progName: String, commandName: Seq[String]): String =
    (Seq("Usage:", progName) ++ commandName ++ argsNameOption.map("<" + _ + ">").toSeq)
      .filter(_.nonEmpty)
      .mkString(" ")

  def optionsMessage: String =
    Help.optionsMessage(args)

  def helpMessage(progName: String, commandName: Seq[String]): String = {
    val b = new StringBuilder
    b ++= s"Command: ${commandName.mkString(" ")}${Help.NL}"
    for (m <- helpMessage) {
      b ++= m.message
      b ++= Help.NL
    }
    b ++= usageMessage(progName, commandName)
    b ++= Help.NL
    b ++= optionsMessage
    b ++= Help.NL
    b.result()
  }

}

package caseapp.core.help

import caseapp.{ExtraName, Group, Help, HelpMessage, Parser, Recurse}
import caseapp.core.parser.{Argument, NilParser, StandardArgument}
import caseapp.core.{Arg, Error}
import caseapp.core.parser.{EitherParser, RecursiveConsParser}
import caseapp.core.util.Formatter

abstract class WithHelpCompanion {

  implicit def parser[T](implicit
    underlying: Parser[T]
  ): Parser[WithHelp[T]] = {

    val usageArgument = StandardArgument[Boolean](
      Arg("usage")
        .copy(
          group = Some(Group("Help")),
          origin = Some("WithHelp"),
          helpMessage = Some(HelpMessage("Print usage and exit")),
          isFlag = true
        )
    ).copy(default = () => Some(false))

    val baseHelpArgument = StandardArgument[Boolean](
      Arg("help")
        .copy(
          extraNames = Seq(ExtraName("h"), ExtraName("-help")),
          group = Some(Group("Help")),
          origin = Some("WithHelp"),
          helpMessage = Some(HelpMessage("Print help message and exit")),
          isFlag = true
        )
    ).copy(default = () => Some(false))

    // accept "-help" too (single dash)
    val helpArgument: Argument[Boolean] =
      new Argument[Boolean] {
        def arg = baseHelpArgument.arg
        def withDefaultOrigin(origin: String) =
          this
        def init = baseHelpArgument.init
        def step(
          args: List[String],
          index: Int,
          d: Option[Boolean],
          nameFormatter: Formatter[ExtraName]
        ): Either[(Error, List[String]), Option[(Option[Boolean], List[String])]] =
          args match {
            case "-help" :: rem => Right(Some((Some(true), rem)))
            case _              => baseHelpArgument.step(args, index, d, nameFormatter)
          }
        def get(d: Option[Boolean], nameFormatter: Formatter[ExtraName]) =
          baseHelpArgument.get(d, nameFormatter)
      }

    val either = EitherParser[T](underlying)

    val p = usageArgument ::
      helpArgument ::
      RecursiveConsParser(either, NilParser, Recurse())

    p.to[WithHelp[T]]
  }

  /** Help of `T`, with the help options added (keeping the program name, help message, etc. of `T`)
    */
  implicit def help[T](implicit
    parser: Parser[T],
    underlying: Help[T]
  ): Help[WithHelp[T]] =
    underlying.withHelp
}

package caseapp.core.parser

import caseapp.{Group, Name}
import caseapp.core.{Arg, Error}
import caseapp.core.util.Formatter

/** Parser of a field annotated with `Recurse`, used by derived parsers
  *
  * Uses the default value of the field when none of its options are passed, and applies the `Group`
  * and `Hidden` annotations of the field to its options (the group only to the options that don't
  * have one).
  */
final class RecurseFieldParser[H, D0](
  val underlying: Parser.Aux[H, D0],
  val default: () => Option[H],
  val group: Option[Group],
  val hidden: Boolean
) extends Parser[H] {

  type D = D0

  private def update(arg: Arg): Arg = {
    val arg0 = if (hidden && !arg.noHelp) arg.copy(noHelp = true) else arg
    if (arg0.group.isEmpty && group.nonEmpty) arg0.copy(group = group) else arg0
  }

  def init: D =
    underlying.init

  def step(
    args: List[String],
    index: Int,
    d: D,
    nameFormatter: Formatter[Name]
  ): Either[(Error, Arg, List[String]), Option[(D, Arg, List[String])]] =
    underlying
      .step(args, index, d, nameFormatter)
      .left.map { case (err, arg, rem) => (err, update(arg), rem) }
      .map(_.map { case (d0, arg, rem) => (d0, update(arg), rem) })

  def get(d: D, nameFormatter: Formatter[Name]): Either[Error, H] = {
    // none of the options of the field were passed
    val defaultOpt = if (d == underlying.init) default() else None
    defaultOpt match {
      case Some(h) => Right(h)
      case None    => underlying.get(d, nameFormatter)
    }
  }

  lazy val args: Seq[Arg] =
    underlying.args.map(update)

  override def defaultStopAtFirstUnrecognized: Boolean =
    underlying.defaultStopAtFirstUnrecognized

  override def defaultIgnoreUnrecognized: Boolean =
    underlying.defaultIgnoreUnrecognized

  override def defaultNameFormatter: Formatter[Name] =
    underlying.defaultNameFormatter

  def withDefaultOrigin(origin: String): Parser.Aux[H, D] =
    new RecurseFieldParser(underlying.withDefaultOrigin(origin), default, group, hidden)
}

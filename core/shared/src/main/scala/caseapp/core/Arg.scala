package caseapp.core

import caseapp.{Group, HelpMessage, Name, Tag, ValueDescription}
import caseapp.core.util.Formatter
import caseapp.core.util.NameOps.toNameOps
import dataclass._

/** Infos about an argument / option an application can accept.
  *
  * @param name:
  *   main name of the argument
  * @param extraNames:
  *   extra names
  * @param valueDescription:
  *   description of its value (optional)
  * @param helpMessage:
  *   help message for this argument (optional)
  * @param noHelp:
  *   if true, this argument should not appear in help messages
  * @param isFlag:
  *   if true, passing an actual value to this argument is optional
  * @param recursePrefixes:
  *   prefixes of the `Recurse` annotations of the fields this argument is nested in, outermost
  *   first, that are added to its option names (see [[nameFormatter]] and [[options]])
  */
@data(
  deprecatedSetters = true,
  deprecatedSettersMessage = "Use copy instead",
  deprecatedSettersSince = "2.1.2"
) case class Arg(
  name: Name,
  extraNames: Seq[Name] = Nil,
  valueDescription: Option[ValueDescription] = None,
  helpMessage: Option[HelpMessage] = None,
  noHelp: Boolean = false,
  isFlag: Boolean = false,
  @since
  group: Option[Group] = None,
  @since
  origin: Option[String] = None,
  @since
  tags: Seq[Tag] = Nil,
  @since
  recursePrefixes: Seq[String] = Nil
) {
  def withDefaultOrigin(defaultOrigin: String): Arg =
    if (origin.isEmpty) this.copy(origin = Some(defaultOrigin))
    else this
  lazy val names = name +: extraNames

  /** Adds a `Recurse` prefix to this argument, outside of the ones it already has */
  def withRecursePrefix(prefix: String): Arg =
    if (prefix.isEmpty) this
    else this.copy(recursePrefixes = prefix +: recursePrefixes)

  /** Formatter for the names of this argument, adding its `Recurse` prefixes to `formatter` */
  def nameFormatter(formatter: Formatter[Name]): Formatter[Name] =
    Formatter.addRecursePrefixes(recursePrefixes, formatter)

  /** Option names of this argument (like `--foo`), formatted with `formatter` and its `Recurse`
    * prefixes
    */
  def options(formatter: Formatter[Name]): Seq[String] = {
    val formatter0 = nameFormatter(formatter)
    names.map(_.option(formatter0))
  }
}

object Arg {
  def apply(name: String): Arg =
    Arg(Name(name))
}

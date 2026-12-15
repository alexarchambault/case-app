package caseapp.core.util

import caseapp.{Name, Recurse}

abstract class Formatter[T] {
  def format(t: T): String
}

object Formatter {

  /** Formats option arguments to a given format.
    *
    * Default formatter will format option arguments as `foo-bar`.
    */
  val DefaultNameFormatter: Formatter[Name] = Default

  case object Default extends Formatter[Name] {
    def format(name: Name): String =
      CaseUtil
        .pascalCaseSplit(name.name.toList)
        .map(_.toLowerCase)
        .mkString("-")
  }

  /** Adds the prefix for the Recurse annotation to the names formatted by the formatter.
    *
    * Adds the prefix as `prefix-foo-bar`. Prefixes accumulate when nesting `Recurse` annotations:
    * adding `inner` to a formatter that adds `outer` gives `outer-inner-foo-bar`.
    */
  def addRecursePrefix(recurse: Recurse, formatter: Formatter[Name]): Formatter[Name] =
    addRecursePrefix(recurse.prefix, formatter)

  /** Adds `prefix` to the names formatted by `formatter`, see the other `addRecursePrefix` method
    */
  def addRecursePrefix(prefix: String, formatter: Formatter[Name]): Formatter[Name] =
    if (prefix.isEmpty) formatter
    else
      formatter match {
        case p: RecursePrefixFormatter => p.copy(prefixes = p.prefixes :+ prefix)
        case _                         => RecursePrefixFormatter(Seq(prefix), formatter)
      }

  /** Adds `prefixes` (outermost first) to the names formatted by `formatter` */
  def addRecursePrefixes(prefixes: Seq[String], formatter: Formatter[Name]): Formatter[Name] =
    prefixes.foldLeft(formatter)((f, prefix) => addRecursePrefix(prefix, f))

  /** Formats names with `underlying`, prefixing them with the `Recurse` prefixes `prefixes` (also
    * formatted with `underlying`), outermost first
    */
  private[caseapp] final case class RecursePrefixFormatter(
    prefixes: Seq[String],
    underlying: Formatter[Name]
  ) extends Formatter[Name] {
    def format(t: Name): String =
      (prefixes.map(p => underlying.format(Name(p))) :+ underlying.format(t)).mkString("-")
  }
}

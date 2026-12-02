package caseapp

import caseapp.core.argparser.{AccumulatorArgParser, ArgParser, FlagAccumulatorArgParser}
import cats.data.NonEmptyList

/** [[https://typelevel.org/cats-effect/ cats-effect]] support for case-app, from the case-app-cats
  * module
  *
  * Provides [[IOCaseApp]], [[IOCommand]], and [[IOCommandsEntryPoint]], the cats-effect versions of
  * [[caseapp.core.app.CaseApp]], [[caseapp.core.app.Command]], and
  * [[caseapp.core.app.CommandsEntryPoint]].
  */
package object catseffect {

  /** Parser for `cats.data.NonEmptyList[T]`, for options that can be specified several times,
    * accumulating their values
    *
    * Unlike `List[T]` fields, such fields don't default to an empty value: unless they're given a
    * default value, they must be specified at least once. Like `List[T]`, if `T` is a flag (like
    * `Boolean`), so is `NonEmptyList[T]`.
    */
  implicit def nonEmptyListParser[T](implicit parser: ArgParser[T]): ArgParser[NonEmptyList[T]] =
    if (parser.isFlag)
      FlagAccumulatorArgParser.from(parser.description + "*") { (prevOpt, idx, span, s) =>
        s.fold(parser(None, idx))(parser(None, idx, span, _)).map(append(prevOpt, _))
      }
    else
      accumulator[T]

  private def accumulator[T](implicit parser: ArgParser[T]): AccumulatorArgParser[NonEmptyList[T]] =
    AccumulatorArgParser.from(parser.description + "*") { (prevOpt, idx, span, s) =>
      parser(None, idx, span, s).map(append(prevOpt, _))
    }

  private def append[T](prevOpt: Option[NonEmptyList[T]], t: T): NonEmptyList[T] =
    // inefficient for big lists
    prevOpt.fold(NonEmptyList.one(t))(_ :+ t)

  /** Parser for `cats.data.NonEmptyList[T]` expecting values, see [[nonEmptyListParser]] */
  @deprecated("Use nonEmptyListParser instead, which also supports flags", "2.2.1")
  def nonEmptyListArgParser[T](
    implicit parser: ArgParser[T]
  ): AccumulatorArgParser[NonEmptyList[T]] =
    accumulator[T]
}

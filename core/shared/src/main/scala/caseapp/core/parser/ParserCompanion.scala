package caseapp.core.parser

import caseapp.core.{Arg, Error}

import scala.annotation.tailrec

abstract class ParserCompanion {

  sealed abstract class Step extends Product with Serializable {
    def index: Int
    def consumed: Int
  }
  object Step {
    sealed abstract class SingleArg extends Step {
      final def consumed: Int = 1
    }
    final case class DoubleDash(index: Int)                                      extends SingleArg
    final case class IgnoredUnrecognized(index: Int)                             extends SingleArg
    final case class FirstUnrecognized(index: Int, isOption: Boolean)            extends SingleArg
    final case class Unrecognized(index: Int, error: Error.UnrecognizedArgument) extends SingleArg
    final case class StandardArgument(index: Int)                                extends SingleArg
    final case class MatchedOption(index: Int, consumed: Int, arg: Arg)          extends Step
    final case class ErroredOption(index: Int, consumed: Int, arg: Arg, error: Error) extends Step
  }

  /** Number of arguments consumed by a parsing step, that went from `initial` to `updated`
    *
    * `updated` is usually a tail of `initial`: in that case, this only walks the consumed
    * arguments. Else, this compares the lengths of both lists, which is linear in the number of
    * arguments (so that parsing becomes quadratic).
    */
  def consumed(initial: List[String], updated: List[String]): Int = {
    @tailrec
    def tailIdx(list: List[String], idx: Int): Int =
      if (list eq updated) idx
      else
        list match {
          case _ :: tail => tailIdx(tail, idx + 1)
          case Nil       => -1
        }
    val idx = tailIdx(initial, 0)
    if (idx >= 0) idx
    else initial.length - updated.length
  }

}

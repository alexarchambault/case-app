package caseapp.core.argparser

import caseapp.core.{Counter, Error}
import caseapp.{@@, Tag}
import dataclass.data

@data(
  deprecatedSetters = true,
  deprecatedSettersMessage = "Use copy instead",
  deprecatedSettersSince = "2.1.2"
) case class FlagAccumulatorArgParser[T](
  description: String,
  parse: (Option[T], Int, Int, Option[String]) => Either[Error, T]
) extends ArgParser[T] {

  def apply(current: Option[T], index: Int, span: Int, value: String): Either[Error, T] =
    parse(current, index, span, Some(value))

  override def optional(
    current: Option[T],
    index: Int,
    span: Int,
    value: String
  ): (Consumed, Either[Error, T]) =
    // value isn't consumed, so the flag only spans one argument
    (Consumed(false), parse(current, index, 1, None))

  override def apply(current: Option[T], index: Int): Either[Error, T] =
    parse(current, index, 1, None)

  override def isFlag: Boolean =
    true

}

object FlagAccumulatorArgParser {

  def from[T](
    description: String
  )(
    parse: (Option[T], Int, Int, Option[String]) => Either[Error, T]
  ): FlagAccumulatorArgParser[T] =
    FlagAccumulatorArgParser(description, parse)

  val counter: FlagAccumulatorArgParser[Int @@ Counter] =
    from("counter") { (prevOpt, _, _, valueOpt) =>
      // like FlagArgParser.unit, only accepting values enabling the flag
      valueOpt match {
        case None | Some("true" | "1") => Right(Tag.of(prevOpt.fold(0)(Tag.unwrap) + 1))
        case Some("false" | "0")       => Left(Error.CannotBeDisabled)
        case Some(other)               => Left(Error.UnrecognizedFlagValue(other))
      }
    }

  def list[T](implicit parser: ArgParser[T]): FlagAccumulatorArgParser[List[T]] =
    from(parser.description + "*") { (prevOpt, idx, span, s) =>
      s.fold(parser(None, idx))(parser(None, idx, span, _)).map { t =>
        // inefficient for big lists
        prevOpt.getOrElse(Nil) :+ t
      }
    }

  def vector[T](implicit parser: ArgParser[T]): FlagAccumulatorArgParser[Vector[T]] =
    from(parser.description + "*") { (prevOpt, idx, span, s) =>
      s.fold(parser(None, idx))(parser(None, idx, span, _)).map { t =>
        prevOpt.getOrElse(Vector.empty) :+ t
      }
    }

  def option[T](implicit parser: ArgParser[T]): FlagAccumulatorArgParser[Option[T]] =
    from(parser.description + "?") { (prevOpt, idx, span, s) =>
      s.fold(parser(prevOpt.flatten, idx))(parser(prevOpt.flatten, idx, span, _))
        .map(Some(_))
    }

}

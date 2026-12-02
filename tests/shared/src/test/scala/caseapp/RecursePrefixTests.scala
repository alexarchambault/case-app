package caseapp

import caseapp.core.Error
import caseapp.core.complete.HelpCompleter
import caseapp.core.help.{Help, HelpFormat}
import utest._

object RecursePrefixTests extends TestSuite {

  final case class Inner(
    @ExtraName("v")
    @HelpMessage("Be verbose")
    verbose: Boolean = false,
    @ExtraName("-legacy")
    requiredValue: String
  )

  final case class Mid(
    @Recurse("mid")
    inner: Inner
  )

  final case class Outer(
    @Recurse("outer")
    mid: Mid,
    @Recurse("other")
    other: Inner
  )

  val tests = Tests {
    test("parse nested prefixes") {
      val res = Parser[Outer].parse(Seq(
        "--outer-mid-required-value",
        "a",
        "--other-required-value",
        "b",
        "--outer-mid-v"
      ))
      val expected = Right((Outer(Mid(Inner(true, "a")), Inner(false, "b")), Nil))
      assert(res == expected)
    }

    test("short and dashed names") {
      val res = Parser[Outer].parse(Seq(
        "-outer-mid-legacy",
        "a",
        "-other-legacy",
        "b",
        "--other-v"
      ))
      val expected = Right((Outer(Mid(Inner(false, "a")), Inner(true, "b")), Nil))
      assert(res == expected)

      // short names don't make sense with prefixes, they're not accepted as is
      val res0 = Parser[Outer].parse(Seq("-v"))
      assert(res0.isLeft)
    }

    test("missing required options") {
      val res = Parser[Outer].parse(Seq("--outer-mid-required-value", "a"))
      val expected = Left(Error.RequiredOptionNotSpecified(
        "--other-required-value",
        Seq("-other-legacy")
      ))
      assert(res == expected)
    }

    test("help") {
      val help = Help[Outer].help(HelpFormat.default(false))
      val expected =
        """Usage: outer [options]
          |
          |Options:
          |  --outer-mid-v, --outer-mid-verbose             Be verbose
          |  -outer-mid-legacy, --outer-mid-required-value string
          |  --other-v, --other-verbose                     Be verbose
          |  -other-legacy, --other-required-value string""".stripMargin
      assert(help == expected)
    }

    test("no duplicates") {
      val duplicates = Help[Outer].duplicates
      assert(duplicates.isEmpty)
    }

    test("complete") {
      val help = Help[Outer]
      val names = HelpCompleter.optionNames(help.args, help.nameFormatter, "--other-")
        .flatMap(item => item.value +: item.extraValues)
      val expected = List("--other-verbose", "--other-v", "--other-required-value")
      assert(names == expected)
    }

    test("arguments returned by the parsing steps have prefixes") {
      val (_, _, steps) = Parser[Outer].scan(
        Seq("--outer-mid-v"),
        stopAtFirstUnrecognized = false,
        ignoreUnrecognized = false
      )
      val prefixes = steps.collect {
        case Parser.Step.MatchedOption(_, _, arg) => arg.recursePrefixes
      }
      assert(prefixes == List(Seq("outer", "mid")))
    }
  }
}

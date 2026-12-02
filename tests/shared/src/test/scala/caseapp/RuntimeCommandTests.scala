package caseapp

import caseapp.demo._
import caseapp.Definitions._
import caseapp.core.commandparser.RuntimeCommandParser
import caseapp.core.complete.CompletionItem
import utest._

object RuntimeCommandTests extends TestSuite {

  object MultiWord {
    final case class Opts()
    object FooBar extends caseapp.core.app.Command[Opts] {
      override def names                                = List(List("foo", "bar"))
      def run(options: Opts, args: RemainingArgs): Unit = ???
    }
    object BazQux extends caseapp.core.app.Command[Opts] {
      override def names                                = List(List("baz", "qux"))
      def run(options: Opts, args: RemainingArgs): Unit = ???
    }
    object Add extends caseapp.core.app.Command[Opts] {
      override def names = List(List("zadd"), List("add"), List("create"))
      def run(options: Opts, args: RemainingArgs): Unit = ???
    }
    val commands = Seq(FooBar, BazQux, Add)
  }

  val tests = Tests {
    test("not adt") {

      val commands = Map(
        List("c1") -> ManualCommandNotAdtStuff.Command1,
        List("c2") -> ManualCommandNotAdtStuff.Command2,
        List("c3") -> ManualCommandNotAdtStuff.Command3StopAtUnreco,
        List("c4") -> ManualCommandNotAdtStuff.Command4NameFormatter,
        List("c5") -> ManualCommandNotAdtStuff.Command5IgnoreUnrecognized
      )

      test {
        val res         = RuntimeCommandParser.parse(commands, List("c1", "-s", "aa"))
        val expectedRes = Some((List("c1"), ManualCommandNotAdtStuff.Command1, List("-s", "aa")))
        assert(res == expectedRes)
      }

      test {
        val res         = RuntimeCommandParser.parse(commands, List("c2", "-b"))
        val expectedRes = Some((List("c2"), ManualCommandNotAdtStuff.Command2, List("-b")))
        assert(res == expectedRes)
      }
    }

    test("sub commands") {
      val commands = Map(
        List("foo")         -> ManualSubCommandStuff.Command1,
        List("foo", "list") -> ManualSubCommandStuff.Command2
      )
      test {
        val res         = RuntimeCommandParser.parse(commands, List("foo", "-s", "aa"))
        val expectedRes = Some((List("foo"), ManualSubCommandStuff.Command1, List("-s", "aa")))
        assert(res == expectedRes)
      }

      test {
        val res         = RuntimeCommandParser.parse(commands, List("foo", "list", "-b"))
        val expectedRes = Some((List("foo", "list"), ManualSubCommandStuff.Command2, List("-b")))
        assert(res == expectedRes)
      }
    }

    test("complete multi-word commands and aliases") {
      import MultiWord._
      test("first word") {
        val res = RuntimeCommandParser.complete(commands, List(""), 0)
        val expected = List(
          CompletionItem("baz", None, Nil),
          CompletionItem("foo", None, Nil),
          CompletionItem("zadd", None, List("add", "create"))
        )
        assert(res == expected)
      }
      test("alias") {
        val res      = RuntimeCommandParser.complete(commands, List("cr"), 0)
        val expected = List(CompletionItem("create", None, Nil))
        assert(res == expected)
      }
      test("second word") {
        val res      = RuntimeCommandParser.complete(commands, List("foo", ""), 1)
        val expected = List(CompletionItem("bar", None, Nil))
        assert(res == expected)
      }
    }
  }

}

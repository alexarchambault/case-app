package caseapp

import caseapp.core.complete.{Bash, CompletionItem, Fish, Zsh}
import utest._

object CompletionTests extends TestSuite {

  // added by CaseApp#complete to the options of the applications
  private val helpItems = List(
    CompletionItem("--usage", Some("Print usage and exit"), Nil),
    CompletionItem("--help", Some("Print help message and exit"), List("-h"))
  )

  val tests = Tests {
    test("simple") {
      import CompletionDefinitions.Simple._
      test {
        val res = App.complete(Seq("-"), 0)
        val expected = List(
          CompletionItem("--value")
        ) ++ helpItems
        assert(res == expected)
      }
      test {
        val res = App.complete(Seq("--v"), 0)
        val expected = List(
          CompletionItem("--value")
        )
        assert(res == expected)
      }
      test {
        val res      = App.complete(Seq("--a"), 0)
        val expected = Nil
        assert(res == expected)
      }

      test {
        val res = App.complete(Seq("foo", "a", "--v"), 2)
        val expected = List(
          CompletionItem("--value")
        )
        assert(res == expected)
      }
    }

    test("multiple") {
      import CompletionDefinitions.Multiple._
      test {
        val res = App.complete(Seq("-"), 0)
        val expected = List(
          CompletionItem("--value", Some("A value"), List("-V")),
          CompletionItem("--other", None, List("-n"))
        ) ++ helpItems
        assert(res == expected)
      }
      test {
        val res = App.complete(Seq("--v"), 0)
        val expected = List(
          CompletionItem("--value", Some("A value"), Nil)
        )
        assert(res == expected)
      }
      test {
        val res      = App.complete(Seq("--a"), 0)
        val expected = Nil
        assert(res == expected)
      }

      test {
        val res = App.complete(Seq("aa", "./f", "--v"), 2)
        val expected = List(
          CompletionItem("--value", Some("A value"), Nil)
        )
        assert(res == expected)
      }
    }

    test("argument value") {
      import CompletionDefinitions.ArgCompletion._
      test("with =") {
        val res = App.complete(Seq("-n", "32", "--value="), 2)
        val expected = List(
          CompletionItem("--value=32000", None, Nil),
          CompletionItem("--value=32001", None, Nil),
          CompletionItem("--value=32002", None, Nil)
        )
        assert(res == expected)
        val res0 = App.complete(Seq("-n", "32", "-V=3"), 2).map(_.value)
        assert(res0 == List("-V=32000", "-V=32001", "-V=32002"))
      }
      test {
        val res = App.complete(Seq("-"), 0)
        val expected = List(
          CompletionItem("--value", Some("A value"), List("-V")),
          CompletionItem("--other", None, List("-n"))
        ) ++ helpItems
        assert(res == expected)
      }
      test {
        val res = App.complete(Seq("--v"), 0)
        val expected = List(
          CompletionItem("--value", Some("A value"), Nil)
        )
        assert(res == expected)
      }
      test {
        val res = App.complete(Seq("-n", "32", "--value", ""), 3)
        val expected = List(
          CompletionItem("32000", None, Nil),
          CompletionItem("32001", None, Nil),
          CompletionItem("32002", None, Nil)
        )
        assert(res == expected)
      }
      test {
        val res = App.complete(Seq("-n", "41", "--value", ""), 3)
        val expected = List(
          CompletionItem("41000", None, Nil),
          CompletionItem("41001", None, Nil),
          CompletionItem("41002", None, Nil)
        )
        assert(res == expected)
      }
    }

    test("commands") {
      import CompletionDefinitions.Commands._
      test {
        val res = Prog.complete(Seq(""), 0)
        val expected = List(
          CompletionItem("back-tick", None, Nil),
          CompletionItem("first", None, Nil),
          CompletionItem("second", None, Nil)
        )
        assert(res == expected)
      }
      test {
        val res = Prog.complete(Seq("f"), 0)
        val expected = List(
          CompletionItem("first", None, Nil)
        )
        assert(res == expected)
      }

      test {
        val res = Prog.complete(Seq("first", "-"), 1)
        val expected = List(
          CompletionItem("--value", Some("A value"), List("-V")),
          CompletionItem("--other", None, List("-n"))
        ) ++ helpItems
        assert(res == expected)
      }

      test {
        val res = Prog.complete(Seq("second", "-"), 1)
        val expected = List(
          CompletionItem("--glob", Some("A pattern"), List("-g")),
          CompletionItem("--count", None, List("-d"))
        ) ++ helpItems
        assert(res == expected)
      }

      test("bash") {
        val res = Prog.complete(Seq("back-tick", "-"), 1)
        val expected = List(
          CompletionItem("--backtick", Some("A pattern with backtick `--`\nwith multiline"), Nil),
          CompletionItem("--count", None, List("-d"))
        ) ++ helpItems
        assert(res == expected)

        val compRely         = Bash.print(res)
        val expectedCompRely = "'--backtick  -- A pattern with backtick `--`'"

        assert(compRely.contains(expectedCompRely))
      }
      test("bash fallback to file completion") {
        val compRely = Bash.print(Nil)
        assert(compRely.contains("compopt -o filenames"))
        assert(compRely.contains("""compgen -f -- "$cur""""))
      }
      test("fish") {
        val res              = Prog.complete(Seq("back-tick", "-"), 1)
        val compRely         = Fish.print(res)
        val expectedCompRely = "--backtick\tA pattern with backtick `--`\n".stripMargin

        assert(compRely.contains(expectedCompRely))
      }
      test("zsh") {
        val res = Prog.complete(Seq("back-tick", "-"), 1)
        val expected = List(
          CompletionItem("--backtick", Some("A pattern with backtick `--`\nwith multiline"), Nil),
          CompletionItem("--count", None, List("-d"))
        ) ++ helpItems
        assert(res == expected)

        val compRely         = Zsh.print(res)
        val expectedCompRely = "'--backtick:A pattern with backtick `--`'"

        assert(compRely.contains(expectedCompRely))
      }
    }

    test("commands with default") {
      import CompletionDefinitions.CommandsWithDefault._
      test {
        val res = Prog.complete(Seq(""), 0)
        val expected = List(
          CompletionItem("first", None, Nil),
          CompletionItem("second", None, Nil)
        )
        assert(res == expected)
      }
      test {
        val res = Prog.complete(Seq("f"), 0)
        val expected = List(
          CompletionItem("first", None, Nil)
        )
        assert(res == expected)
      }

      test {
        val res = Prog.complete(Seq("-"), 0)
        val expected = List(
          CompletionItem("--value", Some("A value"), List("-V")),
          CompletionItem("--other", None, List("-n"))
        ) ++ helpItems
        assert(res == expected)
      }

      test {
        val res = Prog.complete(Seq("first", "-"), 1)
        val expected = List(
          CompletionItem("--value", Some("A value"), List("-V")),
          CompletionItem("--other", None, List("-n"))
        ) ++ helpItems
        assert(res == expected)
      }

      test {
        val res = Prog.complete(Seq("second", "-"), 1)
        val expected = List(
          CompletionItem("--glob", Some("A pattern"), List("-g")),
          CompletionItem("--count", None, List("-d"))
        ) ++ helpItems
        assert(res == expected)
      }
    }

    test("hidden commands and options") {
      import CompletionDefinitions.HiddenAndStopping._
      test("hidden commands are left out if non-hidden ones can be completed") {
        val res = Prog.complete(Seq(""), 0)
        val expected = List(
          CompletionItem("stopping", None, Nil),
          CompletionItem("visible", None, Nil)
        )
        assert(res == expected)
      }
      test {
        val res = Prog.complete(Seq("s"), 0)
        val expected = List(
          CompletionItem("stopping", None, Nil)
        )
        assert(res == expected)
      }
      test("hidden commands are completed if only them can be completed") {
        val res = Prog.complete(Seq("se"), 0)
        val expected = List(
          CompletionItem("secret", Some("(hidden)"), Nil, hidden = true)
        )
        assert(res == expected)
      }
      test("options of hidden commands are still completed") {
        val res = Prog.complete(Seq("secret", "--v"), 1)
        val expected = List(
          CompletionItem("--value", Some("A value"), Nil)
        )
        assert(res == expected)
      }
      test("hidden options are left out if non-hidden ones can be completed") {
        val res = Prog.complete(Seq("visible", "--"), 1)
        val expected = List(
          CompletionItem("--value", Some("A value"), Nil),
          CompletionItem("--usage", Some("Print usage and exit"), Nil),
          CompletionItem("--help", Some("Print help message and exit"), Nil)
        )
        assert(res == expected)
      }
      test {
        val res = Prog.complete(Seq("visible", "--v"), 1)
        val expected = List(
          CompletionItem("--value", Some("A value"), Nil)
        )
        assert(res == expected)
      }
      test("hidden options are completed if only them can be completed") {
        val res = Prog.complete(Seq("visible", "--s"), 1)
        val expected = List(
          CompletionItem("--secret", Some("(hidden)"), Nil, hidden = true)
        )
        assert(res == expected)
      }
      test {
        val res = Prog.complete(Seq("visible", "--value-"), 1)
        val expected = List(
          CompletionItem("--value-list", Some("(hidden) A list of values"), Nil, hidden = true)
        )
        assert(res == expected)
      }
    }

    test("stop at first unrecognized") {
      import CompletionDefinitions.HiddenAndStopping._
      test {
        val res = Prog.complete(Seq("stopping", "-"), 1)
        val expected = List(
          CompletionItem("--value", Some("A value"), List("-V"))
        ) ++ helpItems
        assert(res == expected)
      }
      test {
        val res = Prog.complete(Seq("stopping", "--value", "a", "-"), 3)
        val expected = List(
          CompletionItem("--value", Some("A value"), List("-V"))
        ) ++ helpItems
        assert(res == expected)
      }
      test("not after the first unrecognized argument") {
        val res      = Prog.complete(Seq("stopping", "foo", "-"), 2)
        val expected = Nil
        assert(res == expected)
      }
    }

    test("completion format from shell path") {
      import caseapp.core.app.CommandsEntryPoint.getFormat
      assert(getFormat(None, Some("/bin/zsh"), "/") == Some("zsh-v1"))
      assert(getFormat(None, Some("/usr/bin/bash"), "\\") == Some("bash-v1"))
      assert(getFormat(None, Some("C:\\Program Files\\fish\\fish"), "\\") == Some("fish-v1"))
      assert(getFormat(None, Some("zsh"), "/") == Some("zsh-v1"))
      assert(getFormat(None, Some("/"), "/") == None)
      assert(getFormat(None, Some(""), "/") == None)
      assert(getFormat(Some("bash-v1"), Some("/bin/zsh"), "/") == Some("bash-v1"))
    }

    test("completion item with prefix") {
      import caseapp.core.complete.CompletionItem
      val item = CompletionItem("add", Some("Adds things"), Seq("create", "append"))
      assert(item.withPrefix("") == Some(item))
      assert(item.withPrefix("cr") == Some(CompletionItem("create", Some("Adds things"), Nil)))
      assert(
        item.withPrefix("a") == Some(CompletionItem("add", Some("Adds things"), Seq("append")))
      )
      assert(item.withPrefix("x") == None)
    }

    test("zsh hashes") {
      assert(Zsh.hashString(Int.MinValue) == "2147483648")
      assert(Zsh.hashString(-1) == "4294967295")
      assert(Zsh.hashString(12) == "12")
    }

    test("fish empty descriptions") {
      val items = List(
        CompletionItem("a", Some(""), Nil),
        CompletionItem("b", Some("\nsecond line"), Nil),
        CompletionItem("c", Some("desc"), Nil)
      )
      val nl = System.lineSeparator()
      assert(Fish.print(items) == s"a${nl}b${nl}c\tdesc$nl")
    }

    test("scripts with special program names") {
      val bash = Bash.script("my.prog", Seq("complete"))
      assert(bash.contains("_my_prog_completions() {"))
      assert(bash.contains("complete -F _my_prog_completions my.prog"))
      val bash0 = Bash.script("my prog", Seq("complete"))
      assert(bash0.contains("""eval "$('my prog' complete bash-v1"""))
      assert(bash0.contains("complete -F _my_prog_completions 'my prog'"))
      val fish = Fish.script("my prog", Seq("complete"))
      assert(fish.contains("function __my_prog_complete"))
      assert(fish.contains("complete -c 'my prog' -f -a '(__my_prog_complete)'"))
      // simple names are left as is
      assert(Bash.script("prog", Seq("complete")).contains("complete -F _prog_completions prog"))
    }
  }
}

package caseapp

import caseapp.core.Arg
import caseapp.core.app.CommandsEntryPoint
import caseapp.core.help.{Help, HelpFormat, RuntimeCommandHelp, RuntimeCommandsHelp}
import utest._

object HelpTests extends TestSuite {

  import Definitions.{Command => _, First => _, Second => _, Third => _, _}
  import HelpDefinitions._

  case class Options(
    first: Int,
    @Hidden
    second: String
  )

  case class WithValueDescription(
    @ValueDescription("overridden description") value: String
  )

  val format = HelpFormat.default(false)

  val tests = Tests {

    def lines(s: String) = s.linesIterator.toVector
    def checkLines(message: String, expectedMessage: String) = {
      val messageLines  = lines(message)
      val expectedLines = lines(expectedMessage)

      for (((a, b), idx) <- messageLines.zip(expectedLines).zipWithIndex if a != b)
        Console.err.println(s"Line $idx, expected '$b', got '$a'")

      assert(messageLines == expectedLines)
    }

    test("generate a help message") {

      val message = Help[Example].help(format)

      val expectedMessage =
        """Usage: example [options]
          |
          |Options:
          |  --foo string
          |  --bar int""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("generate a help message with description") {

      val message = Help[ExampleWithHelpMessage].help(format)

      val expectedMessage =
        """Usage: example-with-help-message [options]
          |Example help message
          |
          |Options:
          |  --foo string
          |  --bar int""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("generate a help message with detailed description") {

      val message = Help[ExampleWithHelpMessage].help(format, showHidden = true)

      val expectedMessage =
        """Usage: example-with-help-message [options]
          |Example detailed help message
          |
          |Options:
          |  --foo string
          |  --bar int""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("generate a help message falling back to standard description") {

      val message = Help[SimpleExampleWithHelpMessage].help(format, showHidden = true)

      val expectedMessage =
        """Usage: simple-example-with-help-message [options]
          |Example help message
          |
          |Options:
          |  --foo string
          |  --bar int""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("group options") {

      val orderedGroups = Seq("Something", "Bb").zipWithIndex.toMap
      val groupFormat = format.copy(sortGroups = Some { groups =>
        groups.sortBy(g => orderedGroups.getOrElse(g, Int.MaxValue))
      })
      val message = Help[GroupedOptions].help(groupFormat)

      val expectedMessage =
        """Usage: grouped [options]
          |Example help message
          |
          |Something options:
          |  --foo string
          |  --other double
          |
          |Bb options:
          |  --bar int
          |  --something""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("hidden group of options") {

      val orderedGroups = Seq("Something", "Bb").zipWithIndex.toMap
      val groupFormat = format.copy(sortGroups = Some { groups =>
        groups.sortBy(g => orderedGroups.getOrElse(g, Int.MaxValue))
      })
      val message = Help[HiddenGroupOptions].help(groupFormat)

      val expectedMessage =
        """Usage: hidden-group [options]
          |Example help message
          |
          |Something options:
          |  --foo string
          |  --other double""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("group ordering") {

      val orderedGroups = Seq("Something", "Bb")
      val groupFormat   = format.copy(sortedGroups = Some(orderedGroups))
      val message       = Help[GroupedOptions].help(groupFormat)

      val expectedMessage =
        """Usage: grouped [options]
          |Example help message
          |
          |Something options:
          |  --foo string
          |  --other double
          |
          |Bb options:
          |  --bar int
          |  --something""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("mark optional options with ? in help messages") {
      val message = Help[OptBool].help(format)

      val expectedMessage =
        """Usage: opt-bool [options]
          |
          |Options:
          |  --opt""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("mark repeatable options with * in help messages") {
      val message = Help[WithList].help(format)

      val expectedMessage =
        """Usage: with-list [options]
          |
          |Options:
          |  --list int*""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("use custom arg parser descriptions in help messages") {
      val message = Help[WithCustom].help(format)

      val expectedMessage =
        """Usage: with-custom [options]
          |
          |Options:
          |  --custom custom parameter""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("use value descriptions from annotations when given") {
      val message = Help[WithValueDescription].help(format)

      val expectedMessage =
        """Usage: with-value-description [options]
          |
          |Options:
          |  --value overridden description""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("don't add a help message for fields annotated with @Hidden") {

      val helpLines = Help[Options].help(format).linesIterator.toVector

      test {
        val res         = helpLines.count(_.contains("--first"))
        val expectedRes = 1
        assert(res == expectedRes)
      }
      test {
        val res         = helpLines.count(_.contains("--second"))
        val expectedRes = 0
        assert(res == expectedRes)
      }
    }

    test("add a help message for fields annotated with @Hidden in full help") {

      val helpLines = Help[Options].help(format, showHidden = true).linesIterator.toVector

      test {
        val res         = helpLines.count(_.contains("--first"))
        val expectedRes = 1
        assert(res == expectedRes)
      }
      test {
        val res         = helpLines.count(_.contains("--second"))
        val expectedRes = 1
        assert(res == expectedRes)
      }
    }

    test("duplicates") {

      import Definitions.Duplicates._

      test {
        val dup = Help[Foo].duplicates
        assert(dup.nonEmpty)

        val expected = Map("--foo-bar" -> Seq("fooBar", "foo-bar"))
        val res      = dup.mapValues(_.map(_.name.name)).iterator.toMap
        assert(res == expected)
      }

      test {
        val dup = Help[Bar].duplicates
        assert(dup.nonEmpty)

        val expected = Map("--foo-bar" -> Seq("fooBar", "other"))
        val res      = dup.mapValues(_.map(_.name.name)).iterator.toMap
        assert(res == expected)
      }

      test("ensureNoDuplicates message") {
        val message =
          try {
            Help[Bar].ensureNoDuplicates()
            ""
          }
          catch {
            case e: Exception => e.getMessage
          }
        assert(message == "Found duplicated arguments: --foo-bar (2 times).")
      }

      test {
        val dup = Help[Second].duplicates
        assert(dup.nonEmpty)

        val expected = Map("--foo-bar" -> Seq("fooBar", "foo-bar"))
        val res      = dup.mapValues(_.map(_.name.name)).iterator.toMap
        assert(res == expected)
      }

    }

    test("generate a help message with custom formatter") {

      implicit val p: Parser[FewArgs] = {
        val parser: Parser[FewArgs] = Parser.derive
        parser.nameFormatter((n: Name) => n.name)
      }
      val message = Help[FewArgs].help(format)

      val expectedMessage =
        """Usage: few-args [options]
          |
          |Options:
          |  --value string
          |  --numFoo int""".stripMargin

      checkLines(message, expectedMessage)
    }

    test("generate help message for commands") {
      val entryPoint = new CommandsEntryPoint {
        def progName                = "foo"
        override def defaultCommand = Some(First)
        def commands                = Seq(First, Second, Third)
      }
      val help = entryPoint.help.help(format)
      val expected =
        """Usage: foo <COMMAND> [options]
          |
          |Help options:
          |  --usage            Print usage and exit
          |  -h, -help, --help  Print help message and exit
          |
          |Other options:
          |  -f, --foo string
          |  --bar int
          |
          |Commands:
          |  first
          |  second
          |  third   Third help message""".stripMargin

      assert(help == expected)
    }

    test("group commands in help message") {
      val entryPoint = new CommandsEntryPoint {
        def progName                = "foo"
        override def defaultCommand = Some(CommandGroups.First)
        def commands = Seq(CommandGroups.First, CommandGroups.Second, CommandGroups.Third)
      }
      val help = entryPoint.help.help(format)
      val expected =
        """Usage: foo <COMMAND> [options]
          |
          |Help options:
          |  --usage            Print usage and exit
          |  -h, -help, --help  Print help message and exit
          |
          |Other options:
          |  -f, --foo string
          |  --bar int
          |
          |Aa commands:
          |  first
          |  third  Third help message
          |
          |Bb commands:
          |  second""".stripMargin

      assert(help == expected)
    }
    test("empty help in help message") {
      val entryPoint = new CommandsEntryPoint {
        def progName                = "foo"
        override def defaultCommand = Some(CommandGroups.First)
        def commands = Seq(CommandGroups.First, CommandGroups.Second, CommandGroups.Third)

        override def help: RuntimeCommandsHelp = new RuntimeCommandsHelp(
          progName,
          None,
          Help[Unit](),
          commands.map(cmd =>
            new RuntimeCommandHelp(cmd.names, cmd.finalHelp, cmd.group, cmd.hidden)
          ),
          None
        )
      }
      val help = entryPoint.help.help(format)
      val expected =
        """Usage: foo <COMMAND>
          |
          |Aa commands:
          |  first
          |  third  Third help message
          |
          |Bb commands:
          |  second""".stripMargin

      assert(help == expected)
    }
    test("help message with summary description") {
      val entryPoint = new CommandsEntryPoint {
        def progName                = "foo"
        override def defaultCommand = Some(CommandGroups.First)
        def commands = Seq(CommandGroups.First, CommandGroups.Second, CommandGroups.Third)

        override def help: RuntimeCommandsHelp = new RuntimeCommandsHelp(
          progName,
          Some("Description"),
          Help[Unit](),
          commands.map(cmd =>
            new RuntimeCommandHelp(cmd.names, cmd.finalHelp, cmd.group, cmd.hidden)
          ),
          Some("Summary Description")
        )
      }
      val help = entryPoint.help.help(format)
      val expected =
        """Usage: foo <COMMAND>
          |Description
          |
          |Aa commands:
          |  first
          |  third  Third help message
          |
          |Bb commands:
          |  second
          |
          |Summary Description""".stripMargin

      assert(help == expected)
    }
    test("short help message with hidden group") {
      val entryPoint = new CommandsEntryPoint {
        def progName                = "foo"
        override def defaultCommand = Some(CommandGroups.First)
        def commands = Seq(CommandGroups.First, CommandGroups.Second, CommandGroups.Third)
      }
      val formatWithHiddenGroup = format.copy(hiddenGroups =
        Some(Seq(
          CommandGroups.First.group,
          CommandGroups.Third.group
        ))
      )
      val shortHelp = entryPoint.help.help(formatWithHiddenGroup)
      val fullHelp  = entryPoint.help.help(formatWithHiddenGroup, showHidden = true)
      val hiddenGroupEntries = """
                                 |
                                 |Aa commands:
                                 |  first
                                 |  third  Third help message""".stripMargin
      def expected(showHidden: Boolean) =
        s"""Usage: foo <COMMAND> [options]
           |
           |Help options:
           |  --usage            Print usage and exit
           |  -h, -help, --help  Print help message and exit
           |
           |Other options:
           |  -f, --foo string
           |  --bar int${if (showHidden) hiddenGroupEntries else ""}
           |
           |Bb commands:
           |  second""".stripMargin

      assert(shortHelp == expected(showHidden = false))
      assert(fullHelp == expected(showHidden = true))
    }
    test("full help message with hidden group") {
      val entryPoint = new CommandsEntryPoint {
        def progName = "foo"

        override def defaultCommand = Some(CommandGroups.First)

        def commands = Seq(CommandGroups.First, CommandGroups.Second, CommandGroups.Third)
      }
      val formatWithHiddenGroup = format.copy(hiddenGroupsWhenShowHidden =
        Some(Seq(
          CommandGroups.First.group,
          CommandGroups.Third.group
        ))
      )
      val shortHelp = entryPoint.help.help(formatWithHiddenGroup)
      val fullHelp  = entryPoint.help.help(formatWithHiddenGroup, showHidden = true)
      val hiddenGroupEntries =
        """
          |
          |Aa commands:
          |  first
          |  third  Third help message""".stripMargin

      def expected(showHidden: Boolean) =
        s"""Usage: foo <COMMAND> [options]
           |
           |Help options:
           |  --usage            Print usage and exit
           |  -h, -help, --help  Print help message and exit
           |
           |Other options:
           |  -f, --foo string
           |  --bar int${if (showHidden) "" else hiddenGroupEntries}
           |
           |Bb commands:
           |  second""".stripMargin

      assert(shortHelp == expected(showHidden = false))
      assert(fullHelp == expected(showHidden = true))
    }
    test("short help message with filtered args") {
      val entryPoint: CommandsEntryPoint = new CommandsEntryPoint {
        def progName = "foo"

        override def defaultCommand = Some(CommandGroups.First)

        def commands = Seq(CommandGroups.First, CommandGroups.Second, CommandGroups.Third)
      }
      val filterArgsFunction    = (a: Arg) => !a.tags.exists(_.name == "foo")
      val formatWithHiddenGroup = format.copy(filterArgs = Some(filterArgsFunction))
      val shortHelp             = entryPoint.help.help(formatWithHiddenGroup)
      val fullHelp              = entryPoint.help.help(formatWithHiddenGroup, showHidden = true)
      val fooEntry =
        """
          |  -f, --foo string""".stripMargin
      def expected(showHidden: Boolean) =
        s"""Usage: foo <COMMAND> [options]
           |
           |Help options:
           |  --usage            Print usage and exit
           |  -h, -help, --help  Print help message and exit
           |
           |Other options:${if (showHidden) fooEntry else ""}
           |  --bar int
           |
           |Aa commands:
           |  first
           |  third  Third help message
           |
           |Bb commands:
           |  second""".stripMargin
      assert(shortHelp == expected(showHidden = false))
      assert(fullHelp == expected(showHidden =
        true
      )) // the filter shouldn't be applied for full help
    }
    test("full help message with filtered args") {
      val entryPoint: CommandsEntryPoint = new CommandsEntryPoint {
        def progName = "foo"

        override def defaultCommand = Some(CommandGroups.First)

        def commands = Seq(CommandGroups.First, CommandGroups.Second, CommandGroups.Third)
      }
      val filterArgsFunction    = (a: Arg) => !a.tags.exists(_.name == "foo")
      val formatWithHiddenGroup = format.copy(filterArgsWhenShowHidden = Some(filterArgsFunction))
      val shortHelp             = entryPoint.help.help(formatWithHiddenGroup)
      val fullHelp              = entryPoint.help.help(formatWithHiddenGroup, showHidden = true)
      val fooEntry =
        """
          |  -f, --foo string""".stripMargin
      def expected(showHidden: Boolean) =
        s"""Usage: foo <COMMAND> [options]
           |
           |Help options:
           |  --usage            Print usage and exit
           |  -h, -help, --help  Print help message and exit
           |
           |Other options:${if (showHidden) "" else fooEntry}
           |  --bar int
           |
           |Aa commands:
           |  first
           |  third  Third help message
           |
           |Bb commands:
           |  second""".stripMargin
      assert(shortHelp == expected(showHidden =
        false
      )) // the filter shouldn't be applied for short help
      assert(fullHelp == expected(showHidden = true))
    }
    test("hidden commands in help message") {
      val entryPoint = new CommandsEntryPoint {
        def progName                = "foo"
        override def defaultCommand = Some(HiddenCommands.First)
        def commands = Seq(HiddenCommands.First, HiddenCommands.Second, HiddenCommands.Third)
      }
      test("hidden by default") {
        val help = entryPoint.help.help(format)
        val expected =
          """Usage: foo <COMMAND> [options]
            |
            |Help options:
            |  --usage            Print usage and exit
            |  -h, -help, --help  Print help message and exit
            |
            |Other options:
            |  -f, --foo string
            |  --bar int
            |
            |Aa commands:
            |  third  Third help message
            |
            |Bb commands:
            |  second""".stripMargin

        assert(help == expected)
      }
      test("shown when asked") {
        val help = entryPoint.help.help(format, showHidden = true)
        val expected =
          """Usage: foo <COMMAND> [options]
            |
            |Help options:
            |  --usage            Print usage and exit
            |  -h, -help, --help  Print help message and exit
            |
            |Other options:
            |  -f, --foo string
            |  --bar int
            |
            |Aa commands:
            |  first  (hidden)
            |  third  Third help message
            |
            |Bb commands:
            |  second""".stripMargin

        assert(help == expected)
      }
    }
    test("help messages with names limit") {
      val entryPoint: CommandsEntryPoint = new CommandsEntryPoint {
        def progName                = "foo"
        override def defaultCommand = Some(Fourth)
        def commands                = Seq(Fourth)
      }

      for (namesLimit <- Seq(-1, 1, 2, 3, 4, 5, 6)) {
        val formatWithNamesLimit = format.copy(namesLimit = Some(namesLimit))
        val shortHelp            = entryPoint.help.help(formatWithNamesLimit)
        val fullHelp             = entryPoint.help.help(formatWithNamesLimit, showHidden = true)

        def getOptionNamesTextRepresentation(optionNames: String*): String =
          if (namesLimit < 1)
            optionNames.sortBy(_.length).mkString(", ")
          else
            optionNames.take(namesLimit)
              .sortBy(_.length)
              .mkString(", ")
              .padTo("--usage".length, ' ')

        val expectedOptionNames = getOptionNamesTextRepresentation(
          "--fourth",
          "--four-option",
          "-f",
          "--four",
          "--f-opt"
        )

        val expectedHelpNames = getOptionNamesTextRepresentation(
          "--help",
          "-h",
          "-help"
        )

        val expectedShortHelp =
          s"""  $expectedHelpNames  Print help message and exit
             |
             |Other options:
             |  $expectedOptionNames int
             |
             |Commands:
             |  fourth""".stripMargin

        val expectedFullHelp =
          """Usage: foo <COMMAND> [options]
            |
            |Help options:
            |  --usage            Print usage and exit
            |  -h, -help, --help  Print help message and exit
            |
            |Other options:
            |  -f, --four, --f-opt, --fourth, --four-option int
            |
            |Commands:
            |  fourth""".stripMargin

        assert(shortHelp.endsWith(expectedShortHelp))
        assert(fullHelp == expectedFullHelp) // the limit shouldn't be applied for full help
      }
    }

    test("wrap long descriptions") {
      import caseapp.core.help.WordUtils
      def wrap(s: String, width: Int, wrapLongWords: Boolean = true) =
        WordUtils.wrap(s, width, Some("\n"), wrapLongWords, " ")

      test("several lines") {
        val res = wrap("aaaa bbbb cccc dddd eeee", 10)
        assert(res == "aaaa bbbb\ncccc dddd\neeee")
      }
      test("long words") {
        val res = wrap("aaaaaaaaaaaaaaaaaaaaaaaaa bb", 10)
        assert(res == "aaaaaaaaaa\naaaaaaaaaa\naaaaa bb")
      }
      test("long words not wrapped") {
        val res = wrap("aa bbbbbbbbbbbbbbbbbbbb cc dd ee", 10, wrapLongWords = false)
        assert(res == "aa\nbbbbbbbbbbbbbbbbbbbb\ncc dd ee")
      }
      test("keep existing line breaks") {
        val res = Help.reflowed("aaaa bbbb\ncccc dddd eeee ffff", "\n", 10)
        assert(res == "aaaa bbbb\ncccc dddd\neeee ffff")
      }
      test("help message") {
        val message = Help[ExampleWithHelpMessage]
          .copy(helpMessage = Some(HelpMessage("aaaa bbbb cccc dddd eeee")))
          .help(format.copy(terminalWidthOpt = Some(10)))
        val expectedMessage =
          """Usage: example-with-help-message [options]
            |aaaa bbbb
            |cccc dddd
            |eeee
            |
            |Options:
            |  --foo string
            |  --bar int""".stripMargin
        checkLines(message, expectedMessage)
      }
    }

    test("groups with only hidden options") {
      val help = Help[Options]().copy(
        args = Seq(
          Arg("aa").copy(noHelp = true, isFlag = true, group = Some(Group("A"))),
          Arg("bb").copy(isFlag = true, group = Some(Group("B"))),
          Arg("cc").copy(isFlag = true)
        ),
        progName = "prog"
      )
      val message = help.help(format)
      val expected =
        """Usage: prog [options]
          |
          |B options:
          |  --bb
          |
          |Other options:
          |  --cc""".stripMargin
      checkLines(message, expected)
      assert(!message.contains("\n\n\n"))

      test("only ungrouped visible") {
        val message0 = help.copy(args = help.args.filter(_.name.name != "bb")).help(format)
        val expected0 =
          """Usage: prog [options]
            |
            |Options:
            |  --cc""".stripMargin
        checkLines(message0, expected0)
      }
    }

    test("hide ungrouped options") {
      val help = Help[Options]().copy(
        args = Seq(
          Arg("bb").copy(isFlag = true, group = Some(Group("B"))),
          Arg("cc").copy(isFlag = true)
        ),
        progName = "prog"
      )
      val message = help.help(format.copy(hiddenGroups = Some(Seq(""))))
      val expected =
        """Usage: prog [options]
          |
          |B options:
          |  --bb""".stripMargin
      checkLines(message, expected)
    }

    test("ungrouped commands come last") {
      val entryPoint = new CommandsEntryPoint {
        def progName = "foo"
        def commands = Seq(First, CommandGroups.Second)
      }
      val help = entryPoint.help.help(format)
      assert(help.endsWith(
        """Bb commands:
          |  second
          |
          |Other commands:
          |  first""".stripMargin
      ))
    }

    test("only hidden commands") {
      val entryPoint = new CommandsEntryPoint {
        def progName = "foo"
        def commands = Seq(HiddenCommands.First)
      }
      val help = entryPoint.help.help(format)
      assert(!help.endsWith(format.newLine + format.newLine))
      assert(!help.contains("commands:"))
    }

    test("command help") {
      import caseapp.core.help.CommandHelp
      val help = CommandHelp(Nil, None, Some(HelpMessage("Does things")))
      assert(help.usageMessage("prog", Seq("cmd")) == "Usage: prog cmd")
      assert(
        help.copy(argsNameOption = Some("file")).usageMessage("prog", Seq("cmd")) ==
          "Usage: prog cmd <file>"
      )
      val message = help.helpMessage("prog", Seq("cmd"))
      val expected = Seq("Command: cmd", "Does things", "Usage: prog cmd", "", "")
        .mkString(Help.NL)
      assert(message == expected)
    }

    test("ragged tables") {
      import caseapp.core.help.Table
      import caseapp.core.util.fansi
      val table = Table(Vector(
        Seq[fansi.Str]("a"),
        Seq[fansi.Str]("bbb", "c", "dd")
      ))
      assert(table.widths == Seq(3, 1, 2))
      val rendered = table.render(" ", "", "\n", Vector(3))
      assert(rendered == "a\nbbb c dd")
    }
  }

}

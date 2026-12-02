package caseapp

import utest._

object CompletionInstallTests extends TestSuite {

  private def shellTest(
    shell: String,
    expectedFiles: Seq[(os.SubPath, String)],
    completeCommandName0: List[String] = List("complete")
  ): Unit = {
    val shell0 = shell
    val dir    = os.temp.dir(prefix = "case-app-test")
    try {
      val prog = new CommandsEntryPoint {
        override def completionHome           = dir.toNIO
        override def shell                    = Some(shell0)
        override def completionXdgHome        = None
        override def completionZDotDir        = None
        override def enableCompletionsCommand = true
        override def completeCommandName      = completeCommandName0
        def progName                          = "prog"
        def commands = Seq(
          CompletionDefinitions.Commands.First,
          CompletionDefinitions.Commands.Second,
          CompletionDefinitions.Commands.BackTick
        )
      }

      prog.main(Array("completions", "install"))
      def listFiles() = os.walk(dir)
        .filter(!os.isDir(_))
        .map { f =>
          val relPath = f.relativeTo(dir).asSubPath
          val content = os.read(f).replaceAll(dir.toString, "\\$HOME")
          (relPath, content)
        }
        .sortBy(_._1.toString)
      val files          = listFiles()
      val expectedFiles0 = expectedFiles.sortBy(_._1.toString)
      if (files != expectedFiles0) {
        pprint.err.log(expectedFiles0)
        pprint.err.log(files)
      }
      assert(files == expectedFiles0)

      prog.main(Array("completions", "uninstall"))
      val remaining = listFiles().filter(_._2.nonEmpty)
      if (!remaining.isEmpty)
        pprint.err.log(remaining)
      assert(remaining.isEmpty)
    }
    finally os.remove.all(dir)
  }

  final class Exited(val code: Int) extends Exception(s"exit $code")

  private class TestProg(dir: os.Path, shell0: String) extends CommandsEntryPoint {
    val output                            = new StringBuilder
    override def completionHome           = dir.toNIO
    override def shell                    = Some(shell0)
    override def completionXdgHome        = None
    override def completionZDotDir        = None
    override def enableCompletionsCommand = true
    override def enableCompleteCommand    = true
    override def exit(code: Int): Nothing = throw new Exited(code)
    override def printLine(line: String, toStderr: Boolean): Unit =
      if (!toStderr) output.append(line + "\n")
    def progName = "prog"
    def commands = Seq(CompletionDefinitions.Commands.First)
  }

  private def exitCode(f: => Unit): Option[Int] =
    try {
      f
      None
    }
    catch {
      case e: Exited => Some(e.code)
    }

  val tests = Tests {
    test("fish with output directory") {
      val dir = os.temp.dir(prefix = "case-app-test")
      try {
        val prog = new TestProg(dir, "fish")
        val out  = dir / "out"
        prog.main(Array("completions", "install", "--output", out.toString))
        assert(os.isFile(out / "prog.fish"))
        prog.main(Array("completions", "uninstall", "--output", out.toString))
        assert(!os.exists(out / "prog.fish"))
      }
      finally os.remove.all(dir)
    }

    test("working directory parameter") {
      val dir = os.temp.dir(prefix = "case-app-test")
      try {
        val prog = new TestProg(dir, "zsh")
        val work = dir / "work"
        prog.completionsInstall(
          Some(work.toString),
          caseapp.core.complete.CompletionsInstallOptions()
        )
        assert(os.isFile(work / "zsh" / "_prog"))
        prog.completionsUninstall(
          Some(work.toString),
          caseapp.core.complete.CompletionsUninstallOptions()
        )
        assert(!os.exists(work / "zsh" / "_prog"))
      }
      finally os.remove.all(dir)
    }

    test("env goes through printLine") {
      val dir = os.temp.dir(prefix = "case-app-test")
      try {
        val prog = new TestProg(dir, "bash")
        prog.main(Array("completions", "install", "--env"))
        assert(prog.output.toString.contains("complete -F _prog_completions prog"))
      }
      finally os.remove.all(dir)
    }

    test("unexpected arguments") {
      val dir = os.temp.dir(prefix = "case-app-test")
      try {
        val prog = new TestProg(dir, "bash")
        assert(exitCode(prog.main(Array("completions", "install", "foo"))) == Some(1))
        assert(exitCode(prog.main(Array("completions", "uninstall", "foo"))) == Some(1))
        assert(exitCode(prog.main(Array("completions", "install", "--help"))) == Some(0))
      }
      finally os.remove.all(dir)
    }

    test("invalid complete index") {
      val dir = os.temp.dir(prefix = "case-app-test")
      try {
        val prog = new TestProg(dir, "bash")
        assert(exitCode(prog.main(Array("complete", "bash-v1", "foo", "prog"))) == Some(1))
        assert(exitCode(prog.main(Array("complete", "bash-v1", "1", "prog"))) == None)
        assert(exitCode(prog.main(Array("complete", "bash-v1", "0", "prog"))) == None)
      }
      finally os.remove.all(dir)
    }

    test("zsh") {
      shellTest(
        "zsh",
        Seq(
          os.sub / ".config" / "zsh" / "completions" / "_prog" ->
            """#compdef _prog prog
              |
              |function _prog {
              |  eval "$(prog complete zsh-v1 $CURRENT "${words[@]}")"
              |}
              |""".stripMargin,
          os.sub / ".zshrc" ->
            """
              |# >>> prog completions >>>
              |fpath=("$HOME/.config/zsh/completions" $fpath)
              |autoload -Uz compinit && compinit
              |# <<< prog completions <<<
              |""".stripMargin
        )
      )
    }

    test("bash") {
      shellTest(
        "bash",
        Seq(
          os.sub / ".bashrc" ->
            """
              |# >>> prog completions >>>
              |_prog_completions() {
              |  local IFS=$'\n'
              |  eval "$(prog complete bash-v1 "$(( $COMP_CWORD + 1 ))" "${COMP_WORDS[@]}")"
              |}
              |
              |complete -F _prog_completions prog
              |# <<< prog completions <<<
              |""".stripMargin
        )
      )
    }

    test("fish") {
      shellTest(
        "fish",
        Seq(
          os.sub / ".config" / "fish" / "completions" / "prog.fish" ->
            """
              |# >>> prog completions >>>
              |function __prog_complete
              |    set -l previous (__fish_print_cmd_args)
              |    set -l current (commandline -ct)
              |    set -l completions (prog complete fish-v1 (math 1 + (count $previous)) $previous $current | string match -v -- '')
              |    if set -q completions[1]
              |        printf '%s\n' $completions
              |    else
              |        __fish_complete_path $current
              |    end
              |end
              |
              |complete -c prog -f -a '(__prog_complete)'
              |# <<< prog completions <<<
              |""".stripMargin
        )
      )
    }

    test("custom complete command name") {
      test("zsh") {
        shellTest(
          "zsh",
          Seq(
            os.sub / ".config" / "zsh" / "completions" / "_prog" ->
              """#compdef _prog prog
                |
                |function _prog {
                |  eval "$(prog internal complete zsh-v1 $CURRENT "${words[@]}")"
                |}
                |""".stripMargin,
            os.sub / ".zshrc" ->
              """
                |# >>> prog completions >>>
                |fpath=("$HOME/.config/zsh/completions" $fpath)
                |autoload -Uz compinit && compinit
                |# <<< prog completions <<<
                |""".stripMargin
          ),
          completeCommandName0 = List("internal", "complete")
        )
      }

      test("bash") {
        shellTest(
          "bash",
          Seq(
            os.sub / ".bashrc" ->
              """
                |# >>> prog completions >>>
                |_prog_completions() {
                |  local IFS=$'\n'
                |  eval "$(prog internal complete bash-v1 "$(( $COMP_CWORD + 1 ))" "${COMP_WORDS[@]}")"
                |}
                |
                |complete -F _prog_completions prog
                |# <<< prog completions <<<
                |""".stripMargin
          ),
          completeCommandName0 = List("internal", "complete")
        )
      }

      test("fish") {
        shellTest(
          "fish",
          Seq(
            os.sub / ".config" / "fish" / "completions" / "prog.fish" ->
              """
                |# >>> prog completions >>>
                |function __prog_complete
                |    set -l previous (__fish_print_cmd_args)
                |    set -l current (commandline -ct)
                |    set -l completions (prog internal complete fish-v1 (math 1 + (count $previous)) $previous $current | string match -v -- '')
                |    if set -q completions[1]
                |        printf '%s\n' $completions
                |    else
                |        __fish_complete_path $current
                |    end
                |end
                |
                |complete -c prog -f -a '(__prog_complete)'
                |# <<< prog completions <<<
                |""".stripMargin
          ),
          completeCommandName0 = List("internal", "complete")
        )
      }
    }
  }
}

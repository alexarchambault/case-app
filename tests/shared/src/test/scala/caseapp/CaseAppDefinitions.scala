package caseapp

import caseapp.core.Error

object CaseAppDefinitions {

  object HasHelp {
    final class Errored(val error: Error) extends Exception(error.message)
    final case class Options()
    object App extends CaseApp[Options] {
      override def hasHelp = false
      override def error(error: Error) =
        throw new Errored(error)
      def run(options: Options, args: RemainingArgs): Unit =
        ???
    }
  }

  object IgnoreAndStop {
    final case class Options(value: String = "")
    object App extends CaseApp[Options] {
      override def ignoreUnrecognized      = true
      override def stopAtFirstUnrecognized = true
      def run(options: Options, args: RemainingArgs): Unit =
        ???
    }
  }

  object CustomHelpAndFormatter {
    final case class Options(fooBar: String = "")
    object App extends CaseApp[Options] {
      override def nameFormatter: caseapp.core.util.Formatter[Name] =
        new caseapp.core.util.Formatter[Name] {
          def format(name: Name) = name.name
        }
      override def help = super.help.copy(
        helpMessage = Some(HelpMessage("Custom help message"))
      )
      def run(options: Options, args: RemainingArgs): Unit =
        ???
    }
  }

}

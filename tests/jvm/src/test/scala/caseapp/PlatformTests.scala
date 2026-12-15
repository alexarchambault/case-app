package caseapp

import java.util.{Calendar, GregorianCalendar}
import utest._
import java.nio.file._
import caseapp.core.Error
import caseapp.core.help.WithHelp

object PlatformTests extends TestSuite {

  final case class WithCalendar(
    date: Calendar
  )

  implicit lazy val withCalendarParser0: Parser[WithCalendar] = Parser.derive

  val withCalendarParser: Seq[String] => Either[
    caseapp.core.Error,
    (Either[Error, WithCalendar], Boolean, Boolean, Seq[String])
  ] =
    CaseApp.parseWithHelp[WithCalendar] _

  final case class WithJavaTime(
    date: Option[java.time.LocalDate] = None,
    dateTime: Option[java.time.LocalDateTime] = None,
    instant: Option[java.time.Instant] = None,
    duration: Option[java.time.Duration] = None
  )

  final case class WithPath(
    path: Path
  )

  // unused, but we check that this derives a Parser for WithPath
  private def checkDerivation(args: Seq[String]) =
    CaseApp.parseWithHelp[WithPath](args)

  val tests = TestSuite {
    test("parse a date") {
      val res = Parser[WithCalendar].parse(Seq("--date", "2014-10-23"))
      val expectedRes = Right((
        WithCalendar(date = new GregorianCalendar(2014, 9, 23)),
        Nil
      ))
      assert(res == expectedRes)
    }

    test("reject invalid dates") {
      val invalid = Seq("2014-13-45", "2014-02-30", "2014-10-23junk", "2014/10/23", "")
      for (value <- invalid) {
        val res = Parser[WithCalendar].parse(Seq("--date", value))
        assert(res.isLeft)
      }
    }

    test("parse dates concurrently") {
      import scala.concurrent.{Await, Future}
      import scala.concurrent.ExecutionContext.Implicits.global
      import scala.concurrent.duration.Duration
      val dates = (1 to 28).map(day => f"2014-10-$day%02d")
      val futures = (1 to 8).map { _ =>
        Future {
          for (_ <- 1 to 200; (date, idx) <- dates.zipWithIndex) yield {
            val res = Parser[WithCalendar].parse(Seq("--date", date))
            res == Right((WithCalendar(new GregorianCalendar(2014, 9, idx + 1)), Nil))
          }
        }
      }
      val results = Await.result(Future.sequence(futures), Duration.Inf).flatten
      assert(results.forall(identity))
    }

    test("parse java.time values") {
      import java.time._
      val res = Parser[WithJavaTime].parse(Seq(
        "--date",
        "2024-01-31",
        "--date-time",
        "2024-01-31T10:15:30",
        "--instant",
        "2024-01-31T10:15:30Z",
        "--duration",
        "PT15M"
      )).map(_._1)
      val expected = WithJavaTime(
        Some(LocalDate.of(2024, 1, 31)),
        Some(LocalDateTime.of(2024, 1, 31, 10, 15, 30)),
        Some(Instant.parse("2024-01-31T10:15:30Z")),
        Some(Duration.ofMinutes(15))
      )
      assert(res == Right(expected))
      for (args <- Seq(Seq("--date", "2024-02-30"), Seq("--duration", "15 minutes")))
        assert(Parser[WithJavaTime].parse(args).isLeft)
    }

    test("parse a path") {
      val res = Parser[WithPath].parse(Seq("--path", "/path/to/file.ext"))
      val expectedRes = Right((
        WithPath(path = Paths.get("/path/to/file.ext")),
        Nil
      ))
      assert(res == expectedRes)
    }
  }

}

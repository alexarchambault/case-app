package caseapp.core.argparser

import java.nio.file.Path
import java.time.{Duration, Instant, LocalDate, LocalDateTime}
import java.time.format.{DateTimeFormatter, DateTimeParseException}
import java.util.{Calendar, GregorianCalendar}

import caseapp.core.Error

abstract class PlatformArgParsers {

  implicit val path: ArgParser[Path] =
    PathArgParser.parser

  /** Parses dates like `2024-01-31` (strictly: invalid days or months, or trailing characters, are
    * rejected), as `Calendar`s set to midnight in the default time zone
    */
  implicit val calendar: ArgParser[Calendar] =
    SimpleArgParser.from("yyyy-MM-dd") { s =>
      // DateTimeFormatter is immutable and thread-safe, unlike SimpleDateFormat
      try {
        val date = LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE)
        Right(new GregorianCalendar(date.getYear, date.getMonthValue - 1, date.getDayOfMonth))
      }
      catch {
        case e: DateTimeParseException =>
          Left(Error.MalformedValue("date", Option(e.getMessage).getOrElse("")))
      }
    }

  private def javaTime[T](description: String, typeName: String)(
    parse: String => T
  ): ArgParser[T] =
    SimpleArgParser.from(description) { s =>
      try Right(parse(s))
      catch {
        case e: DateTimeParseException =>
          Left(Error.MalformedValue(typeName, Option(e.getMessage).getOrElse("")))
      }
    }

  /** Parses dates like `2024-01-31` */
  implicit val localDate: ArgParser[LocalDate] =
    javaTime("yyyy-MM-dd", "date")(LocalDate.parse(_, DateTimeFormatter.ISO_LOCAL_DATE))

  /** Parses date-times like `2024-01-31T10:15:30` */
  implicit val localDateTime: ArgParser[LocalDateTime] =
    javaTime("yyyy-MM-ddTHH:mm:ss", "date-time")(
      LocalDateTime.parse(_, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
    )

  /** Parses instants like `2024-01-31T10:15:30Z` */
  implicit val instant: ArgParser[Instant] =
    javaTime("instant", "instant")(Instant.parse(_))

  /** Parses ISO-8601 durations like `PT15M` or `P2DT3H` */
  implicit val duration: ArgParser[Duration] =
    javaTime("duration", "duration")(Duration.parse(_))

}

// kept for binary compatibility (it used to hold a SimpleDateFormat)
object PlatformArgParsers

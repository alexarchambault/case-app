package caseapp.core.argparser

import java.nio.file.{InvalidPathException, Path, Paths}
import java.time.LocalDate
import java.time.format.{DateTimeFormatter, DateTimeParseException}
import java.util.{Calendar, GregorianCalendar}

import caseapp.core.Error

abstract class PlatformArgParsers {

  implicit val path: ArgParser[Path] =
    SimpleArgParser.from("path/to/file") { pathString =>
      try Right(Paths.get(pathString))
      catch {
        case e: InvalidPathException =>
          Left(Error.MalformedValue("path", e.getMessage))
      }
    }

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

}

// kept for binary compatibility (it used to hold a SimpleDateFormat)
object PlatformArgParsers

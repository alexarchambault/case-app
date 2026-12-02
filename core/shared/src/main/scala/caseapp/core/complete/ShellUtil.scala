package caseapp.core.complete

/** Helpers to put program names and paths in the generated shell scripts */
private[caseapp] object ShellUtil {

  private def isSafeChar(c: Char): Boolean =
    (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') ||
    "_-./=:,+@%".indexOf(c.toInt) >= 0

  /** `s`, quoted for POSIX shells and fish, if it contains special characters */
  def quote(s: String): String =
    if (s.nonEmpty && s.forall(isSafeChar)) s
    else "'" + s.replace("'", "'\\''") + "'"

  /** `s`, with the characters that can't be used in function names replaced by `_` */
  def identifier(s: String): String =
    s.map(c =>
      if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) c else '_'
    )

  /** `s`, escaped to be put between double quotes */
  def escapeDoubleQuoted(s: String): String =
    s.flatMap {
      case c @ ('"' | '$' | '`' | '\\') => "\\" + c
      case c                            => c.toString
    }
}

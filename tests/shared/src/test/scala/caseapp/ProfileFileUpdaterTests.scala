package caseapp

import caseapp.core.app.ProfileFileUpdater
import utest._

object ProfileFileUpdaterTests extends TestSuite {

  private def add(content: String, addition: String = "foo\nbar\n") =
    ProfileFileUpdater.withSection(content, "prog", addition)
  private def remove(content: String) =
    ProfileFileUpdater.withoutSection(content, "prog")

  private val section =
    """# >>> prog >>>
      |foo
      |bar
      |# <<< prog <<<
      |""".stripMargin

  val tests = Tests {
    test("empty file") {
      val updated = add("")
      assert(updated == "\n" + section)
      assert(add(updated) == updated)
      assert(remove(updated) == Some(""))
    }

    test("lines before and after") {
      val content = "export A=1\n\n" + section + "export B=2\n"
      test("update") {
        val updated = add(content, "other\n")
        val expected =
          "export A=1\n\n" + section.replace("foo\nbar\n", "other\n") + "export B=2\n"
        assert(updated == expected)
        assert(add(updated, "foo\nbar\n") == content)
      }
      test("idempotent") {
        assert(add(content) == content)
      }
      test("remove") {
        assert(remove(content) == Some("export A=1\nexport B=2\n"))
      }
    }

    test("no trailing new line") {
      val updated = add("export A=1")
      assert(updated == "export A=1\n\n" + section)
      assert(remove(updated) == Some("export A=1\n"))
    }

    test("no empty line before section") {
      val content = "export A=1\n" + section + "export B=2\n"
      assert(remove(content) == Some("export A=1\nexport B=2\n"))
    }

    test("no new line after section") {
      val content = "export A=1\n\n" + section.stripSuffix("\n")
      assert(add(content) == "export A=1\n\n" + section)
      assert(remove(content) == Some("export A=1\n"))
    }

    test("CRLF") {
      val content     = "export A=1\r\n"
      val updated     = add(content)
      val crlfSection = section.replace("\n", "\r\n")
      assert(updated == "export A=1\r\n\r\n" + crlfSection)
      assert(add(updated) == updated)
      assert(remove(updated + "export B=2\r\n") == Some("export A=1\r\nexport B=2\r\n"))
    }

    test("nothing to remove") {
      assert(remove("") == None)
      assert(remove("export A=1\n# >>> prog >>>\nfoo\n") == None)
    }
  }
}

package caseapp

import java.nio.file.{Path, Paths}

import utest._

object PathTests extends TestSuite {

  final case class WithPath(path: Path)

  val tests = Tests {
    test("parse a path") {
      val res = Parser[WithPath].parse(Seq("--path", "/path/to/file.ext"))
      assert(res == Right((WithPath(Paths.get("/path/to/file.ext")), Nil)))
    }
  }
}

package caseapp

import caseapp.core.app.nio.{FileOps, Files, Path, Paths}
import utest._

import scala.scalajs.js
import scala.scalajs.js.Dynamic.{global => g}

object JsNioTests extends TestSuite {

  private lazy val nodeFs   = g.require("fs")
  private lazy val nodeOs   = g.require("os")
  private lazy val nodePath = g.require("path")

  val tests = Tests {
    test("getParent") {
      assert(Paths.get("/a/b").getParent == Paths.get("/a"))
      assert(Paths.get("a/b").getParent == Paths.get("a"))
      assert(Paths.get("./b").getParent == Paths.get("."))
      assert(Paths.get("b").getParent == null)
      assert(Paths.get("/").getParent == null)
    }

    test("getFileName") {
      assert(Paths.get("/a/b").getFileName == Paths.get("b"))
      assert(Paths.get("/").getFileName == null)
    }

    test("resolve") {
      assert(Paths.get("/a").resolve("b") == Paths.get("/a/b"))
      assert(Paths.get("/a").resolve("/c") == Paths.get("/c"))
    }

    test("deleteIfExists") {
      val tmp = nodeFs
        .mkdtempSync(nodePath.join(nodeOs.tmpdir(), "case-app-test-"))
        .asInstanceOf[String]
      try {
        val dir  = Paths.get(tmp)
        val file = dir.resolve("file")
        FileOps.writeFile(file, "a")
        assert(Files.deleteIfExists(file))
        assert(!Files.exists(file))
        assert(!Files.deleteIfExists(file))

        val sub = dir.resolve("sub")
        FileOps.createDirectories(sub)
        FileOps.writeFile(sub.resolve("file"), "a")
        val failed =
          try {
            Files.deleteIfExists(sub)
            false
          }
          catch {
            case _: js.JavaScriptException => true
          }
        assert(failed)
        assert(Files.exists(sub.resolve("file")))
      }
      finally nodeFs.rmSync(tmp, js.Dictionary("recursive" -> true))
    }
  }
}

package caseapp

import utest._

object RecurseFieldTests extends TestSuite {

  final case class Sub(value: Int = 0, other: String = "o")
  final case class SubRequired(required: String)

  final case class WithDefaults(
    @Recurse sub: Sub = Sub(42, "x"),
    @Recurse("req") req: SubRequired = SubRequired("d"),
    foo: Int = 0
  )

  final case class WithGroupAndHidden(
    @Recurse @Group("Sub") sub: Sub = Sub(),
    @Recurse("h") @Hidden hidden: Sub = Sub()
  )

  val tests = Tests {
    test("default values of Recurse fields") {
      test("nothing passed") {
        val res = Parser[WithDefaults].parse(Nil).map(_._1)
        assert(res == Right(WithDefaults(Sub(42, "x"), SubRequired("d"), 0)))
      }
      test("some nested options passed") {
        val res = Parser[WithDefaults].parse(Seq("--value", "3", "--req-required", "r")).map(_._1)
        assert(res == Right(WithDefaults(Sub(3, "o"), SubRequired("r"), 0)))
      }
    }

    test("Group and Hidden on Recurse fields") {
      val args = Parser[WithGroupAndHidden].args
        .map(a => (a.name.name, a.group.map(_.name), a.noHelp))
      val expected = Seq(
        ("value", Some("Sub"), false),
        ("other", Some("Sub"), false),
        ("value", None, true),
        ("other", None, true)
      )
      assert(args == expected)

      val res = Parser[WithGroupAndHidden].parse(Seq("--value", "1", "--h-value", "2")).map(_._1)
      assert(res == Right(WithGroupAndHidden(Sub(1), Sub(2))))
    }
  }
}

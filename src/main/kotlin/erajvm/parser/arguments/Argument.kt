package erajvm.parser.arguments

import erajvm.parser.expression.ExprAst

sealed class Argument {
    var isConst: Boolean = false
    var constStr: String = ""
    var constInt: Long = 0
}

class VoidArgument : Argument()
data class IntArgument(val value: Long) : Argument()
data class StrArgument(val value: String) : Argument()
data class ExpressionArgument(val term: ExprAst?) : Argument()
data class ExpressionArrayArgument(val terms: List<ExprAst>) : Argument()
data class VariableArgument(val name: String) : Argument()
data class ArrayArgument(val name: String, val indices: List<ExprAst>) : Argument()
data class LabelArgument(val name: String) : Argument()
data class FormArgument(val value: String) : Argument()
data class FunctionArgument(val name: String, val args: List<ExprAst>) : Argument()
data class CharaArgument(val charaName: String, val variable: String) : Argument()

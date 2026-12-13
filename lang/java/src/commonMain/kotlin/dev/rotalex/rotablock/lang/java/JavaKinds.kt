package dev.rotalex.rotablock.lang.java

import dev.rotalex.rotablock.core.language.NodeKind

/** The neutral kinds this module produces, each carrying the grammar's own type name. */
internal object JavaKinds {
    val PROGRAM: NodeKind = NodeKind("java.program")
    val CLASS_DECLARATION: NodeKind = NodeKind("java.class_declaration")
    val INTERFACE_DECLARATION: NodeKind = NodeKind("java.interface_declaration")
    val ENUM_DECLARATION: NodeKind = NodeKind("java.enum_declaration")
    val RECORD_DECLARATION: NodeKind = NodeKind("java.record_declaration")
    val METHOD_DECLARATION: NodeKind = NodeKind("java.method_declaration")
    val CONSTRUCTOR_DECLARATION: NodeKind = NodeKind("java.constructor_declaration")
    val FIELD_DECLARATION: NodeKind = NodeKind("java.field_declaration")
    val CONSTANT_DECLARATION: NodeKind = NodeKind("java.constant_declaration")
    val LOCAL_VARIABLE_DECLARATION: NodeKind = NodeKind("java.local_variable_declaration")
    val BLOCK: NodeKind = NodeKind("java.block")
    val CLASS_BODY: NodeKind = NodeKind("java.class_body")
    val INTERFACE_BODY: NodeKind = NodeKind("java.interface_body")
    val ENUM_BODY: NodeKind = NodeKind("java.enum_body")
    val CONSTRUCTOR_BODY: NodeKind = NodeKind("java.constructor_body")
    val ARRAY_INITIALIZER: NodeKind = NodeKind("java.array_initializer")
    val IF_STATEMENT: NodeKind = NodeKind("java.if_statement")
    val WHILE_STATEMENT: NodeKind = NodeKind("java.while_statement")
    val DO_STATEMENT: NodeKind = NodeKind("java.do_statement")
    val FOR_STATEMENT: NodeKind = NodeKind("java.for_statement")
    val ENHANCED_FOR_STATEMENT: NodeKind = NodeKind("java.enhanced_for_statement")
    val RETURN_STATEMENT: NodeKind = NodeKind("java.return_statement")
    val THROW_STATEMENT: NodeKind = NodeKind("java.throw_statement")
    val BREAK_STATEMENT: NodeKind = NodeKind("java.break_statement")
    val CONTINUE_STATEMENT: NodeKind = NodeKind("java.continue_statement")
    val TRY_STATEMENT: NodeKind = NodeKind("java.try_statement")
    val SWITCH_BLOCK: NodeKind = NodeKind("java.switch_block")
    val SWITCH_RULE: NodeKind = NodeKind("java.switch_rule")
    val SWITCH_EXPRESSION: NodeKind = NodeKind("java.switch_expression")
    val ASSERT_STATEMENT: NodeKind = NodeKind("java.assert_statement")
    val SYNCHRONIZED_STATEMENT: NodeKind = NodeKind("java.synchronized_statement")
    val LABELED_STATEMENT: NodeKind = NodeKind("java.labeled_statement")
    val YIELD_STATEMENT: NodeKind = NodeKind("java.yield_statement")
    val EXPRESSION_STATEMENT: NodeKind = NodeKind("java.expression_statement")
    val METHOD_INVOCATION: NodeKind = NodeKind("java.method_invocation")
    val OBJECT_CREATION: NodeKind = NodeKind("java.object_creation_expression")
    val ASSIGNMENT: NodeKind = NodeKind("java.assignment_expression")
    val BINARY: NodeKind = NodeKind("java.binary_expression")
    val TERNARY: NodeKind = NodeKind("java.ternary_expression")
    val UNARY: NodeKind = NodeKind("java.unary_expression")
    val UPDATE: NodeKind = NodeKind("java.update_expression")
    val CAST: NodeKind = NodeKind("java.cast_expression")
    val INSTANCEOF: NodeKind = NodeKind("java.instanceof_expression")
    val LAMBDA: NodeKind = NodeKind("java.lambda_expression")
    val ARRAY_ACCESS: NodeKind = NodeKind("java.array_access")
    val FIELD_ACCESS: NodeKind = NodeKind("java.field_access")
    val THIS: NodeKind = NodeKind("java.this")
    val SUPER: NodeKind = NodeKind("java.super")
    val CLASS_LITERAL: NodeKind = NodeKind("java.class_literal")
    val LINE_COMMENT: NodeKind = NodeKind("java.line_comment")
    val BLOCK_COMMENT: NodeKind = NodeKind("java.block_comment")
    val VARIABLE_DECLARATOR: NodeKind = NodeKind("java.variable_declarator")
    val IMPORT_DECLARATION: NodeKind = NodeKind("java.import_declaration")
    val IDENTIFIER: NodeKind = NodeKind("java.identifier")
    val ARGUMENT_LIST: NodeKind = NodeKind("java.argument_list")
    val DECIMAL_INTEGER_LITERAL: NodeKind = NodeKind("java.decimal_integer_literal")
    val HEX_INTEGER_LITERAL: NodeKind = NodeKind("java.hex_integer_literal")
    val OCTAL_INTEGER_LITERAL: NodeKind = NodeKind("java.octal_integer_literal")
    val BINARY_INTEGER_LITERAL: NodeKind = NodeKind("java.binary_integer_literal")
    val DECIMAL_FLOATING_POINT_LITERAL: NodeKind = NodeKind("java.decimal_floating_point_literal")
    val HEX_FLOATING_POINT_LITERAL: NodeKind = NodeKind("java.hex_floating_point_literal")
    val STRING_LITERAL: NodeKind = NodeKind("java.string_literal")
    val CHARACTER_LITERAL: NodeKind = NodeKind("java.character_literal")
    val TRUE_LITERAL: NodeKind = NodeKind("java.true")
    val FALSE_LITERAL: NodeKind = NodeKind("java.false")
    val NULL_LITERAL: NodeKind = NodeKind("java.null_literal")

    val literals: Set<NodeKind> = setOf(
        DECIMAL_INTEGER_LITERAL,
        HEX_INTEGER_LITERAL,
        OCTAL_INTEGER_LITERAL,
        BINARY_INTEGER_LITERAL,
        DECIMAL_FLOATING_POINT_LITERAL,
        HEX_FLOATING_POINT_LITERAL,
        STRING_LITERAL,
        CHARACTER_LITERAL,
        TRUE_LITERAL,
        FALSE_LITERAL,
        NULL_LITERAL,
    )

    val statements: Set<NodeKind> = setOf(
        IF_STATEMENT, WHILE_STATEMENT, DO_STATEMENT, FOR_STATEMENT, ENHANCED_FOR_STATEMENT,
        RETURN_STATEMENT, THROW_STATEMENT, BREAK_STATEMENT, CONTINUE_STATEMENT, TRY_STATEMENT,
        ASSERT_STATEMENT, SYNCHRONIZED_STATEMENT, LABELED_STATEMENT, YIELD_STATEMENT,
        EXPRESSION_STATEMENT, LOCAL_VARIABLE_DECLARATION, BLOCK,
    )

    val jumps: Set<NodeKind> = setOf(
        RETURN_STATEMENT, THROW_STATEMENT, BREAK_STATEMENT, CONTINUE_STATEMENT,
    )

    val variables: Set<NodeKind> = setOf(FIELD_DECLARATION, LOCAL_VARIABLE_DECLARATION)

    val declarations: Set<NodeKind> = setOf(
        IMPORT_DECLARATION,
        CLASS_DECLARATION, INTERFACE_DECLARATION, ENUM_DECLARATION, RECORD_DECLARATION,
        METHOD_DECLARATION, CONSTRUCTOR_DECLARATION, FIELD_DECLARATION, CONSTANT_DECLARATION,
        LOCAL_VARIABLE_DECLARATION,
    )

    val containers: Set<NodeKind> = setOf(
        CLASS_BODY, INTERFACE_BODY, ENUM_BODY, CONSTRUCTOR_BODY, BLOCK, ARRAY_INITIALIZER,
    )

    val expressions: Set<NodeKind> = setOf(
        METHOD_INVOCATION, OBJECT_CREATION, ASSIGNMENT, BINARY, TERNARY, UNARY, UPDATE, CAST,
        INSTANCEOF, LAMBDA, ARRAY_ACCESS, FIELD_ACCESS, THIS, SUPER, CLASS_LITERAL, SWITCH_EXPRESSION,
    )

    val handled: Set<NodeKind> = setOf(NodeKind.ROOT, PROGRAM, VARIABLE_DECLARATOR) + declarations + containers + statements + expressions + literals
}

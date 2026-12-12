package dev.rotalex.rotablock.lang.kotlin

import dev.rotalex.rotablock.core.language.NodeKind

/** The neutral kinds this module produces, each carrying the grammar's own type name. */
internal object KotlinKinds {
    val SOURCE_FILE: NodeKind = NodeKind("kotlin.source_file")
    val CLASS_DECLARATION: NodeKind = NodeKind("kotlin.class_declaration")
    val OBJECT_DECLARATION: NodeKind = NodeKind("kotlin.object_declaration")
    val COMPANION_OBJECT: NodeKind = NodeKind("kotlin.companion_object")
    val FUNCTION_DECLARATION: NodeKind = NodeKind("kotlin.function_declaration")
    val PROPERTY_DECLARATION: NodeKind = NodeKind("kotlin.property_declaration")
    val SECONDARY_CONSTRUCTOR: NodeKind = NodeKind("kotlin.secondary_constructor")
    val VARIABLE_DECLARATION: NodeKind = NodeKind("kotlin.variable_declaration")
    val IMPORT_HEADER: NodeKind = NodeKind("kotlin.import_header")
    val IMPORT_LIST: NodeKind = NodeKind("kotlin.import_list")
    val TYPE_ALIAS: NodeKind = NodeKind("kotlin.type_alias")
    val CLASS_BODY: NodeKind = NodeKind("kotlin.class_body")
    val ENUM_CLASS_BODY: NodeKind = NodeKind("kotlin.enum_class_body")
    val FUNCTION_BODY: NodeKind = NodeKind("kotlin.function_body")
    val STATEMENTS: NodeKind = NodeKind("kotlin.statements")
    val CONTROL_STRUCTURE_BODY: NodeKind = NodeKind("kotlin.control_structure_body")
    val LAMBDA_LITERAL: NodeKind = NodeKind("kotlin.lambda_literal")
    val IF_EXPRESSION: NodeKind = NodeKind("kotlin.if_expression")
    val WHILE_STATEMENT: NodeKind = NodeKind("kotlin.while_statement")
    val DO_WHILE_STATEMENT: NodeKind = NodeKind("kotlin.do_while_statement")
    val FOR_STATEMENT: NodeKind = NodeKind("kotlin.for_statement")
    val JUMP_EXPRESSION: NodeKind = NodeKind("kotlin.jump_expression")
    val TRY_EXPRESSION: NodeKind = NodeKind("kotlin.try_expression")
    val WHEN_EXPRESSION: NodeKind = NodeKind("kotlin.when_expression")
    val WHEN_CONDITION: NodeKind = NodeKind("kotlin.when_condition")
    val CALL_EXPRESSION: NodeKind = NodeKind("kotlin.call_expression")
    val ANNOTATED_LAMBDA: NodeKind = NodeKind("kotlin.annotated_lambda")
    val SIMPLE_IDENTIFIER: NodeKind = NodeKind("kotlin.simple_identifier")
    val NAVIGATION_EXPRESSION: NodeKind = NodeKind("kotlin.navigation_expression")
    val ASSIGNMENT: NodeKind = NodeKind("kotlin.assignment")
    val ADDITIVE: NodeKind = NodeKind("kotlin.additive_expression")
    val MULTIPLICATIVE: NodeKind = NodeKind("kotlin.multiplicative_expression")
    val COMPARISON: NodeKind = NodeKind("kotlin.comparison_expression")
    val EQUALITY: NodeKind = NodeKind("kotlin.equality_expression")
    val CONJUNCTION: NodeKind = NodeKind("kotlin.conjunction_expression")
    val DISJUNCTION: NodeKind = NodeKind("kotlin.disjunction_expression")
    val CHECK_EXPRESSION: NodeKind = NodeKind("kotlin.check_expression")
    val PREFIX_EXPRESSION: NodeKind = NodeKind("kotlin.prefix_expression")
    val POSTFIX_EXPRESSION: NodeKind = NodeKind("kotlin.postfix_expression")
    val AS_EXPRESSION: NodeKind = NodeKind("kotlin.as_expression")
    val PARENTHESIZED: NodeKind = NodeKind("kotlin.parenthesized_expression")
    val THIS: NodeKind = NodeKind("kotlin.this_expression")
    val SUPER: NodeKind = NodeKind("kotlin.super_expression")
    val ARRAY_LITERAL: NodeKind = NodeKind("kotlin.collection_literal")
    val LINE_COMMENT: NodeKind = NodeKind("kotlin.line_comment")
    val MULTILINE_COMMENT: NodeKind = NodeKind("kotlin.multiline_comment")
    val INTEGER_LITERAL: NodeKind = NodeKind("kotlin.integer_literal")
    val HEX_LITERAL: NodeKind = NodeKind("kotlin.hex_literal")
    val BIN_LITERAL: NodeKind = NodeKind("kotlin.bin_literal")
    val LONG_LITERAL: NodeKind = NodeKind("kotlin.long_literal")
    val UNSIGNED_LITERAL: NodeKind = NodeKind("kotlin.unsigned_literal")
    val REAL_LITERAL: NodeKind = NodeKind("kotlin.real_literal")
    val STRING_LITERAL: NodeKind = NodeKind("kotlin.string_literal")
    val CHARACTER_LITERAL: NodeKind = NodeKind("kotlin.character_literal")
    val BOOLEAN_LITERAL: NodeKind = NodeKind("kotlin.boolean_literal")
    val NULL_LITERAL: NodeKind = NodeKind("kotlin.null_literal")

    val literals: Set<NodeKind> = setOf(
        INTEGER_LITERAL,
        HEX_LITERAL,
        BIN_LITERAL,
        LONG_LITERAL,
        UNSIGNED_LITERAL,
        REAL_LITERAL,
        STRING_LITERAL,
        CHARACTER_LITERAL,
        BOOLEAN_LITERAL,
        NULL_LITERAL,
    )

    val statements: Set<NodeKind> = setOf(
        IF_EXPRESSION, WHILE_STATEMENT, DO_WHILE_STATEMENT, FOR_STATEMENT, JUMP_EXPRESSION,
        TRY_EXPRESSION, WHEN_EXPRESSION,
        PROPERTY_DECLARATION,
    )

    val declarations: Set<NodeKind> = setOf(
        IMPORT_HEADER, IMPORT_LIST,
        CLASS_DECLARATION, OBJECT_DECLARATION, COMPANION_OBJECT, FUNCTION_DECLARATION,
        PROPERTY_DECLARATION, SECONDARY_CONSTRUCTOR, TYPE_ALIAS,
    )

    val containers: Set<NodeKind> = setOf(
        CLASS_BODY, ENUM_CLASS_BODY, FUNCTION_BODY, LAMBDA_LITERAL, STATEMENTS, CONTROL_STRUCTURE_BODY,
    )

    val expressions: Set<NodeKind> = setOf(
        CALL_EXPRESSION, NAVIGATION_EXPRESSION, ASSIGNMENT, ADDITIVE, MULTIPLICATIVE, COMPARISON,
        ANNOTATED_LAMBDA,
        EQUALITY, CONJUNCTION, DISJUNCTION, CHECK_EXPRESSION, PREFIX_EXPRESSION, POSTFIX_EXPRESSION,
        AS_EXPRESSION,
        PARENTHESIZED, THIS, SUPER, ARRAY_LITERAL, WHEN_EXPRESSION, IF_EXPRESSION,
    )

    val handled: Set<NodeKind> =
        setOf(NodeKind.ROOT, SOURCE_FILE, VARIABLE_DECLARATION) + declarations + containers + statements + expressions + literals
}

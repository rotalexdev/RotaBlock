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
    val TYPE_ALIAS: NodeKind = NodeKind("kotlin.type_alias")
    val CLASS_BODY: NodeKind = NodeKind("kotlin.class_body")
    val ENUM_CLASS_BODY: NodeKind = NodeKind("kotlin.enum_class_body")
    val FUNCTION_BODY: NodeKind = NodeKind("kotlin.function_body")
    val LAMBDA_LITERAL: NodeKind = NodeKind("kotlin.lambda_literal")
    val IF_EXPRESSION: NodeKind = NodeKind("kotlin.if_expression")
    val WHILE_STATEMENT: NodeKind = NodeKind("kotlin.while_statement")
    val DO_WHILE_STATEMENT: NodeKind = NodeKind("kotlin.do_while_statement")
    val FOR_STATEMENT: NodeKind = NodeKind("kotlin.for_statement")
    val RETURN_STATEMENT: NodeKind = NodeKind("kotlin.return_statement")
    val THROW_STATEMENT: NodeKind = NodeKind("kotlin.throw_statement")
    val BREAK_STATEMENT: NodeKind = NodeKind("kotlin.break_statement")
    val CONTINUE_STATEMENT: NodeKind = NodeKind("kotlin.continue_statement")
    val TRY_EXPRESSION: NodeKind = NodeKind("kotlin.try_expression")
    val WHEN_EXPRESSION: NodeKind = NodeKind("kotlin.when_expression")
    val WHEN_CONDITION: NodeKind = NodeKind("kotlin.when_condition")
    val CALL_EXPRESSION: NodeKind = NodeKind("kotlin.call_expression")
    val NAVIGATION_EXPRESSION: NodeKind = NodeKind("kotlin.navigation_expression")
    val ASSIGNMENT: NodeKind = NodeKind("kotlin.assignment")
    val ADDITIVE: NodeKind = NodeKind("kotlin.additive_expression")
    val MULTIPLICATIVE: NodeKind = NodeKind("kotlin.multiplicative_expression")
    val COMPARISON: NodeKind = NodeKind("kotlin.comparison_expression")
    val EQUALITY: NodeKind = NodeKind("kotlin.equality_expression")
    val CONJUNCTION: NodeKind = NodeKind("kotlin.conjunction_expression")
    val DISJUNCTION: NodeKind = NodeKind("kotlin.disjunction_expression")
    val INSTANCEOF: NodeKind = NodeKind("kotlin.instanceof_expression")
    val IN_EXPRESSION: NodeKind = NodeKind("kotlin.in_expression")
    val UNARY: NodeKind = NodeKind("kotlin.unary_expression")
    val POSTFIX_UNARY: NodeKind = NodeKind("kotlin.postfix_unary_expression")
    val CAST: NodeKind = NodeKind("kotlin.cast_expression")
    val PARENTHESIZED: NodeKind = NodeKind("kotlin.parenthesized_expression")
    val THIS: NodeKind = NodeKind("kotlin.this_expression")
    val SUPER: NodeKind = NodeKind("kotlin.super_expression")
    val ARRAY_LITERAL: NodeKind = NodeKind("kotlin.collection_literal")
    val INTEGER_LITERAL: NodeKind = NodeKind("kotlin.integer_literal")
    val REAL_LITERAL: NodeKind = NodeKind("kotlin.real_literal")
    val STRING_LITERAL: NodeKind = NodeKind("kotlin.string_literal")
    val CHARACTER_LITERAL: NodeKind = NodeKind("kotlin.character_literal")
    val BOOLEAN_LITERAL: NodeKind = NodeKind("kotlin.boolean_literal")
    val NULL_LITERAL: NodeKind = NodeKind("kotlin.null_literal")

    val literals: Set<NodeKind> = setOf(
        INTEGER_LITERAL,
        REAL_LITERAL,
        STRING_LITERAL,
        CHARACTER_LITERAL,
        BOOLEAN_LITERAL,
        NULL_LITERAL,
    )

    val statements: Set<NodeKind> = setOf(
        IF_EXPRESSION, WHILE_STATEMENT, DO_WHILE_STATEMENT, FOR_STATEMENT, RETURN_STATEMENT,
        THROW_STATEMENT, BREAK_STATEMENT, CONTINUE_STATEMENT, TRY_EXPRESSION, WHEN_EXPRESSION,
        PROPERTY_DECLARATION,
    )

    val declarations: Set<NodeKind> = setOf(
        CLASS_DECLARATION, OBJECT_DECLARATION, COMPANION_OBJECT, FUNCTION_DECLARATION,
        PROPERTY_DECLARATION, SECONDARY_CONSTRUCTOR, TYPE_ALIAS,
    )

    val containers: Set<NodeKind> = setOf(
        CLASS_BODY, ENUM_CLASS_BODY, FUNCTION_BODY, LAMBDA_LITERAL,
    )

    val expressions: Set<NodeKind> = setOf(
        CALL_EXPRESSION, NAVIGATION_EXPRESSION, ASSIGNMENT, ADDITIVE, MULTIPLICATIVE, COMPARISON,
        EQUALITY, CONJUNCTION, DISJUNCTION, INSTANCEOF, IN_EXPRESSION, UNARY, POSTFIX_UNARY, CAST,
        PARENTHESIZED, THIS, SUPER, ARRAY_LITERAL, WHEN_EXPRESSION, IF_EXPRESSION,
    )

    val handled: Set<NodeKind> =
        setOf(NodeKind.ROOT, SOURCE_FILE) + declarations + containers + statements + expressions + literals
}

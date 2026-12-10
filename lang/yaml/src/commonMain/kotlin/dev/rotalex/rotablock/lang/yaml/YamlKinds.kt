package dev.rotalex.rotablock.lang.yaml

import dev.rotalex.rotablock.core.language.NodeKind

/** The neutral kinds this module produces, each carrying the grammar's own type name. */
internal object YamlKinds {
    val DOCUMENT: NodeKind = NodeKind("yaml.document")
    val BLOCK_NODE: NodeKind = NodeKind("yaml.block_node")
    val FLOW_NODE: NodeKind = NodeKind("yaml.flow_node")
    val BLOCK_MAPPING: NodeKind = NodeKind("yaml.block_mapping")
    val BLOCK_PAIR: NodeKind = NodeKind("yaml.block_mapping_pair")
    val BLOCK_SEQUENCE: NodeKind = NodeKind("yaml.block_sequence")
    val BLOCK_SEQUENCE_ITEM: NodeKind = NodeKind("yaml.block_sequence_item")
    val FLOW_MAPPING: NodeKind = NodeKind("yaml.flow_mapping")
    val FLOW_PAIR: NodeKind = NodeKind("yaml.flow_pair")
    val FLOW_SEQUENCE: NodeKind = NodeKind("yaml.flow_sequence")
    val COMMENT: NodeKind = NodeKind("yaml.comment")
    val PLAIN_SCALAR: NodeKind = NodeKind("yaml.plain_scalar")
    val STRING_SCALAR: NodeKind = NodeKind("yaml.string_scalar")
    val INTEGER_SCALAR: NodeKind = NodeKind("yaml.integer_scalar")
    val FLOAT_SCALAR: NodeKind = NodeKind("yaml.float_scalar")
    val BOOLEAN_SCALAR: NodeKind = NodeKind("yaml.boolean_scalar")
    val NULL_SCALAR: NodeKind = NodeKind("yaml.null_scalar")
    val SINGLE_QUOTE_SCALAR: NodeKind = NodeKind("yaml.single_quote_scalar")
    val DOUBLE_QUOTE_SCALAR: NodeKind = NodeKind("yaml.double_quote_scalar")
    val BLOCK_SCALAR: NodeKind = NodeKind("yaml.block_scalar")
    val TIMESTAMP_SCALAR: NodeKind = NodeKind("yaml.timestamp_scalar")

    val literals: Set<NodeKind> = setOf(
        PLAIN_SCALAR,
        STRING_SCALAR,
        INTEGER_SCALAR,
        FLOAT_SCALAR,
        BOOLEAN_SCALAR,
        NULL_SCALAR,
        SINGLE_QUOTE_SCALAR,
        DOUBLE_QUOTE_SCALAR,
        BLOCK_SCALAR,
        TIMESTAMP_SCALAR,
    )

    val handled: Set<NodeKind> = literals + setOf(
        NodeKind.ROOT,
        DOCUMENT,
        BLOCK_NODE,
        FLOW_NODE,
        BLOCK_MAPPING,
        BLOCK_PAIR,
        BLOCK_SEQUENCE,
        BLOCK_SEQUENCE_ITEM,
        FLOW_MAPPING,
        FLOW_PAIR,
        FLOW_SEQUENCE,
    )
}

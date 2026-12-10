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

    val handled: Set<NodeKind> = setOf(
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

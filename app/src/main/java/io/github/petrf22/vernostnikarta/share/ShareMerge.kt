package io.github.petrf22.vernostnikarta.share

import io.github.petrf22.vernostnikarta.data.CardEntity

object ShareMerge {
    /**
     * @return indices of [incoming] cards the user does not have yet. The same card has the same uuid,
     *   or the same code in the same format; repeated cards within [incoming] count once.
     */
    fun newIndices(existing: List<CardEntity>, incoming: List<ShareCard>): Set<Int> {
        val uuids = existing.mapTo(HashSet()) { it.uuid }
        val codes = existing.mapTo(HashSet()) { it.code to it.format }
        return incoming.indices.filterTo(LinkedHashSet()) { index ->
            val card = incoming[index]
            val known = card.uuid in uuids || (card.code to card.barcodeFormat) in codes
            if (!known) {
                if (card.uuid.isNotBlank()) uuids.add(card.uuid)
                codes.add(card.code to card.barcodeFormat)
            }
            !known
        }
    }
}

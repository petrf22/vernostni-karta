package io.github.petrf22.vernostnikarta

import io.github.petrf22.vernostnikarta.share.IncomingCards
import io.github.petrf22.vernostnikarta.share.PendingShareOwner
import io.github.petrf22.vernostnikarta.share.PendingShares
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class PendingSharesTest {
    private val shares = PendingShares()
    private val a = IncomingCards(emptyList())
    private val b = IncomingCards(emptyList())

    @Test
    fun filesDoNotReplaceEachOther() {
        val idA = shares.add(a)
        val idB = shares.add(b)
        assertSame(a, shares[idA]?.incoming)
        assertSame(b, shares[idB]?.incoming)
        shares.release(idB)
        assertNull(shares[idB])
        assertSame(a, shares[idA]?.incoming)
    }

    @Test
    fun unreadableFileIsStillPending() {
        val id = shares.add(null)
        assertNotNull(shares[id])
        assertNull(shares[id]?.incoming)
    }

    @Test
    fun ownerReleasesTheFileItReplaces() {
        val idA = shares.add(a)
        val idB = shares.add(b)
        val owner = PendingShareOwner()
        owner.own(shares, idA)
        owner.own(shares, idA)
        assertNotNull(shares[idA])
        owner.own(shares, idB)
        assertNull(shares[idA])
        assertNotNull(shares[idB])
    }
}

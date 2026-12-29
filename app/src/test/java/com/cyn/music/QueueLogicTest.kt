package com.cyn.music

import com.cyn.music.media.QueueLogic
import com.cyn.music.model.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueLogicTest {
    @Test fun berhentiDiAkhirTanpaUlang() = assertNull(QueueLogic.next(2, 3, RepeatMode.Mati, true))
    @Test fun ulangSatu() = assertEquals(1, QueueLogic.next(1, 3, RepeatMode.Satu, true))
    @Test fun tombolBerikutnyaMemutarBalik() = assertEquals(0, QueueLogic.next(2, 3, RepeatMode.Mati, false))
    @Test fun pindahUrutan() = assertEquals(listOf(2, 1, 3), QueueLogic.move(listOf(1, 2, 3), 1, 0))
}

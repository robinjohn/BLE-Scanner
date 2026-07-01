package com.example.blescanner.utils

import com.example.blescanner.model.IBeaconData
import java.util.UUID

object IBeaconParser {
    fun parse(manufacturerData: ByteArray?): IBeaconData? {
        if (manufacturerData == null || manufacturerData.size < 23) return null

        // iBeacon prefix: 0x02 0x15
        if (manufacturerData[0].toInt() == 0x02 && manufacturerData[1].toInt() == 0x15) {
            val uuid = parseUuid(manufacturerData.sliceArray(2..17))
            val major = ((manufacturerData[18].toInt() and 0xff) shl 8) or (manufacturerData[19].toInt() and 0xff)
            val minor = ((manufacturerData[20].toInt() and 0xff) shl 8) or (manufacturerData[21].toInt() and 0xff)
            return IBeaconData(uuid, major, minor)
        }
        return null
    }

    private fun parseUuid(bytes: ByteArray): String {
        val bb = java.nio.ByteBuffer.wrap(bytes)
        return UUID(bb.long, bb.long).toString()
    }
}

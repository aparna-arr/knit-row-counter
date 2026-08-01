package com.aparna.knitrowcounter.data

/** Wall-clock epoch millis. No kotlinx-datetime dependency exists yet, so this stays a plain expect/actual. */
expect fun currentTimeMillis(): Long

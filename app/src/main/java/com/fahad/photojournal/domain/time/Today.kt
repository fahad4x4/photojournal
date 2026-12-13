package com.fahad.photojournal.domain.time

import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

/**
 * «اليوم» كمصدر واحد يُراقَب: يبعث اليوم الحالي فوراً، ثم عند تبدّل التاريخ
 * لا عند كل نبضة. هكذا لا تبقى الشاشات العالقة في الخلفية على يوم أمس.
 */
fun todayFlow(intervalMillis: Long = 30_000L): Flow<LocalDate> = flow {
    while (true) {
        emit(LocalDate.now())
        delay(intervalMillis)
    }
}.distinctUntilChanged()

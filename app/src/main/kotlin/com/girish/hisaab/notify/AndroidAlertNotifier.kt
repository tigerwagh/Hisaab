package com.girish.hisaab.notify

import com.girish.hisaab.core.constants.NotificationIds
import com.girish.hisaab.domain.handler.AlertNotifier
import com.girish.hisaab.domain.handler.LimitAlert
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PaceForecast
import javax.inject.Inject

/** Posts limit and pace alerts. @see "SPEC FR-L10, FR-F5" */
class AndroidAlertNotifier @Inject constructor(
    private val factory: NotificationFactory,
    private val poster: NotificationPoster,
) : AlertNotifier {
    override fun postLimit(alert: LimitAlert) =
        poster.post(NotificationIds.forLimit(alert.period.type, alert.isPast), factory.limit(alert))

    override fun postPace(forecast: PaceForecast.WillCross, limit: Money) =
        poster.post(NotificationIds.PACE, factory.pace(forecast, limit))
}

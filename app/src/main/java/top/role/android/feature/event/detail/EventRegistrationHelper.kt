package top.role.android.feature.event.detail

import top.role.android.core.model.event.MobileEventRegistrationPayment

internal fun MobileEventRegistrationPayment.canRegisterInApp(): Boolean {
    return when (kind) {
        "free" -> true

        "paid" -> {
            available == true &&
                    currency == "CNY" &&
                    priceCents?.let {
                        it.isFinite() && it > 0.0
                    } == true
        }

        else -> false
    }
}
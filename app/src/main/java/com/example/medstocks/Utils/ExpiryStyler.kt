package com.example.medstocks.Utils

import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.medstocks.R

/** Maps an expiry status onto the pill colours and wording used across every screen. */
object ExpiryStyler {

    data class Style(val backgroundRes: Int, val textColorRes: Int, val labelRes: Int)

    fun styleFor(status: DateUtils.ExpiryStatus): Style = when (status) {
        DateUtils.ExpiryStatus.EXPIRED ->
            Style(R.drawable.bg_pill_danger, R.color.onDangerContainer, R.string.expiry_expired)
        DateUtils.ExpiryStatus.CRITICAL ->
            Style(R.drawable.bg_pill_danger, R.color.onDangerContainer, R.string.expiry_soon)
        DateUtils.ExpiryStatus.SOON ->
            Style(R.drawable.bg_pill_warning, R.color.onWarningContainer, R.string.expiry_soon)
        DateUtils.ExpiryStatus.OK ->
            Style(R.drawable.bg_pill_success, R.color.onSuccessContainer, R.string.expiry_ok)
        DateUtils.ExpiryStatus.UNKNOWN ->
            Style(R.drawable.bg_pill_neutral, R.color.textSecondary, R.string.expiry_unknown)
    }

    /** Paints [pill] for the given expiry string; pass [label] to override the wording. */
    fun applyTo(pill: TextView, expiryDate: String?, label: String? = null) {
        val status = DateUtils.statusOf(expiryDate)
        val style = styleFor(status)
        pill.setBackgroundResource(style.backgroundRes)
        pill.setTextColor(ContextCompat.getColor(pill.context, style.textColorRes))
        pill.text = label ?: pill.context.getString(style.labelRes)
    }

    /** Text colour to use for an inline expiry date (table cells, batch rows). */
    fun textColorFor(status: DateUtils.ExpiryStatus): Int = when (status) {
        DateUtils.ExpiryStatus.EXPIRED, DateUtils.ExpiryStatus.CRITICAL -> R.color.danger
        DateUtils.ExpiryStatus.SOON -> R.color.warning
        else -> R.color.textSecondary
    }
}

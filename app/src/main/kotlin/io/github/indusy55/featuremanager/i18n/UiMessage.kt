package io.github.indusy55.featuremanager.i18n

import android.content.Context
import androidx.annotation.StringRes

/** A string resource plus format arguments, resolved with the current configuration context. */
data class UiMessage(
    @param:StringRes val resId: Int,
    val args: List<Any> = emptyList()
) {
    fun resolve(context: Context): String =
        if (args.isEmpty()) {
            context.getString(resId)
        } else {
            context.getString(resId, *args.toTypedArray())
        }
}

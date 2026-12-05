package com.aistudy.aistudy.auth

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import androidx.core.content.edit
import com.aistudy.aistudy.R

object LogoutDialogHelper {

    fun show(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return

        AlertDialog.Builder(activity)
            .setTitle(R.string.auth_logout_confirm_title)
            .setMessage(R.string.auth_logout_confirm_message)
            .setPositiveButton(R.string.auth_logout) { _, _ ->
                activity.getSharedPreferences(LoginActivity.PREFS_AUTH, Context.MODE_PRIVATE).edit {
                    remove(LoginActivity.KEY_USER_ID)
                }
                val intent = Intent(activity, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                activity.startActivity(intent)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}

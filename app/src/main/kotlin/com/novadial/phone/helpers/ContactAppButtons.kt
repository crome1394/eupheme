package com.novadial.phone.helpers

import android.app.Activity
import android.widget.LinearLayout
import com.novadial.phone.R
import com.novadial.phone.databinding.ItemSocialAppBinding

/** Fills the Social apps card with a button per app: tap to chat (or video call, for video-only apps like Meet). */
object ContactAppButtons {
    fun fill(activity: Activity, row: LinearLayout, apps: List<ContactApps.Entry>, textColor: Int) {
        row.removeAllViews()
        for (app in apps) {
            val button = ItemSocialAppBinding.inflate(activity.layoutInflater, row, false)
            button.socialAppIcon.setImageDrawable(app.icon)
            button.socialAppLabel.text = app.label
            button.socialAppLabel.setTextColor(textColor)
            val action = app.chat ?: app.video ?: continue
            button.root.contentDescription = if (app.chat == null) activity.getString(R.string.social_app_video, app.label) else app.label
            button.root.setOnClickListener { ContactApps.launch(activity, action) }
            row.addView(button.root)
        }
    }
}

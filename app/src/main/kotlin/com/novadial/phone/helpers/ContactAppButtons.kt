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
            if (app.chat == null && app.videos.isEmpty()) continue
            button.root.contentDescription = if (app.chat == null) activity.getString(R.string.social_app_video, app.label) else app.label
            button.root.setOnClickListener {
                val chat = app.chat
                // Video-only apps such as Meet: call, asking which number or email when there are several.
                if (chat != null) ContactApps.launch(activity, chat) else ContactApps.choose(activity, ContactApps.videoOptionsFor(activity, app))
            }
            row.addView(button.root)
        }
    }
}

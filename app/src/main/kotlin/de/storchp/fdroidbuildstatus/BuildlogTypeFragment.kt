package de.storchp.fdroidbuildstatus

import android.app.Dialog
import android.os.Bundle
import android.widget.CheckBox
import android.widget.ImageButton
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import de.storchp.fdroidbuildstatus.model.BuildlogType
import de.storchp.fdroidbuildstatus.utils.DrawableUtils
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils

class BuildlogTypeFragment : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val fragmentActivity = requireActivity()
        val view = requireActivity().layoutInflater.inflate(R.layout.dialog_buildlog_type, null)
        val always = view.findViewById<CheckBox>(R.id.always)
        val log = view.findViewById<ImageButton>(R.id.log)
        log.setOnClickListener {
            sendResult(
                fragmentActivity,
                always,
                BuildlogType.LOG
            )
        }
        log.setImageDrawable(
            DrawableUtils.getTintedDrawable(
                fragmentActivity,
                R.drawable.ic_log,
                always.currentTextColor
            )
        )
        val gz = view.findViewById<ImageButton>(R.id.gz)
        gz.setOnClickListener {
            sendResult(
                fragmentActivity,
                always,
                BuildlogType.GZ
            )
        }
        gz.setImageDrawable(
            DrawableUtils.getTintedDrawable(
                fragmentActivity,
                R.drawable.ic_gz,
                always.currentTextColor
            )
        )
        return AlertDialog.Builder(fragmentActivity)
            .setView(view)
            .setIcon(R.mipmap.ic_launcher)
            .setTitle(R.string.buildlog_type)
            .create()
    }

    private fun sendResult(
        fragmentActivity: FragmentActivity,
        always: CheckBox,
        buildlogType: BuildlogType
    ) {
        if (always.isChecked) {
            PreferenceUtils.setBuildlogType(fragmentActivity, buildlogType)
        }
        val result = Bundle()
        result.putString(BUILDLOG_TYPE_RESULT, buildlogType.name)
        parentFragmentManager.setFragmentResult(BUILDLOG_TYPE_REQUEST, result)
        dismiss()
    }

    companion object {
        const val BUILDLOG_TYPE_REQUEST = "buildlogTypeRequest"
        const val BUILDLOG_TYPE_RESULT = "buildlogTypeResult"
    }
}
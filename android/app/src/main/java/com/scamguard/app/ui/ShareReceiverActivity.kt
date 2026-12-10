package com.scamguard.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.scamguard.app.R
import com.scamguard.app.domain.IncomingText
import com.scamguard.app.domain.ScanType

class ShareReceiverActivity : DetailActivity() {
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        supportFragmentManager.popBackStackImmediate(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
        val next = reviewPage(intent)
        supportFragmentManager.beginTransaction().replace(R.id.page, next).commit()
    }

    override fun initialPage(): Fragment = reviewPage(intent)

    private fun reviewPage(shared: Intent): Fragment {
        val session = ViewModelProvider(this)[ScanSession::class.java]
        setIntent(Intent(this, ShareReceiverActivity::class.java).setAction(shared.action).setType(shared.type))
        session.incoming = if (shared.action == Intent.ACTION_SEND &&
            shared.type.equals("text/plain", ignoreCase = true)) {
            try {
                IncomingText.parse(shared.getCharSequenceExtra(Intent.EXTRA_TEXT))
            } catch (_: RuntimeException) {
                null
            }
        } else null
        return SharedReviewPage().apply {
            arguments = Bundle().apply { putBoolean("hadInput", session.incoming != null) }
        }
    }
}

class SharedReviewPage : UiPage() {
    override fun render() {
        val session = ViewModelProvider(requireActivity())[ScanSession::class.java]
        heading(R.string.review_shared)
        val input = session.incoming
        if (input == null) {
            body(getString(if (requireArguments().getBoolean("hadInput"))
                R.string.review_shared_missing else R.string.review_shared_error))
            return
        }
        val host = requireActivity() as DetailActivity
        body(input.value.safePreview())
        action(if (input.type == ScanType.URL) R.string.review_url else R.string.review_message) {
            host.review(input.type, input.value)
        }
        if (input.type == ScanType.MESSAGE) {
            input.links.forEachIndexed { index, link ->
                action(getString(R.string.inspect_extracted_link, index + 1)) { host.review(ScanType.URL, link) }
            }
        }
    }
}

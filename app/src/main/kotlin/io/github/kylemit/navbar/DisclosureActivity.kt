package io.github.kylemit.navbar

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.widget.TextView

/** The accessibility disclosure Google Play requires. Leaving without tapping Agree is a no. */
class DisclosureActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_disclosure)

        findViewById<View>(R.id.disclosure).setOnApplyWindowInsetsListener { view, insets ->
            val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }
        findViewById<TextView>(R.id.disclosure_why).text =
            getString(R.string.disclosure_why, getString(R.string.target_name))
        findViewById<View>(R.id.agree).setOnClickListener {
            NavbarConfig.recordConsent(this)
            setResult(RESULT_OK)
            finish()
        }
        findViewById<View>(R.id.decline).setOnClickListener { finish() }
    }
}

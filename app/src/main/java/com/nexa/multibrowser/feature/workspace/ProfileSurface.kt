package com.nexa.multibrowser.feature.workspace

import android.graphics.Color
import android.view.View
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.nexa.multibrowser.core.browser.ProfileController

/**
 * Hosts one profile's placement bounds in the Compose workspace.
 *
 * Every API level uses a plain placeholder View. The renderer process paints
 * its real WebView in a native Activity-token Dialog over these exact bounds.
 */
@Composable
fun ProfileSurface(controller: ProfileController, modifier: Modifier = Modifier) {
    val hostedView = remember { arrayOfNulls<View>(1) }
    // The profile window lives in another process, so rebuild it after the app
    // returns from the background.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, controller) {
        var stopped = false
        val observer = LifecycleEventObserver { _, event ->
            val view = hostedView[0] ?: return@LifecycleEventObserver
            if (event == Lifecycle.Event.ON_STOP) {
                stopped = true
                controller.detach(view)
            } else if (event == Lifecycle.Event.ON_RESUME && stopped) {
                stopped = false
                view.post { if (view.isAttachedToWindow) controller.attach(view) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            View(context).apply {
                setBackgroundColor(Color.BLACK)
                // This is a placement view, not an editor or a touch target.
                isFocusable = false
                isFocusableInTouchMode = false
                var attachedToWindow = false
                addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(view: View) {
                        attachedToWindow = true
                        controller.attach(view)
                        view.post {
                            if (attachedToWindow) controller.relayout(view)
                        }
                    }

                    override fun onViewDetachedFromWindow(view: View) {
                        attachedToWindow = false
                        controller.detach(view)
                    }
                })
                addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
                    if (attachedToWindow) controller.relayout(view)
                }
            }.also { hostedView[0] = it }
        }
    )
    DisposableEffect(controller) {
        onDispose {
            // A slot swap can dispose the old card after the new card attached.
            // Detach only the exact view owned by this composition.
            hostedView[0]?.let { controller.detach(it) }
        }
    }
}
